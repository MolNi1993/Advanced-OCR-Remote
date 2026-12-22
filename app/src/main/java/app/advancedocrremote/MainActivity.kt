package app.advancedocrremote

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.IntentCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import app.advancedocrremote.net.PAIR_SCHEMES
import app.advancedocrremote.ui.AppTheme
import app.advancedocrremote.ui.LanguageScreen
import app.advancedocrremote.ui.Main
import app.advancedocrremote.ui.Sources
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    private val repo get() = (application as App).repo
    private val tab = MutableStateFlow(TAB_JOB)
    /** Kopplungslink aus Scanner, Zwischenablage oder Kamera-App. */
    private val offer = MutableStateFlow<String?>(null)
    /** Geteilte Dateien, die auf die Kopplung warten. */
    private val held = MutableStateFlow<List<Uri>>(emptyList())

    private val pickFiles = registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { send(it) }
    private val pickPhotos = registerForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(50)) { send(it) }
    private val scanQr = registerForActivityResult(ScanContract()) { r -> r.contents?.let { offer.value = it } }
    private val scanDoc = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            GmsDocumentScanningResult.fromActivityResultIntent(r.data)?.pdf?.uri?.let {
                val time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"))
                repo.send(listOf(it), getString(R.string.scan_name, time))
            }
        }
    }
    private val askNotify = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun attachBaseContext(base: Context) = super.attachBaseContext(Language.wrap(base))

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handle(intent)
        val sources = Sources(
            files = { pickFiles.launch(arrayOf("application/pdf", "image/*")) },
            photos = { pickPhotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            scan = ::scanDocument,
            qr = {
                scanQr.launch(ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE).setBeepEnabled(false)
                    .setOrientationLocked(true).setCaptureActivity(PortraitCaptureActivity::class.java)
                    .setPrompt(getString(R.string.pair_scan_prompt)))
            },
        )
        setContent {
            AppTheme {
                var chosen by rememberSaveable { mutableStateOf(Language.chosen(this)) }
                if (chosen) Main(repo, tab, offer, held, sources, ::changeLanguage)
                else Scaffold { pad -> LanguageScreen(Language.code(this), Modifier.padding(pad)) { chosen = true; changeLanguage(it) } }
            }
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                visible = true
                repo.attach()
                Notifications.clearFinished(this@MainActivity)
                try {
                    repo.busy.collect {
                        if (it) {
                            RemoteService.start(this@MainActivity)
                            askForNotifications()
                        }
                    }
                } finally {
                    visible = false
                    repo.detach()
                }
            }
        }
        // Dateien, die vor dem Koppeln geteilt wurden, nach dem Verbinden senden
        lifecycleScope.launch {
            repo.pairing.collect { if (it != null && held.value.isNotEmpty()) { val l = held.value; held.value = emptyList(); send(l) } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handle(intent)
    }

    private fun changeLanguage(code: String) {
        val old = Language.code(this)
        Language.choose(this, code)
        if (code != old) recreate()
    }

    private fun handle(i: Intent) {
        i.getStringExtra(TAB)?.let { tab.value = it }
        when (i.action) {
            Intent.ACTION_VIEW -> if (i.data?.scheme in PAIR_SCHEMES) offer.value = i.dataString
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(i, Intent.EXTRA_STREAM, Uri::class.java)?.let { send(listOf(it)) }
            Intent.ACTION_SEND_MULTIPLE ->
                send(IntentCompat.getParcelableArrayListExtra(i, Intent.EXTRA_STREAM, Uri::class.java).orEmpty())
        }
    }

    private fun send(uris: List<Uri>) {
        // Nur Inhalte anderer Apps annehmen, nie Pfade in den eigenen App-Speicher
        val ok = uris.filter { it.scheme == "content" && it.authority != "$packageName.dateien" }
        if (ok.isEmpty()) return
        tab.value = TAB_JOB
        if (repo.pairing.value == null) held.value += ok else repo.send(ok)
    }

    private fun scanDocument() {
        val o = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_PDF)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
        runCatching {
            GmsDocumentScanning.getClient(o).getStartScanIntent(this)
                .addOnSuccessListener { scanDoc.launch(IntentSenderRequest.Builder(it).build()) }
                .addOnFailureListener { scannerMissing(it) }
        }.onFailure { scannerMissing(it) }
    }

    private fun scannerMissing(e: Throwable) {
        Protocol.error("Document scanner", e)
        repo.notice(Message(R.string.err_scanner))
    }

    private var asked = false
    private fun askForNotifications() {
        if (Build.VERSION.SDK_INT >= 33 && !asked) {
            asked = true
            askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    companion object {
        const val TAB = "tab"
        const val TAB_JOB = "job"
        const val TAB_RESULTS = "results"
        const val TAB_SETTINGS = "settings"
        @Volatile var visible = false
            private set
    }
}
