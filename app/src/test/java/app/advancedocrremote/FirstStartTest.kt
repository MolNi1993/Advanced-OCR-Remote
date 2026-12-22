package app.advancedocrremote

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Erster Start: Sprachauswahl, danach die App in der gewählten Sprache. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = App::class, qualifiers = "de-w412dp-h892dp-xhdpi")
class FirstStartTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Before fun need() = assumeTrue(BuildConfig.ASK_LANGUAGE)

    @Test fun waehlt_sprache() {
        rule.onNodeWithText("Choose your language").assertExists()          // Vorgabe Englisch, auch auf deutschem System
        rule.onNodeWithText("Français").performClick()
        rule.onNodeWithText("Choisir la langue").assertExists()
        rule.mainClock.autoAdvance = false                                  // die Kopplungsseite hat eine Daueranimation
        rule.onNodeWithText("Continuer").performClick()
        rule.mainClock.advanceTimeBy(1500)
        rule.onNodeWithText("Se connecter au PC").assertExists()
        assertEquals("fr", Language.code(rule.activity))
        assertEquals("fr", rule.activity.resources.configuration.locales[0].language)
    }
}
