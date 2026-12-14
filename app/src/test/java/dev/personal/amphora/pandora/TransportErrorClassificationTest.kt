//
//  TransportErrorClassificationTest.kt
//  app
//
//  Port of PandoraCoreTests/TransportErrorCopyTests.swift's
//  `testURLErrorClassification` — the cause classification the iOS
//  URLError path provided (timeout / unreachable / network failure).
//  URLError is Apple-only, so the test lives with the adapter that
//  does the classification (the app's OkHttp transports), exactly as
//  the core suite's header says.
//
//  Port delta: the JVM has no URLError, so the cases are the
//  exceptions that carry the same causes — OkHttp's call timeout (an
//  `InterruptedIOException` reading "timeout"), a socket timeout, an
//  unknown host and a refused connection (the network is not there),
//  and everything else (a TLS failure, an interrupted read).
//

package dev.personal.amphora.pandora

import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import org.junit.Assert.assertEquals
import org.junit.Test

class TransportErrorClassificationTest {

    @Test
    fun timeoutIsItsOwnReason() {
        assertEquals("timeout", classifyIOException(SocketTimeoutException("timeout")))
        // OkHttp's own call timeout — an InterruptedIOException, not a
        // SocketTimeoutException.
        assertEquals("timeout", classifyIOException(InterruptedIOException("timeout")))
    }

    @Test
    fun noConnectionIsUnreachable() {
        assertEquals("unreachable", classifyIOException(UnknownHostException("api.pandora.com")))
        assertEquals("unreachable", classifyIOException(ConnectException("Connection refused")))
    }

    @Test
    fun everythingElseIsANetworkFailure() {
        assertEquals("network failure", classifyIOException(IOException("TLS handshake failed")))
        assertEquals("network failure", classifyIOException(InterruptedIOException("interrupted")))
    }
}
