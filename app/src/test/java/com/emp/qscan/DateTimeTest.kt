package com.emp.qscan

import com.emp.qscan.ui.dateTime
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Date
import java.util.TimeZone

class DateTimeTest {
    @Test
    fun followsTheTimeZoneOfThePhoneWhileTheAppRuns() {
        val before = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Europe/Ljubljana"))
            assertEquals("20. 12. 2026, 12:08", dateTime(Date(1_797_764_880_000)))
            assertEquals("12:08", dateTime(Date(1_797_764_880_000), "HH:mm"))
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
            assertEquals("20:08", dateTime(Date(1_797_764_880_000), "HH:mm"))
        } finally {
            TimeZone.setDefault(before)
        }
    }
}
