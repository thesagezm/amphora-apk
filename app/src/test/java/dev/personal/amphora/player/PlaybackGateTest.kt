//
//  PlaybackGateTest.kt
//  app
//
//  The regression tests for the gate every playback command waits on.
//
//  These exist because of a real defect: the MediaController connect
//  path never completed the gate, so `play`, `pause` and `enqueue` all
//  waited forever and no command ever reached ExoPlayer — the app
//  looked healthy and played nothing. The gate is the seam that bug
//  lived in, so the contract lives in a test.
//

package dev.personal.amphora.player

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackGateTest {

    /** The engine connected: every waiter is released with it. */
    @Test
    fun `connect releases the waiters`() = runTest {
        val gate = PlaybackGate<String>()
        val waiter = async { gate.await() }

        gate.connect("engine")

        assertEquals("engine", waiter.await())
        assertEquals("engine", gate.engine)
    }

    /**
     * The A9.1 regression in its exact shape: a command that waits
     * while the engine is down must not hang when the engine arrives.
     */
    @Test
    fun `a waiter is released by the connection that follows it`() = runTest {
        val gate = PlaybackGate<String>()
        val waiter = async { gate.await() }

        gate.connect("engine")

        assertEquals("engine", waiter.await())
    }

    /** A failed attempt wakes the waiters and arms a fresh gate. */
    @Test
    fun `a failed attempt does not hang the waiters`() = runTest {
        val gate = PlaybackGate<String>()
        val waiter = async { gate.await() }

        gate.failAttempt(IllegalStateException("connect failed"))

        // The waiter is awake again — it must not be stuck on the dead
        // gate; it waits for the next attempt.
        assertTrue(!waiter.isCompleted)

        gate.connect("engine")

        assertEquals("engine", waiter.await())
    }

    /** A terminal failure ends the wait instead of spinning on a dead
     *  gate. */
    @Test
    fun `a terminal failure ends the wait`() = runTest {
        val gate = PlaybackGate<String>()

        gate.failFinal(IllegalStateException("no engine"))

        assertNull(gate.await())
    }

    /**
     * The engine went away: the gate forgets it and re-arms, so the
     * next connection releases the waiters again.
     */
    @Test
    fun `a disconnect drops the engine and re-arms the gate`() = runTest {
        val gate = PlaybackGate<String>()
        gate.connect("first")

        gate.disconnect(IllegalStateException("service killed"))

        assertNull(gate.engine)

        val waiter = async { gate.await() }
        gate.connect("second")

        assertEquals("second", waiter.await())
    }

    /**
     * After a terminal failure the engine gets another chance: the gate
     * is re-armed and the next connection releases the waiters.
     */
    @Test
    fun `a re-armed gate accepts a new connection after a terminal failure`() = runTest {
        val gate = PlaybackGate<String>()
        gate.failFinal(IllegalStateException("no engine"))

        gate.rearm()

        val waiter = async { gate.await() }
        gate.connect("engine")

        assertEquals("engine", waiter.await())
    }

    /** Commands issued while the engine is down wait for it instead of
     *  being dropped. */
    @Test
    fun `commands issued before the connection are not lost`() = runTest {
        val gate = PlaybackGate<String>()
        val issued = CompletableDeferred<String>()

        val command = async {
            val engine = gate.await()
            issued.complete(engine!!)
        }

        // The engine arrives a moment later — the command must still run.
        gate.connect("engine")

        assertEquals("engine", issued.await())
        assertTrue(command.isCompleted)
    }
}
