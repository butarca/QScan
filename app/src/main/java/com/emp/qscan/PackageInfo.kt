package com.emp.qscan

import androidx.annotation.StringRes
import org.json.JSONException
import org.json.JSONObject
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

private val ISO_DATE = Regex("""\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12]\d|3[01])""")

/** Reads a package from a server answer. Throws [JSONException] when it is not what docs/SPECIFIKACIJA.md, 7.2 promises. */
fun readPackage(json: JSONObject) = PackageInfo(
    id = json.getString("id"),
    date = json.text("date")?.also { if (!ISO_DATE.matches(it)) throw JSONException("date: $it") },
    note = json.text("note"),
    stepCount = json.getInt("stepCount"),
    task = if (json.isNull("task")) null else json.getJSONObject("task").let { task ->
        val type = task.getString("type")
        Task(
            task.getInt("id"),
            task.getInt("step"),
            TaskType.entries.firstOrNull { it.name == type } ?: throw JSONException("type: $type"),
            task.text("location"),
        )
    },
)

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
    if (json.optInt("v") !in 1..2) return null
    return json.text("id")?.takeIf { it.length <= 32 }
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
