//
//  PlaybackGate.kt
//  app
//
//  The connection gate between the app and the playback engine.
//
//  Every command waits here for a live engine before it is issued. The
//  class exists because that wait is the part of the player that must
//  never hang: a command that waits forever is a command that never
//  reaches the engine, and the app looks perfectly healthy while
//  playing nothing (the "tap play, no music" defect this gate was
//  extracted to make testable).
//
//  The contract:
//  - `connect` publishes the engine and releases every waiter.
//  - `failAttempt` fails the current gate and arms a fresh one, so a
//    waiter resumes when the next attempt succeeds instead of hanging.
//  - `failFinal` fails the current gate for good — the engine gave up,
//    and waiters stop instead of spinning on a dead gate.
//  - `disconnect` drops the engine and re-arms the gate the same way a
//    failed attempt does.
//
//  Pure Kotlin on purpose: no Android imports, so the contract can be
//  exercised by a plain JVM unit test (PlaybackGateTest).
//

package dev.personal.amphora.player

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive

/**
 * The gate every playback command waits on. [T] is the engine handle
 * (a MediaController in the app; a String in the tests).
 */
class PlaybackGate<T> {

    /** The live engine, or null while nothing is connected. */
    @Volatile
    var engine: T? = null
        private set

    /** The gate currently in force. Re-armed on every failure. */
    private var deferred = CompletableDeferred<T>()

    /** Set when the engine gave up for good — waiters stop. */
    private var terminal = false

    /**
     * The engine connected: publish it and release every waiter.
     *
     * The completion happens *here*, synchronously — a command issued in
     * the same frame must not miss the connection.
     */
    @Synchronized
    fun connect(newEngine: T) {
        terminal = false
        engine = newEngine
        deferred.complete(newEngine)
    }

    /**
     * A connection attempt failed. The current gate fails (so waiters
     * wake up) and a fresh one is armed for the next attempt.
     */
    @Synchronized
    fun failAttempt(error: Throwable) {
        val failed = deferred
        deferred = CompletableDeferred()
        failed.completeExceptionally(error)
    }

    /**
     * The engine gave up for good: the current gate fails and no fresh
     * one is armed, so waiters stop instead of waiting for a connection
     * that will never come.
     */
    @Synchronized
    fun failFinal(error: Throwable) {
        terminal = true
        val failed = deferred
        deferred = CompletableDeferred()
        failed.completeExceptionally(error)
    }

    /**
     * Arms a fresh gate after a terminal failure: the engine gets
     * another chance, and the waiters pick the new gate up instead of
     * stopping for good.
     */
    @Synchronized
    fun rearm() {
        terminal = false
        deferred = CompletableDeferred()
    }

    /**
     * The engine went away: drop it and re-arms the gate, exactly like a
     * failed attempt — the next connection releases the waiters.
     */
    @Synchronized
    fun disconnect(error: Throwable) {
        engine = null
        failAttempt(error)
    }

    /**
     * Waits for a live engine.
     *
     * Returns the engine, or null when the engine gave up for good or
     * the caller was cancelled. A failed attempt does not end the wait:
     * the loop picks up the freshly armed gate.
     */
    suspend fun await(): T? {
        while (currentCoroutineContext().isActive) {
            val live = engine
            if (live != null) return live
            // The engine gave up for good: stop waiting.
            if (terminal) return null
            val gate = deferred
            try {
                return gate.await()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                if (terminal) return null
                // The attempt failed; a reconnect may have armed a new
                // gate by now — wait for that one.
            }
        }
        return null
    }
}
