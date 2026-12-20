package com.emp.qscan

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.emp.qscan.ui.LoginScreen
import com.emp.qscan.ui.theme.QScanTheme
import org.junit.Rule
import org.junit.Test

class LoginScreenTest {
    @get:Rule val rule = createComposeRule()

    // Not performTextInput: it opens the real keyboard, which takes the room the test needs.
    private fun SemanticsNodeInteraction.type(text: String) =
        performSemanticsAction(SemanticsActions.SetText) { it(AnnotatedString(text)) }

    @Test
    fun aFailedLoginScrollsTheErrorAndTheButtonIntoView() {
        var error by mutableStateOf<Int?>(null)
        rule.setContent {
            QScanTheme {
                Box(Modifier.size(640.dp, 300.dp)) {
                    LoginScreen("http://192.168.1.20:3000", error, false) { _, _, _ -> error = R.string.error_credentials }
                }
            }
        }
        rule.onNodeWithText("Uporabniško ime").type("ana")
        rule.onNodeWithText("Geslo").type("napacno")
        // The title says "Prijava" too: the button is the one that clicks.
        val button = rule.onNode(hasText("Prijava") and hasClickAction())
        button.performScrollTo().performClick()

        rule.onNodeWithText("Napačno uporabniško ime ali geslo.").assertIsDisplayed()
        button.assertIsDisplayed()
        // The page went down to them: the hero at the top is out of sight.
        rule.onNodeWithText("Skeniraj paket. Opravi korak.").assertIsNotDisplayed()
    }

    @Test
    fun anErrorThatIsAlreadySetOnANewScreenIsScrolledTo() {
        // A session that ended while scanning: the screen is new and the error is already there.
        rule.setContent {
            QScanTheme {
                Box(Modifier.size(640.dp, 300.dp)) {
                    LoginScreen("http://192.168.1.20:3000", R.string.error_credentials, false) { _, _, _ -> }
                }
            }
        }
        rule.onNodeWithText("Napačno uporabniško ime ali geslo.").assertIsDisplayed()
        rule.onNodeWithText("Skeniraj paket. Opravi korak.").assertIsNotDisplayed()
    }

    @Test
    fun aRotationDoesNotScrollToTheErrorAgain() {
        val tester = StateRestorationTester(rule)
        tester.setContent {
            QScanTheme {
                Box(Modifier.size(640.dp, 300.dp)) {
                    LoginScreen("http://192.168.1.20:3000", R.string.error_credentials, false) { _, _, _ -> }
                }
            }
        }
        // The page has scrolled to the error; the user scrolls back up to the hero.
        rule.onNodeWithText("Skeniraj paket. Opravi korak.").performScrollTo().assertIsDisplayed()

        tester.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("Skeniraj paket. Opravi korak.").assertIsDisplayed()
    }
}
