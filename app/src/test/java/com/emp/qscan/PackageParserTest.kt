package com.emp.qscan

import org.json.JSONException
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class PackageParserTest {
    @Test
    fun readsThePackageNumberFromNewAndOldLabels() {
        mapOf(
            """{"v":2,"id":"PKG-1"}""" to "PKG-1",
            """{"v":1,"id":" PKG-1 ","task":"MOVE","date":"26.11.2026"}""" to "PKG-1",
            """{"v":2,"id":"${"x".repeat(32)}"}""" to "x".repeat(32),
            """{"v":2,"id":"a.b"}""" to "a.b",
            """{"v":2,"id":"..."}""" to "...",
        ).forEach { (raw, id) -> assertEquals(raw, id, packageId(raw)) }
        listOf(
            "",
            "hello world",
            "[1,2]",
            """{"v":3,"id":"PKG-1"}""",
            """{"id":"PKG-1"}""",
            """{"v":2}""",
            """{"v":2,"id":null}""",
            """{"v":2,"id":"  "}""",
            """{"v":2,"id":"${"x".repeat(33)}"}""",
            """{"v":"2","id":"PKG-1"}""",
            """{"v":2.9,"id":"PKG-1"}""",
            """{"v":2.0,"id":"PKG-1"}""",
            """{"v":true,"id":"PKG-1"}""",
            """{"v":null,"id":"PKG-1"}""",
            """{"v":2,"id":12}""",
            """{"v":2,"id":{"x":1}}""",
            """{"v":2,"id":"."}""",
            """{"v":2,"id":" .. "}""",
        ).forEach { assertNull(it, packageId(it)) }
    }

    @Test
    fun readsAPackageFromTheServer() {
        assertEquals(
            PackageInfo("PKG-1", "2026-11-26", "Krhko", 3, Task(12, 2, TaskType.MOVE, "A-03-2")),
            readPackage(JSONObject("""{"id":"PKG-1","date":"2026-11-26","note":"Krhko","stepCount":3,"task":{"id":12,"step":2,"type":"MOVE","location":"A-03-2"}}""")),
        )
        assertEquals(
            PackageInfo("PKG-1", null, null, 1, Task(12, 1, TaskType.SHIP, null)),
            readPackage(JSONObject("""{"id":"PKG-1","date":null,"note":null,"stepCount":1,"task":{"id":12,"step":1,"type":"SHIP","location":null}}""")),
        )
        assertEquals(
            PackageInfo("PKG-1", null, null, 2, null),
            readPackage(JSONObject("""{"id":"PKG-1","date":null,"note":null,"stepCount":2,"task":null}""")),
        )
        listOf(
            """{}""",
            """{"id":"PKG-1","stepCount":1,"date":"26.11.2026","task":null}""",
            """{"id":"PKG-1","stepCount":1,"task":{"id":1,"step":1,"type":"DANCE"}}""",
        ).forEach { assertThrows(it, JSONException::class.java) { readPackage(JSONObject(it)) } }
    }

    @Test
    fun picksTheCodeBeingAimedAt() {
        val a = """{"v":2,"id":"PKG-A"}"""
        val b = """{"v":1,"id":"PKG-B","task":"SHIP"}"""
        val courier = "https://example.com"
        fun pick(vararg codes: SeenCode, finished: String? = null) = pickCode(codes.toList(), 100f, finished)

        assertNull(pick())
        assertNull("outside the viewfinder", pick(SeenCode(a, 51, 0), SeenCode(b, 0, -51)))
        assertEquals("nearest package", b, pick(SeenCode(a, 40, 0), SeenCode(b, -10, 5)))
        assertEquals("package before courier code", a, pick(SeenCode(courier, 0, 0), SeenCode(a, 40, 40)))
        assertEquals("only a foreign code", courier, pick(SeenCode(courier, 0, 0)))
        assertEquals("next package before finished one", b, pick(SeenCode(a, 0, 0), SeenCode(b, 40, 0), finished = a))
        assertEquals("finished package before courier code", a, pick(SeenCode(courier, 0, 0), SeenCode(a, 40, 0), finished = a))
    }
}
