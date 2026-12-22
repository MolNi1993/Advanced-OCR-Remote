package app.advancedocrremote.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.advancedocrremote.MainActivity
import app.advancedocrremote.Message
import app.advancedocrremote.R
import app.advancedocrremote.Repository
import app.advancedocrremote.mime
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

/** Wege, auf denen Dateien und Kopplungscodes in die App kommen. */
class Sources(val files: () -> Unit, val photos: () -> Unit, val scan: () -> Unit, val qr: () -> Unit)

@Composable
fun Main(repo: Repository, tab: MutableStateFlow<String>, offer: MutableStateFlow<String?>,
         held: MutableStateFlow<List<Uri>>, sources: Sources, language: (String) -> Unit) {
    val pairing by repo.pairing.collectAsStateWithLifecycle()
    val current by tab.collectAsStateWithLifecycle()
    val waiting by held.collectAsStateWithLifecycle()
    val snack = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(Unit) { repo.messages.collect { snack.showSnackbar(it.text(context)) } }

    val p = pairing
    val link by offer.collectAsStateWithLifecycle()
    if (p == null) {
        Scaffold(snackbarHost = { SnackbarHost(snack) }) { pad ->
            PairScreen(repo, link, { offer.value = it }, waiting.size, sources.qr, Modifier.padding(pad))
        }
        return
    }
    LaunchedEffect(link) { if (link != null) offer.value = null }     // schon gekoppelt
    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        bottomBar = {
            NavigationBar {
                listOf(
                    Triple(MainActivity.TAB_JOB, Icons.Outlined.DocumentScanner, R.string.tab_job),
                    Triple(MainActivity.TAB_RESULTS, Icons.Outlined.Folder, R.string.tab_results),
                    Triple(MainActivity.TAB_SETTINGS, Icons.Outlined.Settings, R.string.tab_settings),
                ).forEach { (key, icon, label) ->
                    NavigationBarItem(current == key, { tab.value = key }, { Icon(icon, null) }, label = { FitText(stringResource(label), MaterialTheme.typography.labelMedium) })
                }
            }
        },
    ) { pad ->
        Crossfade(current, Modifier.padding(pad), label = "tab") {
            when (it) {
                MainActivity.TAB_RESULTS -> ResultsScreen(repo)
                MainActivity.TAB_SETTINGS -> SettingsScreen(repo, p, language)
                else -> JobScreen(repo, p, sources)
            }
        }
    }
}

/** Einzeiliger Text, der bei großer Systemschrift schrumpft, statt umzubrechen oder abgeschnitten zu werden. */
@Composable
fun FitText(text: String, style: TextStyle) = Text(text, style = style, maxLines = 1, softWrap = false,
    autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = style.fontSize, stepSize = 0.5.sp))

/** Öffnet oder teilt eine Datei aus dem App-Speicher. */
fun view(c: Context, repo: Repository, f: File, share: Boolean) {
    val uri = repo.shareUri(f)
    val type = mime(f.name)
    val i = if (share) {
        Intent.createChooser(Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, uri)
            .apply { clipData = android.content.ClipData.newRawUri(f.name, uri) }
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null)
    } else {
        Intent(Intent.ACTION_VIEW).setDataAndType(uri, type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    try {
        c.startActivity(i)
    } catch (_: ActivityNotFoundException) {
        repo.notice(Message(R.string.err_no_viewer))
    }
}
