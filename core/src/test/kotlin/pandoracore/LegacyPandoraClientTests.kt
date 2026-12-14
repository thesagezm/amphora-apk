//
//  LegacyPandoraClientTests.kt
//  pandoracore
//
//  Port of PandoraCoreTests/LegacyPandoraClientTests.swift — transport-level
//  tests with a mock `HttpTransport`: request shape (URL query, body,
//  content type) and response unwrapping. No network.
//

package pandoracore

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyPandoraClientTests {

    /** Fixed epoch seconds — the `syncTime` in the encrypted body is
     *  then deterministic. */
    private val fixedNow = 1_000_000_000.0

    @Test
    fun partnerLoginSendsPlainJSONBodyWithoutAuthQuery() = runTest {
        val fixture = """{"stat":"ok","result":{"stat":"ok","partnerId":"77","partnerAuthToken":"P-TOKEN","syncTime":"ac7b93e6a3c44c45258042bca01c9f6f40befffb546dee73"}}"""
            .toByteArray()
        val transport = MockTransport(listOf(Result.success(fixture)))
        val client = LegacyPandoraClient(transport)

        val result = client.request(
            method = PandoraAPI.Method.partnerLogin,
            parameters = mapOf(
                "username" to JSONValue.Str(PandoraAPI.partnerUsername),
                "password" to JSONValue.Str(PandoraAPI.partnerPassword),
                "deviceModel" to JSONValue.Str(PandoraAPI.partnerDeviceModel),
                "version" to JSONValue.Str(PandoraAPI.version),
            ),
            encrypt = false,
            now = fixedNow,
        )

        assertEquals("77", result.string("partnerId"))
        assertEquals("P-TOKEN", result.string("partnerAuthToken"))

        val recorded = transport.requests
        assertEquals(1, recorded.size)
        val request = recorded.first()

        // Query: only `method` before partner login completes.
        assertEquals(
            "https://tuner.pandora.com/services/json/?method=auth.partnerLogin",
            request.url,
        )
        assertEquals("application/json", request.contentType)
        assertEquals(
            """{"deviceModel":"android-generic","password":"AC7IBG09A3DTSYM4R41UJWL07VLN8JI7","username":"android","version":"5"}""",
            request.body.decodeToString(),
        )
    }

    @Test
    fun userLoginSendsEncryptedBodyWithPartnerTokenAndSyncTime() = runTest {
        val fixture =
            """{"stat":"ok","result":{"userId":"u-1","userAuthToken":"U-TOKEN","isSubscriber":false}}"""
                .toByteArray()
        val transport = MockTransport(listOf(Result.success(fixture)))

        val context = URLBuilder.Context(
            partnerId = "77",
            partnerAuthToken = "P-TOKEN",
            timeOffset = 760_000_000.0, // pandora_time 1_760_000_000 − now 1_000_000_000
        )
        val client = LegacyPandoraClient(transport, URLBuilder(context = context))

        val result = client.request(
            method = PandoraAPI.Method.userLogin,
            parameters = mapOf(
                "username" to JSONValue.Str("me@example.com"),
                "password" to JSONValue.Str("hunter2"),
                "loginType" to JSONValue.Str("user"),
                "returnIsSubscriber" to JSONValue.Bool(true),
            ),
            now = fixedNow,
        )
        assertEquals("U-TOKEN", result.string("userAuthToken"))
        assertEquals(false, result.bool("isSubscriber"))

        val recorded = transport.requests
        assertEquals(1, recorded.size)
        val request = recorded.first()

        // Query carries partner_id + partner auth_token.
        assertEquals(
            "https://tuner.pandora.com/services/json/?partner_id=77&auth_token=P-TOKEN&method=auth.userLogin",
            request.url,
        )
        assertEquals("text/plain", request.contentType)

        // Body is Blowfish hex; decrypting recovers the expected JSON.
        val hex = request.body.decodeToString()
        assertTrue(hex.all { it.isDigit() || it in 'a'..'f' || it in 'A'..'F' })
        val json = PandoraCrypto.decryptFromHex(hex, PandoraAPI.encryptKey)
        // The per-chunk zero-pad survives decryption (aligned inputs gain no
        // extra block, partial ones pad with NULs) — trim before comparing,
        // same convention as the URLBuilder round-trip.
        val trimmed = json.takeWhile { it != 0.toByte() }.toByteArray()
        assertEquals(
            """{"loginType":"user","partnerAuthToken":"P-TOKEN","password":"hunter2","returnIsSubscriber":true,"syncTime":1760000000,"username":"me@example.com"}""",
            trimmed.decodeToString(),
        )
    }

    @Test
    fun faultPropagatesAsTypedError() = runTest {
        val fixture = """{"stat":"fail","code":1001,"message":"Invalid auth token"}""".toByteArray()
        val transport = MockTransport(listOf(Result.success(fixture)))
        val client = LegacyPandoraClient(transport)

        val error = assertThrows(PandoraAPIError::class.java) {
            kotlinx.coroutines.runBlocking {
                client.request(
                    method = "user.getStationList",
                    parameters = emptyMap(),
                    encrypt = true,
                    now = fixedNow,
                )
            }
        }
        assertTrue(error.isSessionExpired)
        assertEquals(1001, error.code)
    }

    @Test
    fun transportFailurePropagates() = runTest {
        val transport = MockTransport(listOf(Result.failure(PandoraTransportError("HTTP 503"))))
        val client = LegacyPandoraClient(transport)

        val error = assertThrows(PandoraTransportError::class.java) {
            kotlinx.coroutines.runBlocking {
                client.request(
                    method = PandoraAPI.Method.partnerLogin,
                    parameters = emptyMap(),
                    encrypt = false,
                    now = fixedNow,
                )
            }
        }
        assertEquals("HTTP 503", error.reason)
    }

    @Test
    fun authTokenWithReservedCharactersIsPercentEncoded() = runTest {
        val fixture = """{"stat":"ok","result":{}}""".toByteArray()
        val transport = MockTransport(listOf(Result.success(fixture)))

        val context = URLBuilder.Context(
            partnerId = "77",
            partnerAuthToken = "aZ+0/9=",
        )
        val client = LegacyPandoraClient(transport, URLBuilder(context = context))

        client.request(
            method = "user.getStationList",
            parameters = emptyMap(),
            encrypt = true,
            now = fixedNow,
        )

        val recorded = transport.requests
        assertEquals(1, recorded.size)
        val request = recorded.first()
        assertEquals(
            "https://tuner.pandora.com/services/json/?partner_id=77&auth_token=aZ%2B0%2F9%3D&method=user.getStationList",
            request.url,
        )
    }
}
