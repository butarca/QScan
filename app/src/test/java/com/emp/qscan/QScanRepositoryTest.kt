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
import java.util.Date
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
    fun readsTheHistory() {
        val answer = readList(
            """[{"id":57,"packageId":"PKG-1","scannedAt":"2026-12-20T09:15:00Z","completed":[
                {"step":2,"type":"MOVE","location":"A-03-2"},{"step":3,"type":"SHIP","location":null}]},
                {"id":56,"packageId":"PKG-2","scannedAt":"1970-01-01T00:00:01Z","completed":[]}]""",
            ::readScans,
        )
        assertEquals(
            listOf(
                PastScan(57, "PKG-1", Date(1_797_758_100_000), listOf(CompletedTask(TaskType.MOVE, "A-03-2"), CompletedTask(TaskType.SHIP, null))),
                PastScan(56, "PKG-2", Date(1_000), emptyList()),
            ),
            answer.value,
        )
        assertNull(answer.error)
        assertEquals(Answer(emptyList<PastScan>(), null), readList("[]", ::readScans))
        assertEquals(Answer(null, R.string.error_expired), readList("""{"error":"unauthorized"}""", ::readScans))
        assertEquals(Answer(null, R.string.error_server), readList("{}", ::readScans))
        listOf("", "<html>", "[1]", """[{"id":1,"packageId":"PKG-1","scannedAt":"danes","completed":[]}]""")
            .forEach { assertThrows(it, JSONException::class.java) { readList(it, ::readScans) } }
    }

    @Test
    fun readsTheTaskList() {
        val answer = readList(
            """[{"id":13,"packageId":"PKG-1","step":3,"type":"SHIP","location":"Rampa 2","dueAt":"2026-12-20T09:15:00Z"},
                {"id":14,"packageId":"PKG-2","step":1,"type":"INSPECT","location":null,"dueAt":null}]""",
            ::readTasks,
        )
        assertEquals(
            Answer(listOf(OpenTask("PKG-1", TaskType.SHIP, "Rampa 2", Date(1_797_758_100_000)), OpenTask("PKG-2", TaskType.INSPECT, null, null)), null),
            answer,
        )
        listOf("""[{"packageId":"PKG-1","type":"CARRY","location":null,"dueAt":null}]""", """[{"packageId":"PKG-1","type":"SHIP","location":null,"dueAt":"jutri"}]""")
            .forEach { assertThrows(it, JSONException::class.java) { readList(it, ::readTasks) } }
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
