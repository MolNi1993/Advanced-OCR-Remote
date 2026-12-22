package app.advancedocrremote.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.advancedocrremote.Message
import app.advancedocrremote.Protocol
import app.advancedocrremote.R
import app.advancedocrremote.Repository
import app.advancedocrremote.net.ResultFile
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(repo: Repository) {
    val state by repo.state.collectAsStateWithLifecycle()
    val downloading by repo.downloading.collectAsStateWithLifecycle()
    var list by remember { mutableStateOf<List<ResultFile>?>(null) }
    var error by remember { mutableStateOf<Message?>(null) }
    var loading by remember { mutableStateOf(false) }
    var again by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<ResultFile?>(null) }
    val c = LocalContext.current

    // Neu laden beim Öffnen, beim Herunterziehen und wenn ein Auftrag fertig wird
    LaunchedEffect(again, state?.event?.seq, state?.session) {
        val client = repo.client ?: return@LaunchedEffect
        loading = true
        try {
            list = client.results()
            error = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Protocol.error("Results", e)
            error = repo.describe(e)
        } finally {
            loading = false
        }
    }
    PullToRefreshBox(loading && list != null, { again++ }, Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "kopf") {
                Column(Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                    Text(stringResource(R.string.tab_results), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.results_folder), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val l = list
            error?.let { e -> item(key = "fehler") { Text(e.text(c), Modifier.padding(4.dp), color = MaterialTheme.colorScheme.error) } }
            when {
                l == null && error == null -> item(key = "laden") { Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) { CircularProgressIndicator() } }
                l != null && l.isEmpty() -> item(key = "leer") {
                    Text(stringResource(R.string.results_empty), Modifier.fillMaxWidth().padding(32.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                l != null -> items(l, key = { it.name }) { r ->
                    Panel(Modifier.clickable { picked = r }) {
                        Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (r.name.endsWith(".pdf", true)) Icons.Outlined.PictureAsPdf else Icons.Outlined.Description, null, tint = MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                                Text(r.name, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(formatTime(r.time) + " · " + formatSize(r.size), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                downloading[r.name]?.let { LinearProgressIndicator({ it }, Modifier.fillMaxWidth().padding(top = 6.dp), drawStopIndicator = {}) }
                            }
                        }
                    }
                }
            }
        }
    }
    picked?.let { r ->
        fun act(block: suspend () -> Unit) { picked = null; repo.command("Ergebnis") { block() } }
        Sheet(r.name, { picked = null }) {
            FileActions({ act { view(c, repo, repo.fetch(r), false) } }, { act { view(c, repo, repo.fetch(r), true) } },
                { act { repo.saveToDownloads(repo.fetch(r)); repo.notice(Message(R.string.msg_saved)) } })
        }
    }
}

@Composable
fun FileActions(open: () -> Unit, share: () -> Unit, save: () -> Unit) {
    SheetRow(Icons.Outlined.Visibility, stringResource(R.string.open), click = open)
    SheetRow(Icons.Outlined.Share, stringResource(R.string.share), click = share)
    SheetRow(Icons.Outlined.SaveAlt, stringResource(R.string.save), click = save)
}
