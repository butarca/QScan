package com.emp.qscan

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emp.qscan.ui.ScanScreen
import com.emp.qscan.ui.theme.QScanTheme
import org.junit.Rule
import org.junit.Test

class ScanScreenMenuTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun menuIsHiddenUntilTheIconIsTapped() {
        rule.setContent { QScanTheme { ScanScreen("Ana Kovač", null, false, {}, {}, {}, {}) } }
        rule.onNodeWithText("Odjava").assertDoesNotExist()

        rule.onNodeWithContentDescription("Odpri meni").performClick()
        rule.onNodeWithText("Opravila").assertIsDisplayed()
        rule.onNodeWithText("Zgodovina").assertIsDisplayed()
        rule.onNodeWithText("Odjava").assertIsDisplayed()

        rule.onNodeWithContentDescription("Zapri meni").performClick()
        rule.onNodeWithText("Odjava").assertDoesNotExist()
    }
}
