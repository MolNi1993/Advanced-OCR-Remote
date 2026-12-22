package app.advancedocrremote.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.advancedocrremote.BuildConfig
import app.advancedocrremote.Language
import app.advancedocrremote.Protocol
import app.advancedocrremote.R
import app.advancedocrremote.Repository
import app.advancedocrremote.net.Pairing
import java.io.File

@Composable
fun SettingsScreen(repo: Repository, pairing: Pairing, language: (String) -> Unit) {
    val c = LocalContext.current
    val link by repo.link.collectAsStateWithLifecycle()
    val state by repo.state.collectAsStateWithLifecycle()
    val autoStart by repo.store.autoStart.collectAsStateWithLifecycle()
    val autoSave by repo.store.autoSave.collectAsStateWithLifecycle()
    var ask by remember { mutableStateOf(false) }
    var choose by remember { mutableStateOf(false) }
    val lang = Language.code(c)
    val urls = LocalUriHandler.current

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp, 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.tab_settings), Modifier.padding(4.dp), style = MaterialTheme.typography.titleLarge)
        Panel {
            Title(R.string.set_pc)
            Row(Modifier.padding(horizontal = 18.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(pairing.name, style = MaterialTheme.typography.bodyLarge)
                    val at = repo.client?.endpoint?.let { "${it.first}:${it.second}" }
                    Text(listOfNotNull(state?.version?.let { stringResource(R.string.set_version, it) }, at).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                LinkBadge(link)
            }
            TextButton({ ask = true }, Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) { Text(stringResource(R.string.set_unpair)) }
        }
        Panel {
            Title(R.string.set_behaviour)
            Entry(stringResource(R.string.set_language), Language.ALL.first { it.first == lang }.second) { choose = true }
            Toggle(stringResource(R.string.set_autostart), stringResource(R.string.set_autostart_text), autoStart) { repo.store.setAutoStart(it) }
            Toggle(stringResource(R.string.set_autosave), stringResource(R.string.set_autosave_text), autoSave) { repo.store.setAutoSave(it) }
        }
        Panel {
            Title(R.string.set_help)
            Entry(stringResource(R.string.set_log), stringResource(R.string.set_log_text)) {
                val f = File(File(c.cacheDir, "protokoll").apply { mkdirs() }, "${BuildConfig.SAVE_FOLDER.replace(' ', '-')}-Remote-Log.txt")
                f.writeText(Protocol.read())
                view(c, repo, f, true)
            }
            if (BuildConfig.SOURCE_URL.isNotEmpty()) {
                Entry(stringResource(R.string.set_source), BuildConfig.SOURCE_URL.removePrefix("https://")) { runCatching { urls.openUri(BuildConfig.SOURCE_URL) } }
            }
        }
        Text(stringResource(R.string.app_name) + "\n" + stringResource(R.string.set_about, BuildConfig.VERSION_NAME), Modifier.padding(4.dp),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (choose) AlertDialog({ choose = false }, title = { Text(stringResource(R.string.set_language)) },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { LanguageList(lang) { choose = false; language(it) } } },
        confirmButton = { TextButton({ choose = false }) { Text(stringResource(R.string.cancel)) } })
    if (ask) AlertDialog({ ask = false },
        title = { Text(stringResource(R.string.set_unpair_question)) }, text = { Text(stringResource(R.string.set_unpair_text)) },
        confirmButton = { TextButton({ ask = false; repo.unpair() }) { Text(stringResource(R.string.set_unpair)) } },
        dismissButton = { TextButton({ ask = false }) { Text(stringResource(R.string.cancel)) } })
}

@Composable
private fun Entry(title: String, text: String, click: () -> Unit) = Column(Modifier.fillMaxWidth().clickable(onClick = click).padding(horizontal = 18.dp, vertical = 12.dp)) {
    Text(title, style = MaterialTheme.typography.bodyLarge)
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Title(res: Int) = Text(stringResource(res), Modifier.padding(start = 18.dp, top = 14.dp, bottom = 6.dp), style = MaterialTheme.typography.titleMedium)
