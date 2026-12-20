package com.emp.qscan

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.emp.qscan.ui.LoginScreen
import com.emp.qscan.ui.ScanScreen
import com.emp.qscan.ui.theme.QScanTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SmallScreenTest {
    @get:Rule val rule = createComposeRule()

    /** The space a keyboard leaves in landscape. */
    @Test
    fun theFocusedLoginFieldIsVisibleNextToAnError() {
        var statusBar = 0
        rule.setContent {
            statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
            // Consumed, because the box already leaves out the keyboard that opens during the test.
            QScanTheme { Box { Box(Modifier.size(700.dp, 170.dp).consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))) { LoginScreen("10.0.2.2", R.string.error_credentials, false) { _, _, _ -> } } } }
        }
        for (label in listOf("Uporabniško ime", "Naslov strežnika", "Geslo", "Uporabniško ime")) {
            val field = rule.onNode(hasSetTextAction() and hasText(label))
            field.performSemanticsAction(SemanticsActions.RequestFocus)
            rule.waitForIdle()
            val node = field.fetchSemanticsNode()
            assertEquals(label, node.size.height.toFloat(), node.boundsInRoot.height, 1f)
            assertTrue("$label is under the status bar", node.boundsInRoot.top >= statusBar - 1)
        }
    }

    @Test
    fun theMenuIsReachableWithTheLargestTextAndAnError() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                QScanTheme { Box { Box(Modifier.size(360.dp, 640.dp)) { ScanScreen("Marko Zupan", LONG_ERROR, false, {}, {}, {}, {}) } } }
            }
        }
        val icon = rule.onNodeWithContentDescription("Odpri meni").fetchSemanticsNode().positionInRoot
        rule.onNodeWithContentDescription("Odpri meni").performClick()
        for (text in listOf("Opravila", "Zgodovina", "Odjava", "Poskusi znova")) rule.onNodeWithText(text).assertIsDisplayed()
        assertEquals(icon, rule.onNodeWithContentDescription("Zapri meni").fetchSemanticsNode().positionInRoot)
    }
}

private const val LONG_ERROR = "Koda ni prepoznana kot QScan paket. Preveri nalepko in poskusi znova."
