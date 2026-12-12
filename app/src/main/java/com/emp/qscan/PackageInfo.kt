package com.emp.qscan

import androidx.annotation.StringRes
import org.json.JSONException
import org.json.JSONObject
import kotlin.math.abs

enum class Task(@param:StringRes val label: Int, @param:StringRes val hint: Int) {
    INSPECT(R.string.task_inspect, R.string.task_inspect_hint),
    MOVE(R.string.task_move, R.string.task_move_hint),
    SHIP(R.string.task_ship, R.string.task_ship_hint),
}

data class PackageInfo(
    val id: String,
    val date: String?,
    val task: Task,
    val location: String?,
    val note: String?,
)

private val ISO_DATE = Regex("""\d{4}-(0[1-9]|1[0-2])-(0[1-9]|[12]\d|3[01])""")

/** Phase 1 QR payload: {"v":1,"id":"…","task":"INSPECT|MOVE|SHIP","date":"YYYY-MM-DD","loc":"…","note":"…"}. Returns null when unusable. */
fun parsePackage(raw: String): PackageInfo? {
    val json = try {
        JSONObject(raw.trim())
    } catch (_: JSONException) {
        return null
    }
    if (json.optInt("v") != 1) return null
    val id = json.text("id") ?: return null
    val task = Task.entries.firstOrNull { it.name.equals(json.optString("task"), ignoreCase = true) } ?: return null
    val date = json.text("date")?.also { if (!ISO_DATE.matches(it)) return null }
    val location = json.text("loc")
    // "Move it to the given location" is useless without one.
    if (task == Task.MOVE && location == null) return null
    return PackageInfo(id, date, task, location, json.text("note"))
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
    return aimed.firstOrNull { it != finished && parsePackage(it) != null }
        ?: aimed.firstOrNull { it == finished }
        ?: aimed.firstOrNull()
}
