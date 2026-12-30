package com.tifunction.xo.muxlauncher.mux

import java.net.InetAddress
import java.net.ServerSocket
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the client puts on the wire, seen by a server on this machine that answers one request. */
class MuxClientTest {

    private fun requestSeen(call: (MuxClient) -> Unit): String = ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
        var seen = ""
        val answering = thread {
            server.accept().use { socket ->
                val reader = socket.getInputStream().bufferedReader()
                seen = generateSequence { reader.readLine() }.takeWhile { it.isNotEmpty() }.joinToString("\n")
                socket.getOutputStream().write("HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\n{}".toByteArray())
            }
        }
        call(MuxClient(MuxLocal(url = "http://127.0.0.1:${server.localPort}", signIn = SignInForm("/in", "u", "p", cookie = "sid"))))
        answering.join(5_000)
        seen
    }

    @Test
    fun theTokenIsSentAsABearerAndTheCookieIsNot() {
        val seen = requestSeen { client -> assertEquals(MuxAnswer.Ok("{}", null), client.get("/api", MuxKey.Token("abc"))) }
        assertTrue(seen, seen.contains("Authorization: Bearer abc"))
        assertFalse(seen, seen.contains("Cookie:"))
    }

    @Test
    fun theCookieIsSentWithoutAToken() {
        val seen = requestSeen { client -> client.get("/list", MuxKey.Cookie("xyz")) }
        assertTrue(seen, seen.contains("Cookie: sid=xyz"))
        assertFalse(seen, seen.contains("Authorization:"))
    }
}
