package app.advancedocrremote.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.advancedocrremote.BuildConfig
import app.advancedocrremote.Message
import app.advancedocrremote.Protocol
import app.advancedocrremote.R
import app.advancedocrremote.Repository
import app.advancedocrremote.net.BadOfferException
import app.advancedocrremote.net.parseOffer
import kotlinx.coroutines.CancellationException
import java.io.IOException

@Composable
fun PairScreen(repo: Repository, link: String?, offered: (String?) -> Unit, waitingFiles: Int, scan: () -> Unit, modifier: Modifier = Modifier) {
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<Message?>(null) }
    var paste by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val urls = LocalUriHandler.current

    LaunchedEffect(link) {
        if (link == null) return@LaunchedEffect
        error = null
        busy = true
        try {
            repo.pair(parseOffer(link))
        } catch (e: CancellationException) {
            throw e
        } catch (e: BadOfferException) {
            error = Message(if (e.tooNew) R.string.err_new_qr else R.string.err_bad_qr)
        } catch (e: Exception) {
            Protocol.error("Pairing", e)
            error = if (e is IOException) Message(R.string.err_pair_offline) else repo.describe(e)
        } finally {
            busy = false
            offered(null)
        }
    }

    Column(
        modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ScanPage(0.55f, true, Modifier.size(108.dp, 140.dp))
        Spacer(Modifier.height(28.dp))
        Text(stringResource(R.string.pair_title), style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.pair_text), style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 420.dp))
        Spacer(Modifier.height(24.dp))
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, shape = MaterialTheme.shapes.large,
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                listOf(R.string.pair_step1, R.string.pair_step2, R.string.pair_step3).forEachIndexed { i, s ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(Modifier.size(28.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), Alignment.Center) {
                            Text("${i + 1}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Text(stringResource(s), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        error?.let {
            Spacer(Modifier.height(16.dp))
            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium, modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()) {
                Text(it.text(context), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
        if (waitingFiles > 0) {
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.pair_waiting_files, waitingFiles), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(24.dp))
        Button(scan, enabled = !busy, modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().height(56.dp)) {
            if (busy) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp)
                Text(stringResource(R.string.pair_running), Modifier.padding(start = 12.dp))
            } else {
                Icon(Icons.Outlined.QrCodeScanner, null)
                Text(stringResource(R.string.pair_scan), Modifier.padding(start = 10.dp), style = MaterialTheme.typography.titleMedium)
            }
        }
        TextButton({ paste = true }, enabled = !busy) { Text(stringResource(R.string.pair_link)) }
        if (BuildConfig.PC_APP_URL.isNotEmpty()) {
            TextButton({ runCatching { urls.openUri(BuildConfig.PC_APP_URL) } }) { Text(stringResource(R.string.pair_get_pc)) }
        }
        Text(stringResource(R.string.pair_need_version), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
    }

    if (paste) PasteDialog({ paste = false }) { paste = false; offered(it) }
}

@Composable
private fun PasteDialog(dismiss: () -> Unit, done: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(stringResource(R.string.pair_link)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.pair_link_hint))
                OutlinedTextField(text, { text = it }, label = { Text(stringResource(R.string.pair_link_label)) }, maxLines = 4)
            }
        },
        confirmButton = { TextButton({ done(text) }, enabled = text.isNotBlank()) { Text(stringResource(R.string.pair_connect)) } },
        dismissButton = { TextButton(dismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
