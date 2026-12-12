package com.emp.qscan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PackageParserTest {
    @Test
    fun validPayload() {
        val p = parsePackage("""{"v":1,"id":"PKG-000123","date":"2026-11-26","task":"MOVE","loc":"A-03-2","note":"Krhko"}""")
        assertEquals(PackageInfo("PKG-000123", "2026-11-26", Task.MOVE, "A-03-2", "Krhko"), p)
    }

    @Test
    fun optionalFieldsMissing() {
        val p = parsePackage("""{"v":1,"id":"PKG-1","task":"inspect"}""")
        assertEquals(PackageInfo("PKG-1", null, Task.INSPECT, null, null), p)
    }

    @Test
    fun rejectsInvalid() {
        listOf(
            "",
            "hello world",
            "[1,2]",
            """{"v":2,"id":"PKG-1","task":"SHIP"}""",
            """{"id":"PKG-1","task":"SHIP"}""",
            """{"v":1,"task":"SHIP"}""",
            """{"v":1,"id":"  ","task":"SHIP"}""",
            """{"v":1,"id":"PKG-1","task":"DANCE"}""",
            """{"v":1,"id":"PKG-1","task":"SHIP","date":"26.11.2026"}""",
            """{"v":1,"id":"PKG-1","task":"SHIP","date":"2026-13-45"}""",
            """{"v":1,"id":"PKG-1","task":"SHIP","date":"2026-00-10"}""",
            """{"v":1,"id":"PKG-1","task":"MOVE"}""",
            """{"v":1,"id":"PKG-1","task":"MOVE","loc":" "}""",
        ).forEach { assertNull(it, parsePackage(it)) }
    }

    @Test
    fun picksTheCodeBeingAimedAt() {
        val a = """{"v":1,"id":"PKG-A","task":"SHIP"}"""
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
