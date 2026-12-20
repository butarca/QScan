package com.emp.qscan

import androidx.annotation.StringRes
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

enum class TaskType(@param:StringRes val label: Int, @param:StringRes val hint: Int) {
    INSPECT(R.string.task_inspect, R.string.task_inspect_hint),
    MOVE(R.string.task_move, R.string.task_move_hint),
    SHIP(R.string.task_ship, R.string.task_ship_hint),
}

data class Task(val id: Int, val step: Int, val type: TaskType, val location: String?)

/** [task] is the next open task, or null when all are completed. */
data class PackageInfo(
    val id: String,
    val date: String?,
    val note: String?,
    val stepCount: Int,
    val task: Task?,
)

/** One of the user's own earlier scans and the tasks completed with it. */
data class PastScan(val id: Int, val packageId: String, val scannedAt: Date, val completed: List<CompletedTask>)

data class CompletedTask(val type: TaskType, val location: String?)

/** A task that is next on its package and waits for the user. [dueAt] is null when it has no due time. */
data class OpenTask(val packageId: String, val type: TaskType, val location: String?, val dueAt: Date?)

private val ISO_DATE = Regex("""\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12]\d|3[01])""")

/** Reads a package from a server answer. Throws [JSONException] when it is not what docs/SPECIFIKACIJA.md, 7.2 promises. */
fun readPackage(json: JSONObject) = PackageInfo(
    id = json.getString("id"),
    date = json.text("date")?.also { if (!ISO_DATE.matches(it)) throw JSONException("date: $it") },
    note = json.text("note"),
    stepCount = json.getInt("stepCount"),
    task = if (json.isNull("task")) null else json.getJSONObject("task").let {
        Task(it.getInt("id"), it.getInt("step"), it.taskType(), it.text("location"))
    },
)

/** Reads the scan history from a server answer. Throws [JSONException] like [readPackage]. */
fun readScans(json: JSONArray): List<PastScan> = json.objects().map { scan ->
    PastScan(
        id = scan.getInt("id"),
        packageId = scan.getString("packageId"),
        scannedAt = utcTime(scan.getString("scannedAt")),
        completed = scan.getJSONArray("completed").objects().map { CompletedTask(it.taskType(), it.text("location")) },
    )
}

/** Reads the task list from a server answer. Throws [JSONException] like [readPackage]. */
fun readTasks(json: JSONArray): List<OpenTask> = json.objects().map {
    OpenTask(it.getString("packageId"), it.taskType(), it.text("location"), it.text("dueAt")?.let(::utcTime))
}

private fun utcTime(text: String): Date =
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") }
        .parse(text, ParsePosition(0)) ?: throw JSONException("time: $text")

private fun JSONArray.objects() = List(length(), ::getJSONObject)

private fun JSONObject.taskType(): TaskType =
    getString("type").let { type -> TaskType.entries.firstOrNull { it.name == type } ?: throw JSONException("type: $type") }

/**
 * Package number from a QR code: {"v":2,"id":"…"}, or null when it is not a QScan code.
 * Labels with "v":1 also hold package data, which is ignored because the server has the current one.
 */
fun packageId(raw: String): String? {
    val json = try {
        JSONObject(raw.trim())
    } catch (_: JSONException) {
        return null
    }
    // opt* would turn "2", 2.9 or {"x":1} into a valid version or id.
    if ((json.opt("v") as? Int) !in 1..2) return null
    // "." and ".." would be resolved as path segments in the request URL.
    return (json.opt("id") as? String)?.trim()?.takeIf { it.isNotEmpty() && it.length <= 32 && it != "." && it != ".." }
}

private fun JSONObject.text(key: String): String? = if (isNull(key)) null else optString(key).trim().ifEmpty { null }

/** A QR code in the camera picture; [dx] and [dy] are its distance in pixels from the middle of the viewfinder. */
data class SeenCode(val raw: String, val dx: Int, val dy: Int)

/**
 * Picks the code the worker is aiming at: centred inside the viewfinder (a square of [side] pixels), nearest first.
 * A new QScan code beats [finished], the package just completed, which beats any other QR code.
 */
fun pickCode(codes: List<SeenCode>, side: Float, finished: String?): String? {
    val aimed = codes
        .filter { abs(it.dx) <= side / 2 && abs(it.dy) <= side / 2 }
        .sortedBy { it.dx * it.dx + it.dy * it.dy }
        .map { it.raw }
    return aimed.firstOrNull { it != finished && packageId(it) != null }
        ?: aimed.firstOrNull { it == finished }
        ?: aimed.firstOrNull()
}
