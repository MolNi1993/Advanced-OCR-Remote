package app.advancedocrremote

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import app.advancedocrremote.net.OcrSettings
import app.advancedocrremote.net.Pairing
import app.advancedocrremote.net.PcEvent
import app.advancedocrremote.net.PcItem
import app.advancedocrremote.net.PcState
import app.advancedocrremote.net.Progress
import app.advancedocrremote.ui.AppTheme
import app.advancedocrremote.ui.LanguageScreen
import app.advancedocrremote.ui.Main
import app.advancedocrremote.ui.Sources
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Bildschirmfotos mit erfundenen Beispieldaten für die README: SHOTS=<Ordner> SHOT_LANGS=en,de,…
 * Alle Bilder haben dieselbe Größe (540 × 1200 Pixel).
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = App::class, qualifiers = "en-w360dp-h800dp-hdpi")
class ScreensTest(private val lang: String) {
    companion object {
        @JvmStatic @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun languages() = (System.getenv("SHOT_LANGS") ?: "en").split(",")
        private val NAMES = mapOf(
            "en" to listOf("Community_Newsletter_2026-03.pdf", "Lecture_Notes_Chapter_4.pdf", "Library_Annual_Report.pdf", "Invoice.jpg"),
            "de" to listOf("Gemeindeblatt_2026-03.pdf", "Vorlesungsskript_Kapitel_4.pdf", "Jahresbericht_Bibliothek.pdf", "Rechnung.jpg"),
            "fr" to listOf("Bulletin_communal_2026-03.pdf", "Notes_de_cours_chapitre_4.pdf", "Rapport_annuel_bibliotheque.pdf", "Facture.jpg"),
            "ru" to listOf("Вестник_общины_2026-03.pdf", "Конспект_лекций_глава_4.pdf", "Отчёт_библиотеки.pdf", "Счёт.jpg"),
            "zh" to listOf("社区通讯_2026-03.pdf", "课堂讲义_第4章.pdf", "图书馆年度报告.pdf", "发票.jpg"),
            "hi" to listOf("समुदाय_समाचार_2026-03.pdf", "व्याख्यान_नोट्स_अध्याय_4.pdf", "पुस्तकालय_रिपोर्ट.pdf", "बिल.jpg"),
        )
        private val OCR = mapOf("en" to listOf("eng", "deu"), "de" to listOf("deu", "eng"), "fr" to listOf("fra", "eng"),
            "ru" to listOf("rus", "eng"), "zh" to listOf("chi_sim", "eng"), "hi" to listOf("hin", "eng"))
        private val LANGS = listOf("eng" to "English", "deu" to "Deutsch", "fra" to "Français", "ltz" to "Lëtzebuergesch", "rus" to "Русский",
            "chi_sim" to "中文（简体）", "hin" to "हिन्दी", "spa" to "Español", "ita" to "Italiano", "por" to "Português").map { listOf(it.first, it.second) }
    }

    @get:Rule(order = 0) val locale = object : ExternalResource() {
        override fun before() = RuntimeEnvironment.setQualifiers("+$lang")
    }
    @get:Rule(order = 1) val rule = createAndroidComposeRule<ComponentActivity>()
    private val out = System.getenv("SHOTS")
    private val repo get() = (rule.activity.application as App).repo
    private val tab = MutableStateFlow(MainActivity.TAB_JOB)
    private fun str(id: Int) = rule.activity.getString(id)

    @Before fun need() = assumeTrue(out != null)

    private val names = NAMES[lang] ?: NAMES.getValue("en")
    private val base = PcState(v = 3, session = "a", pc = "OFFICE-PC", version = "2.0.0", engine = "NVIDIA CUDA – NVIDIA GeForce RTX 3090",
        settings = OcrSettings("maximum", OCR[lang] ?: listOf("eng")), languages = LANGS)
    private val running = base.copy(running = true, progress = Progress(0.46, 151, 178, 2, 3, 7, 18, "abgleich"), items = listOf(
        PcItem("1", names[0], 2, "done", mine = true, results = mapOf("pdf" to 1_700_000L, "report" to 400L)),
        PcItem("2", names[1], 18, "running", mine = true),
        PcItem("3", names[2], 4, "waiting", mine = true),
        PcItem("4", names[3], 1, "waiting", queued = true, mine = true)))
    private val done = base.copy(items = running.items.map { it.copy(status = "done", queued = false,
        results = mapOf("pdf" to 1_700_000L, "txt" to 4000L, "report" to 400L)) }, event = PcEvent(1, "finished", 4, 4), progress = Progress(1.0))

    private fun <T> set(field: String, v: T) {
        val f = Repository::class.java.getDeclaredField(field).apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST") (f.get(repo) as MutableStateFlow<T>).value = v
    }

    private var still = false
    /** Ohne Daueranimation darf die Testuhr frei laufen, dann erscheinen auch Menüs und Dialoge. */
    private fun tap(text: String) {
        still = true
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.onNodeWithText(text).apply { runCatching { performScrollTo() } }.performClick()
        rule.waitForIdle()
    }

    private fun show(dark: Boolean, state: PcState?, link: Link, paired: Boolean = true) {
        RuntimeEnvironment.setQualifiers(if (dark) "+night" else "+notnight")
        Language.choose(rule.activity, lang)
        rule.mainClock.autoAdvance = false
        if (paired) set("_pairing", Pairing("a", "OFFICE-PC", 47866, listOf("192.168.1.20"), "A".repeat(43), "t"))
        set("_state", state); set("_link", link)
        rule.setContent { AppTheme(dark) { Surface(color = MaterialTheme.colorScheme.background) {
            Main(repo, tab, MutableStateFlow(null), MutableStateFlow(emptyList<Uri>()), Sources({}, {}, {}, {})) {} } } }
        set("_state", state); set("_link", link)
        rule.mainClock.advanceTimeBy(1500)
    }

    private fun shot(name: String) {
        rule.mainClock.advanceTimeBy(800)
        if (still) rule.waitForIdle()
        captureScreenRoboImage("$out/$lang/$name.png")
    }

    @Test fun koppeln() { show(false, null, Link.UNPAIRED, false); shot("01-pair") }
    @Test fun lauf() { show(false, running, Link.ONLINE); shot("02-running") }
    @Test fun hinzufuegen() { show(false, base, Link.ONLINE); tap(str(R.string.add)); shot("03-add") }
    @Test fun datei() { set("_saved", setOf("a:1:1700000", "a:2:1700000")); show(true, done, Link.ONLINE); tap(names[0]); shot("04-result") }
    @Test fun optionen() { show(true, base, Link.ONLINE); tap(str(R.string.more_options)); shot("05-options") }
    @Test fun einstellungen() { tab.value = MainActivity.TAB_SETTINGS; show(false, base, Link.ONLINE); shot("06-settings") }
    @Test fun sprache() {
        rule.setContent { AppTheme(false) { Surface(color = MaterialTheme.colorScheme.background) { LanguageScreen(lang) { } } } }
        rule.waitForIdle(); shot("00-language")
    }
    /** Kleines Display mit großer Systemschrift: nichts darf abgeschnitten sein (Bild nur zur Prüfung). */
    @Test @Config(qualifiers = "en-w360dp-h640dp-hdpi") fun grosse_schrift() {
        RuntimeEnvironment.setFontScale(1.5f); show(false, running, Link.ONLINE); shot("large-font")
        rule.onNodeWithText(str(R.string.tab_settings)).assertExists()
        rule.onNode(hasText(str(R.string.section_ocr))).assertExists()
    }
}
