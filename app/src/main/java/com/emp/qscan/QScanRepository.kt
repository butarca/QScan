package com.emp.qscan

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import kotlin.concurrent.thread

/** A package opened by scan [id], which the server needs to complete its tasks. */
data class Scan(val id: Int, val pkg: PackageInfo)

/** [scan] is what to show now, or null to leave the screen as it is. [error] is the string resource of a message. */
data class Answer(val scan: Scan?, val error: Int?)

/** Talks to the QScan server and remembers the login. The API is described in docs/SPECIFIKACIJA.md, 7.2. */
class QScanRepository(private val prefs: SharedPreferences) {
    /** Null when nobody is logged in. */
    val userName: String? get() = prefs.getString("name", null)
    val server: String get() = prefs.getString("server", null).orEmpty()

    /** Returns the string resource of the message to show, or null when the login succeeded. */
    suspend fun login(address: String, username: String, password: String): Int? {
        val server = serverUrl(address) ?: return R.string.error_address
        return try {
            val response = post("$server/login", JSONObject().put("username", username).put("password", password))
            when (response.status) {
                200 -> {
                    val body = JSONObject(response.body)
                    val token = body.getString("token")
                    val name = body.getString("name")
                    prefs.edit { putString("server", server).putString("token", token).putString("name", name) }
                    null
                }
                401 -> R.string.error_credentials
                else -> R.string.error_server
            }
        } catch (_: IOException) {
            R.string.error_unreachable
        } catch (_: JSONException) {
            R.string.error_server // something else answers at this address
        }
    }

    suspend fun scan(packageId: String): Answer =
        ask("/packages/${URLEncoder.encode(packageId, "UTF-8").replace("+", "%20")}/scan")

    /** Safe to repeat when the answer got lost: the server completes a task only once. */
    suspend fun complete(scanId: Int, taskId: Int): Answer =
        ask("/tasks/$taskId/complete", JSONObject().put("scanId", scanId), scanId)

    private suspend fun ask(path: String, body: JSONObject? = null, scanId: Int? = null): Answer = try {
        val answer = readAnswer(post(server + path, body, prefs.getString("token", null)).body, scanId)
        if (answer.error == R.string.error_expired) prefs.edit { remove("token").remove("name") }
        answer
    } catch (_: IOException) {
        Answer(null, R.string.error_unreachable)
    } catch (_: JSONException) {
        Answer(null, R.string.error_server)
    }

    /** Always logs out on the phone. If the server cannot be told, the token expires there by itself. */
    suspend fun logout() {
        val token = prefs.getString("token", null)
        prefs.edit { remove("token").remove("name") }
        try {
            post("$server/logout", token = token)
        } catch (_: IOException) {
        }
    }
}

private val ADDRESS = Regex("""(https?://)?([A-Za-z0-9.-]+)(?::(\d{1,5}))?/?""", RegexOption.IGNORE_CASE)

/** "192.168.1.20" → "http://192.168.1.20:3000". Returns null when the text is not a server address. */
fun serverUrl(input: String): String? {
    val (scheme, host, port) = ADDRESS.matchEntire(input.trim())?.destructured ?: return null
    val number = if (port.isEmpty()) 3000 else port.toInt()
    if (number !in 1..65535) return null
    return "${scheme.lowercase().ifEmpty { "http://" }}$host:$number"
}

/** Reads the answer to a scan, or to a task completed under [scanId]. Throws [JSONException] when it is not from a QScan server. */
fun readAnswer(body: String, scanId: Int? = null): Answer {
    val json = JSONObject(body)
    fun scan() = Scan(scanId ?: json.getInt("scanId"), readPackage(json.getJSONObject("package")))
    return when (json.optString("error")) {
        "" -> Answer(scan(), null)
        "task_not_open" -> Answer(scan(), R.string.error_task_taken)
        "package_not_found" -> Answer(null, R.string.error_unknown_package)
        "unauthorized" -> Answer(null, R.string.error_expired)
        else -> Answer(null, R.string.error_server)
    }
}

class Response(val status: Int, val body: String)

/** Throws [IOException] when there is no answer within 5 seconds. The server may still have handled the request. */
suspend fun post(url: String, body: JSONObject? = null, token: String? = null): Response =
    // Looking up the address has no timeout and cannot be interrupted, so it is left behind on its own thread.
    withTimeoutOrNull(TIMEOUT_MS.toLong()) {
        suspendCancellableCoroutine { answer -> thread { answer.resumeWith(runCatching { send(url, body, token) }) } }
    } ?: throw SocketTimeoutException()

private const val TIMEOUT_MS = 5_000

private fun send(url: String, body: JSONObject?, token: String?): Response {
    val connection = URL(url).openConnection() as HttpURLConnection
    try {
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.requestMethod = "POST"
        // A reused connection may already be closed by the server; Android would then silently send the request again.
        connection.setRequestProperty("Connection", "close")
        if (token != null) connection.setRequestProperty("Authorization", "Bearer $token")
        if (body != null) {
            connection.setRequestProperty("Content-Type", "application/json")
            connection.doOutput = true
            connection.outputStream.use { it.write(body.toString().toByteArray()) }
        }
        val status = connection.responseCode
        val stream = if (status < 400) connection.inputStream else connection.errorStream
        return Response(status, stream?.use { it.reader().readText() }.orEmpty())
    } finally {
        connection.disconnect()
    }
}
