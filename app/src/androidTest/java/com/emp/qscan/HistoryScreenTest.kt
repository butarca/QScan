package com.emp.qscan

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.emp.qscan.ui.HistoryScreen
import com.emp.qscan.ui.theme.QScanTheme
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone
import org.junit.Rule
import org.junit.Test

class HistoryScreenTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun timeFollowsTheTimeZoneChangedWhileTheAppRuns() {
        val before = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
            val at = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply { clear(); set(2026, Calendar.DECEMBER, 20, 12, 8) }.time
            var screen by mutableIntStateOf(0)
            rule.setContent {
                key(screen) { QScanTheme { HistoryScreen(listOf(PastScan(1, "PKG-000123", at, emptyList())), null, {}, {}) } }
            }
            rule.onNodeWithText("12:08").assertExists()

            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
            screen++
            rule.onNodeWithText("21:08").assertExists()
        } finally {
            TimeZone.setDefault(before)
        }
    }
}
