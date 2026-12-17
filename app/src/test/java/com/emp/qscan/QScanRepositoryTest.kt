package com.emp.qscan

import kotlinx.coroutines.runBlocking
import org.json.JSONException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.CompletableFuture

class QScanRepositoryTest {
    @Test
    fun completesTheServerAddress() {
        mapOf(
            "192.168.1.20" to "http://192.168.1.20:3000",
            " 10.0.2.2:3000/ " to "http://10.0.2.2:3000",
            "http://laptop.local:8080" to "http://laptop.local:8080",
            "HTTPS://qscan.example" to "https://qscan.example:3000",
        ).forEach { (input, url) -> assertEquals(input, url, serverUrl(input)) }
        listOf("", "192.168.1,20", "192.168.1.20:99999", "192.168.1.20:0", "ftp://laptop", "laptop/login", "moj prenosnik")
            .forEach { assertNull(it, serverUrl(it)) }
    }

    @Test
    fun readsServerAnswers() {
        val pkg = """"package":{"id":"PKG-1","stepCount":1,"task":null}"""
        val info = PackageInfo("PKG-1", null, null, 1, null)
        assertEquals(Answer(Scan(57, info), null), readAnswer("""{"scanId":57,$pkg}"""))
        assertEquals(Answer(Scan(57, info), null), readAnswer("{$pkg}", scanId = 57))
        assertEquals(Answer(Scan(57, info), R.string.error_task_taken), readAnswer("""{"error":"task_not_open",$pkg}""", scanId = 57))
        mapOf(
            "package_not_found" to R.string.error_unknown_package,
            "unauthorized" to R.string.error_expired,
            "server_error" to R.string.error_server,
        ).forEach { (code, message) -> assertEquals(code, Answer(null, message), readAnswer("""{"error":"$code"}""")) }
        listOf("", "<html>", "{}", "{$pkg}").forEach { assertThrows(it, JSONException::class.java) { readAnswer(it) } }
    }

    @Test
    fun sendsTheTokenAndReadsErrorAnswers() {
        val server = ServerSocket(0, 1, InetAddress.getLoopbackAddress())
        val request = CompletableFuture.supplyAsync {
            server.accept().use { socket ->
                val input = socket.getInputStream()
                val text = StringBuilder()
                while (!text.endsWith("}")) text.append(input.read().toChar())
                val body = """{"error":"task_not_open"}"""
                socket.getOutputStream().write("HTTP/1.1 409 Conflict\r\nContent-Length: ${body.length}\r\n\r\n$body".toByteArray())
                text.toString()
            }
        }
        val response = server.use {
            runBlocking { post("http://127.0.0.1:${it.localPort}/tasks/1/complete", JSONObject("""{"scanId":57}"""), "abc") }
        }

        assertEquals(409, response.status)
        assertEquals("""{"error":"task_not_open"}""", response.body)
        val sent = request.get()
        assertTrue(sent, sent.startsWith("POST /tasks/1/complete "))
        assertTrue(sent, sent.contains("Authorization: Bearer abc"))
        assertTrue(sent, sent.endsWith("""{"scanId":57}"""))
    }

    @Test
    fun givesUpWhenTheServerDoesNotAnswer() {
        // Accepts the connection but never replies.
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            val start = System.nanoTime()
            assertThrows(IOException::class.java) {
                runBlocking { post("http://127.0.0.1:${server.localPort}/login", JSONObject()) }
            }
            assertTrue((System.nanoTime() - start) / 1e9 < 6)
        }
    }
}
