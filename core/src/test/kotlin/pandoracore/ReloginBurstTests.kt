//
//  ReloginBurstTests.kt
//  pandoracore
//
//  Port of PandoraCoreTests/ReloginBurstTests.swift — session expiry on
//  a slow link. Several requests that expire together — exactly what a
//  slow network produces, with requests already in flight when the
//  session dies — must cost ONE re-login, not one per request: the
//  manager would otherwise serialize N full partner+user logins back to
//  back, minutes of waiting on a bad link. These tests pin the burst
//  contract: concurrent 1001s share the in-flight login, a straggler
//  inside the freshness window replays without a login, a straggler
//  after it may login again, a failed re-login propagates as the real
//  transport error and leaves the stale session retryable, a call
//  arriving mid-re-login waits instead of sending, and a sign-out
//  cancels the login still running so it cannot re-persist the session.
//
//  The transport answers per method, Pandora-style — the stale token is
//  refused (1001) until a fresh userLogin has landed, the auth methods
//  answer as themselves — so concurrent callers may interleave however
//  the manager schedules them and the assertions stay true regardless.
//

package pandoracore

import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReloginBurstTests {

    // MARK: - Fixtures

    /** A clock the test can advance — for the window-expiry scenario. */
    private class TestClock {
        private val lock = Any()
        private var current = Instant.ofEpochSecond(1_000_000_000)

        val date: Instant
            get() = synchronized(lock) { current }

        fun advance(bySeconds: Long) {
            synchronized(lock) { current = current.plusSeconds(bySeconds) }
        }
    }

    private fun makeManager(
        transport: SlowLinkTransport,
        store: SessionStore = InMemorySessionStore(record = expiredRecord()),
        clock: () -> Instant = ::fixedClock,
    ): SessionManager = SessionManager(
        client = LegacyPandoraClient(transport = transport),
        modes = PandoraModesClient(
            transport = MockModesTransport(emptyList()),
            csrf = MockCSRF(),
        ),
        store = store,
        now = clock,
    )

    private fun expiredRecord(): SessionRecord = cachedRecord(token = "U-EXPIRED")

    // MARK: - The burst

    @Test
    fun concurrentExpiredCallsShareOneRelogin() = runTest {
        val transport = SlowLinkTransport()
        val subject = makeManager(transport = transport)
        subject.restore()

        supervisorScope {
            val first = async { subject.getStationList() }
            val second = async { subject.getStationList() }
            first.await()
            second.await()
        }

        assertEquals(1, transport.attempts("auth.partnerLogin"))
        assertEquals(1, transport.attempts("auth.userLogin"))
    }

    @Test
    fun aStragglerInsideTheFreshnessWindowReplaysWithoutALogin() = runTest {
        // Attempt 3 is the straggler: the second call's first request,
        // already on the wire carrying the stale token when the session
        // died — refused once, and its replay served by the freshness
        // window (the fixed clock never expires it).
        val transport = SlowLinkTransport(refusedStationListAttempts = setOf(3))
        val subject = makeManager(transport = transport)
        subject.restore()

        subject.getStationList()
        subject.getStationList()
        subject.getStationList()

        assertEquals(
            1,
            transport.attempts("auth.partnerLogin"),
        )
        assertEquals(1, transport.attempts("auth.userLogin"))
    }

    @Test
    fun aStragglerAfterTheFreshnessWindowLoginsAgain() = runTest {
        val clock = TestClock()
        val transport = SlowLinkTransport(refusedStationListAttempts = setOf(3))
        val subject = makeManager(transport = transport, clock = { clock.date })
        subject.restore()

        subject.getStationList()
        // Past the window: the landed re-login no longer serves a
        // straggler, so the next expiry costs a full login again.
        clock.advance(bySeconds = SessionManager.RELOGIN_FRESHNESS_SECONDS + 1)
        subject.getStationList()

        assertEquals(2, transport.attempts("auth.partnerLogin"))
        assertEquals(2, transport.attempts("auth.userLogin"))
    }

    @Test
    fun aFailedReloginPropagatesAndKeepsTheSessionRetryable() = runTest {
        val transport = SlowLinkTransport(failingPartnerAttempts = 1)
        val subject = makeManager(transport = transport)
        subject.restore()

        // The shared login's partner call dies (a lost link): the real
        // transport error surfaces — not a generic unauthenticated
        // state — and the stale session stays in place.
        val error = runCatching { subject.getStationList() }.exceptionOrNull()
        assertTrue(
            "the failed re-login must propagate, got $error",
            error is PandoraTransportError,
        )
        assertEquals("connection lost", (error as PandoraTransportError).reason)
        assertTrue(
            "a failed re-login must not wipe the stale session",
            subject.hasSession,
        )

        // The next call retries the login — the network recovered.
        subject.getStationList()
        assertEquals(2, transport.attempts("auth.partnerLogin"))
        assertEquals(1, transport.attempts("auth.userLogin"))
    }

    // MARK: - The slow link

    @Test
    fun aCallArrivingMidReloginWaitsInsteadOfSending() = runTest {
        // The partner-login reply is held until the test releases it —
        // the stand-in for a login that takes tens of seconds.
        val transport = SlowLinkTransport(holdFirstPartnerLogin = true)
        val subject = makeManager(transport = transport)
        subject.restore()

        supervisorScope {
            val first = async { subject.getStationList() }
            // The login is now running, mid-network. A second call
            // arrives: it must wait for the shared login, not send
            // mid-flight (the attempt stamps the request context as it
            // goes) and not fail.
            transport.waitForPartnerLogin()
            val second = async { subject.getStationList() }
            transport.release()

            first.await()
            second.await()
        }

        assertEquals(1, transport.attempts("auth.partnerLogin"))
        assertEquals(1, transport.attempts("auth.userLogin"))
        assertEquals(
            3,
            transport.attempts("user.getStationList"),
        )
    }

    @Test
    fun signOutCancelsAnInFlightRelogin() = runTest {
        val transport = SlowLinkTransport(holdFirstPartnerLogin = true)
        val store = InMemorySessionStore(record = expiredRecord())
        val subject = makeManager(transport = transport, store = store)
        subject.restore()

        supervisorScope {
            val call = async { subject.getStationList() }
            transport.waitForPartnerLogin()

            // The user gives up mid-login. The sign-out cancels the
            // shared login: it must not land afterwards and re-persist
            // the session.
            subject.signOut()
            transport.release()

            // The cancelled re-login must not complete the call.
            val error = runCatching { call.await() }.exceptionOrNull()
            assertTrue("the cancelled re-login must not complete the call", error != null)
        }

        assertEquals(
            0,
            transport.attempts("auth.userLogin"),
        )
        assertNull("a sign-out must not be undone by the login it cancelled", store.load())
        assertFalse(subject.hasSession)
    }

    // MARK: - The transport

    /**
     * Answers per method, Pandora-style: the stale token is refused
     * (1001) until a fresh `userLogin` has landed; the auth methods
     * answer as themselves. Each landed login serves a limited number
     * of station-list calls before the session "expires" again, so a
     * test can walk the manager through several expiry cycles. The
     * first partner login can be held — the slow link.
     */
    private class SlowLinkTransport(
        private val failingPartnerAttempts: Int = 0,
        private val holdFirstPartnerLogin: Boolean = false,
        /**
         * Station-list call attempts (initial calls and replays alike)
         * the transport refuses outright — the stand-in for requests
         * that were already on the wire carrying the stale token when
         * the session died.
         */
        private val refusedStationListAttempts: Set<Int> = emptySet(),
    ) : HttpTransport {

        private val lock = Any()
        private val recorded = mutableListOf<String>()
        private var partnerAttempts = 0
        private var freshLoginSeen = false
        private var stationListAttempts = 0
        private var released = false
        private var gate: CompletableDeferred<ByteArray>? = null

        /** Signals that the partner login has been sent (and is held). */
        private val partnerLoginStarted = CompletableDeferred<Unit>()

        fun attempts(method: String): Int = synchronized(lock) {
            recorded.count { it == method }
        }

        /** Lets the held partner login answer. */
        fun release() {
            val pending = synchronized(lock) {
                released = true
                val current = gate
                gate = null
                current
            }
            pending?.complete(partnerReplyData)
        }

        /** Suspends until the partner login is on the wire. */
        suspend fun waitForPartnerLogin() {
            partnerLoginStarted.await()
        }

        override suspend fun post(url: String, body: ByteArray, contentType: String): ByteArray {
            val method = method(url)
            if (method == "auth.partnerLogin") {
                when (markPartnerAttempt()) {
                    PartnerOutcome.FAIL -> throw PandoraTransportError("connection lost")
                    PartnerOutcome.GATE -> return awaitRelease()
                    PartnerOutcome.REPLY -> return partnerReplyData
                }
            }
            return respond(method)
        }

        private enum class PartnerOutcome { FAIL, GATE, REPLY }

        /** Records the partner attempt and decides its reply. */
        private fun markPartnerAttempt(): PartnerOutcome {
            val outcome = synchronized(lock) {
                recorded.add("auth.partnerLogin")
                partnerAttempts += 1
                when {
                    partnerAttempts <= failingPartnerAttempts -> PartnerOutcome.FAIL
                    holdFirstPartnerLogin && partnerAttempts == 1 && !released -> PartnerOutcome.GATE
                    else -> PartnerOutcome.REPLY
                }
            }
            if (outcome == PartnerOutcome.GATE) {
                partnerLoginStarted.complete(Unit)
            }
            return outcome
        }

        /** Holds the partner reply until the test releases it. */
        private suspend fun awaitRelease(): ByteArray {
            val pending = CompletableDeferred<ByteArray>()
            val alreadyReleased = synchronized(lock) {
                if (released) {
                    true
                } else {
                    gate = pending
                    false
                }
            }
            if (alreadyReleased) return partnerReplyData
            return pending.await()
        }

        private fun respond(method: String): ByteArray {
            synchronized(lock) {
                recorded.add(method)
                when (method) {
                    "auth.userLogin" -> {
                        freshLoginSeen = true
                        return userOKData
                    }
                    "user.getStationList" -> {
                        stationListAttempts += 1
                        if (refusedStationListAttempts.contains(stationListAttempts)) {
                            return fail1001Data
                        }
                        return if (freshLoginSeen) stationsOKData else fail1001Data
                    }
                    else -> throw PandoraTransportError("unexpected method $method")
                }
            }
        }

        // MARK: the fixture data

        private val partnerReplyData = (
            """{"stat":"ok","result":{"partnerId":"77","partnerAuthToken":"P-TOKEN","syncTime":"$SYNC_TIME_MAIN"}}"""
            ).toByteArray()

        private val userOKData = (
            """{"stat":"ok","result":{"userId":"u-1","userAuthToken":"U-FRESH","isSubscriber":true}}"""
            ).toByteArray()

        private val stationsOKData = (
            """{"stat":"ok","result":{"stations":[]}}"""
            ).toByteArray()

        private val fail1001Data = JSONValue.encoded(
            mapOf(
                "stat" to JSONValue.Str("fail"),
                "code" to JSONValue.Int(1001),
                "message" to JSONValue.Str("Invalid auth token"),
            ),
        )

        private companion object {
            /** The method travels in the query string (`method=…`). */
            fun method(url: String): String {
                val query = url.substringAfter('?', "")
                return query.split('&')
                    .firstOrNull { it.startsWith("method=") }
                    ?.removePrefix("method=")
                    ?: url
            }
        }
    }
}
