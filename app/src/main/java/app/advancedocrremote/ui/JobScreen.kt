package app.advancedocrremote.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.advancedocrremote.Link
import app.advancedocrremote.Message
import app.advancedocrremote.R
import app.advancedocrremote.Repository
import app.advancedocrremote.Upload
import app.advancedocrremote.UploadStatus
import app.advancedocrremote.itemKey
import app.advancedocrremote.net.Pairing
import app.advancedocrremote.net.PcItem
import app.advancedocrremote.net.PcState

@Composable
fun JobScreen(repo: Repository, pairing: Pairing, sources: Sources) {
    val state by repo.state.collectAsStateWithLifecycle()
    val link by repo.link.collectAsStateWithLifecycle()
    val uploads by repo.uploads.collectAsStateWithLifecycle()
    val saved by repo.saved.collectAsStateWithLifecycle()
    val downloading by repo.downloading.collectAsStateWithLifecycle()
    var adding by rememberSaveable { mutableStateOf(false) }
    var picked by remember { mutableStateOf<PcItem?>(null) }
    val s = state

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item(key = "kopf") { Header(pairing.name, s, link) }
            if (link == Link.OFFLINE) item(key = "offline") { OfflineCard(pairing.name, repo::reconnect) }
            if (s != null) {
                val online = link == Link.ONLINE
                item(key = "stand") { ProgressCard(s, online, repo) }
                item(key = "erkennung") { OcrCard(s, online, repo) }
            }
            if (s != null || uploads.isNotEmpty()) item(key = "dateien") {
                Panel {
                    Row(Modifier.padding(start = 18.dp, end = 8.dp, top = 6.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.section_files), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        if (s?.items?.any { it.done } == true)
                            TextButton({ repo.command("Liste") { it.remove() } }, enabled = link == Link.ONLINE) { Text(stringResource(R.string.clear_done)) }
                    }
                    if (uploads.isEmpty() && s?.items.isNullOrEmpty())
                        Text(stringResource(R.string.files_empty), Modifier.padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    uploads.forEach { UploadRow(it, repo) }
                    s?.items?.asReversed()?.forEach { i ->
                        ItemRow(i, s, itemKey(s, i) in saved, downloading[i.id]) { picked = i }
                    }
                    if (uploads.isNotEmpty() || !s?.items.isNullOrEmpty()) Spacer(Modifier.size(6.dp))
                }
            }
        }
        ExtendedFloatingActionButton({ adding = true }, Modifier.align(Alignment.BottomEnd).padding(16.dp),
            containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
            Icon(Icons.Default.Add, null)
            Text(stringResource(R.string.add), Modifier.padding(start = 10.dp))
        }
    }
    if (adding) AddSheet({ adding = false }, sources)
    picked?.let { i ->
        val live = s?.items?.firstOrNull { it.id == i.id }
        if (live == null || s == null) picked = null else ItemSheet(live, s, repo) { picked = null }
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    Surface(modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column { content() }
    }

@Composable
private fun Header(name: String, s: PcState?, link: Link) {
    Row(Modifier.padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val engine = s?.engine?.substringAfter(": ")?.takeIf { it.isNotBlank() && link == Link.ONLINE }
            if (engine != null) Text(engine, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        LinkBadge(link)
    }
}

@Composable
fun LinkBadge(link: Link) {
    val (text, dot) = when (link) {
        Link.ONLINE -> R.string.link_online to Color(0xFF14B8A6)
        Link.OFFLINE -> R.string.link_offline to MaterialTheme.colorScheme.error
        else -> R.string.link_connecting to Color(0xFFF0A020)
    }
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).background(dot, CircleShape))
            Text(stringResource(text), Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun OfflineCard(name: String, retry: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer) {
        Column(Modifier.padding(18.dp)) {
            Text(stringResource(R.string.offline_title, name), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.offline_text), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(retry, Modifier.padding(top = 12.dp)) { Text(stringResource(R.string.retry), color = MaterialTheme.colorScheme.onErrorContainer) }
        }
    }
}

// ------------------------------------------------------------------ Fortschritt
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgressCard(s: PcState, online: Boolean, repo: Repository) {
    val c = LocalContext.current
    val p = s.progress
    var ask by remember { mutableStateOf(false) }
    val open = s.items.filter { !it.done }
    val ev = s.event
    val finished = !s.running && open.isEmpty() && ev != null
    Panel {
        Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            ScanPage(if (s.running) p.fraction.toFloat() else if (finished && ev.kind == "finished") 1f else 0f,
                s.running && !s.paused && online, Modifier.size(84.dp, 110.dp))
            Column(Modifier.weight(1f)) {
                if (s.running) {
                    val pct = stringResource(R.string.percent, (p.fraction * 100).toInt())
                    Text(pct, style = MaterialTheme.typography.displaySmall)
                    Text(when {
                        s.cancelling -> stringResource(R.string.cancelling)
                        s.paused -> stringResource(R.string.paused)
                        else -> stageText(c, p.stage)
                    }, style = MaterialTheme.typography.titleMedium)
                    if (p.files > 0) Text(
                        if (p.pages > 0) stringResource(R.string.progress_place, p.file, p.files, p.page, p.pages)
                        else stringResource(R.string.progress_file, p.file, p.files),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(listOfNotNull(p.remaining?.let { stringResource(R.string.remaining, formatDuration(it)) },
                        stringResource(R.string.elapsed, formatDuration(p.elapsed))).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(stringResource(when {
                        finished && ev.kind == "finished" -> if (ev.ok < ev.n) R.string.done_errors else R.string.done_ok
                        ev?.kind == "cancelled" && open.any { it.status == "cancelled" } -> R.string.done_cancelled
                        ev?.kind == "failed" && open.any { it.status == "error" } -> R.string.done_failed
                        open.isNotEmpty() -> R.string.waiting_title
                        else -> R.string.idle_title
                    }), style = MaterialTheme.typography.headlineMedium)
                    val detail = when {
                        finished && ev.n > 0 -> pluralStringResource(R.plurals.done_count, ev.n, ev.ok, ev.n)
                        ev?.kind == "failed" && open.any { it.status == "error" } -> ev.message
                        open.isNotEmpty() -> pluralStringResource(R.plurals.pages, open.sumOf { it.pages }, open.sumOf { it.pages })
                        else -> stringResource(R.string.idle_text)
                    }
                    Text(detail, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 4, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (s.running || open.isNotEmpty()) FlowRow(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (s.running) {
                Button({ repo.command("Pause") { it.pause(!s.paused) } }, enabled = online && !s.cancelling) {
                    Text(stringResource(if (s.paused) R.string.resume else R.string.pause))
                }
                OutlinedButton({ ask = true }, enabled = online && !s.cancelling) { Text(stringResource(R.string.cancel)) }
            } else {
                Button({ repo.command("Start") { it.start() } }, enabled = online) {
                    Icon(Icons.Default.PlayArrow, null, Modifier.size(20.dp))
                    Text(stringResource(R.string.start), Modifier.padding(start = 6.dp))
                }
            }
        }
    }
    if (ask) AlertDialog({ ask = false },
        title = { Text(stringResource(R.string.cancel_question)) }, text = { Text(stringResource(R.string.cancel_text)) },
        confirmButton = { TextButton({ ask = false; repo.command("Abbruch") { it.cancel() } }) { Text(stringResource(R.string.cancel)) } },
        dismissButton = { TextButton({ ask = false }) { Text(stringResource(R.string.keep_going)) } })
}

// ------------------------------------------------------------------ Erkennung
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OcrCard(s: PcState, online: Boolean, repo: Repository) {
    val o = s.settings
    var more by rememberSaveable { mutableStateOf(false) }
    var langs by rememberSaveable { mutableStateOf(false) }
    val modes = listOf("standard" to R.string.mode_standard, "advanced" to R.string.mode_advanced, "maximum" to R.string.mode_maximum)
    Panel {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Text(stringResource(R.string.section_ocr), style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                modes.forEachIndexed { i, (key, label) ->
                    SegmentedButton(o.mode == key, { repo.changeSettings { it.copy(mode = key) } }, SegmentedButtonDefaults.itemShape(i, modes.size),
                        enabled = online, icon = {}) { FitText(stringResource(label), MaterialTheme.typography.labelLarge) }
                }
            }
            Text(stringResource(when (o.mode) {
                "standard" -> R.string.mode_standard_text; "advanced" -> R.string.mode_advanced_text; else -> R.string.mode_maximum_text
            }), Modifier.padding(top = 8.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (s.running) Text(stringResource(R.string.next_run), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary)
        }
        HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth().clickable(online) { langs = true }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.languages), style = MaterialTheme.typography.bodyLarge)
                Text(o.languages.joinToString(", ") { s.languageName(it) }, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        HorizontalDivider(Modifier.padding(horizontal = 18.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Row(Modifier.fillMaxWidth().clickable { more = !more }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.more_options), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Icon(if (more) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AnimatedVisibility(more) {
            Column(Modifier.padding(bottom = 8.dp)) {
                Toggle(stringResource(R.string.existing_text), null, o.existing_text == "force", online) { on ->
                    repo.changeSettings { it.copy(existing_text = if (on) "force" else "skip") } }
                Toggle(stringResource(R.string.save_txt), null, o.save_txt, online) { on -> repo.changeSettings { it.copy(save_txt = on) } }
                Toggle(stringResource(R.string.save_report), null, o.save_report, online) { on -> repo.changeSettings { it.copy(save_report = on) } }
            }
        }
    }
    if (langs) LanguageDialog(s, { langs = false }) { sel -> langs = false; repo.changeSettings { it.copy(languages = sel) } }
}

@Composable
fun Toggle(title: String, text: String?, on: Boolean, enabled: Boolean = true, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(on, enabled, Role.Switch, onValueChange = change).padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (text != null) Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(on, null, enabled = enabled)
    }
}

@Composable
private fun LanguageDialog(s: PcState, dismiss: () -> Unit, done: (List<String>) -> Unit) {
    var sel by remember { mutableStateOf(s.settings.languages) }
    var search by rememberSaveable { mutableStateOf("") }
    AlertDialog(dismiss,
        title = { Text(stringResource(R.string.languages_title)) },
        text = {
            Column {
                OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.languages_search)) }, singleLine = true)
                val list = s.languages.filter { it.size == 2 && (search.isBlank() || it.any { x -> x.contains(search.trim(), true) }) }
                LazyColumn(Modifier.padding(top = 8.dp).heightIn(max = 380.dp)) {
                    items(list, key = { it[0] }) { (code, name) ->
                        val on = code in sel
                        Row(Modifier.fillMaxWidth().toggleable(on, role = Role.Checkbox, onValueChange = { sel = if (it) sel + code else sel - code })
                            .padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(on, null)
                            Text(name, Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton({ done(sel) }, enabled = sel.isNotEmpty()) { Text(stringResource(R.string.apply)) } },
        dismissButton = { TextButton(dismiss) { Text(stringResource(R.string.cancel)) } })
}

// ------------------------------------------------------------------ Dateien
@Composable
private fun FileRow(name: String, detail: String, icon: @Composable () -> Unit, error: Boolean = false, progress: Float? = null,
                    click: (() -> Unit)? = null, end: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().then(if (click != null) Modifier.clickable(onClick = click) else Modifier).padding(horizontal = 18.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp), Alignment.Center) { icon() }
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.MiddleEllipsis)
            Text(detail, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis,
                color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant)
            if (progress != null) LinearProgressIndicator({ progress }, Modifier.fillMaxWidth().padding(top = 6.dp).clip(CircleShape), drawStopIndicator = {})
        }
        end()
    }
}

@Composable
private fun UploadRow(u: Upload, repo: Repository) {
    val c = LocalContext.current
    val failed = u.status == UploadStatus.FAILED
    FileRow(u.name, when (u.status) {
        UploadStatus.PREPARING -> stringResource(R.string.up_preparing)
        UploadStatus.WAITING -> stringResource(R.string.up_waiting)
        UploadStatus.SENDING -> stringResource(R.string.up_sending, formatSize(u.sent), formatSize(u.size))
        UploadStatus.FAILED -> u.error?.text(c).orEmpty()
    }, icon = {
        if (failed) Icon(Icons.Outlined.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
        else CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp)
    }, error = failed, progress = if (u.status == UploadStatus.SENDING && u.size > 0) u.sent.toFloat() / u.size else null) {
        if (failed) Column(horizontalAlignment = Alignment.End) {
            if (u.file != null) TextButton({ repo.retry(u.id) }) { Text(stringResource(R.string.retry)) }
            TextButton({ repo.dismiss(u.id) }) { Text(stringResource(R.string.dismiss)) }
        }
    }
}

@Composable
private fun ItemRow(i: PcItem, s: PcState, saved: Boolean, loading: Float?, click: () -> Unit) {
    val state = when (i.status) {
        "running" -> stringResource(R.string.status_running)
        "done" -> stringResource(if (saved) R.string.status_done_saved else R.string.status_done)
        "error" -> i.error.ifBlank { stringResource(R.string.status_error) }
        "cancelled" -> stringResource(R.string.status_cancelled)
        else -> stringResource(if (i.queued) R.string.status_queued else R.string.status_waiting)
    }
    FileRow(i.name, if (i.status == "error") state else pluralStringResource(R.plurals.pages, i.pages, i.pages) + " · " + state, icon = {
        when (i.status) {
            "running" -> CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.5.dp)
            "done" -> Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.secondary)
            "error" -> Icon(Icons.Outlined.ErrorOutline, null, tint = MaterialTheme.colorScheme.error)
            "cancelled" -> Icon(Icons.Outlined.RemoveCircleOutline, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> Icon(Icons.Outlined.Schedule, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }, error = i.status == "error", progress = loading, click = click)
}

// -------------------------------------------------------------------- Menüs
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(title: String, dismiss: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Text(title, Modifier.padding(horizontal = 24.dp).padding(bottom = 8.dp), style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.MiddleEllipsis)
        content()
        Spacer(Modifier.size(20.dp))
    }
}

@Composable
fun SheetRow(icon: ImageVector, title: String, text: String? = null, click: () -> Unit) = ListItem(
    headlineContent = { Text(title) }, supportingContent = text?.let { { Text(it) } }, leadingContent = { Icon(icon, null) },
    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    modifier = Modifier.clickable(onClick = click).padding(horizontal = 8.dp).semantics { contentDescription = title })

@Composable
private fun AddSheet(dismiss: () -> Unit, src: Sources) = Sheet(stringResource(R.string.add), dismiss) {
    SheetRow(Icons.Outlined.FileOpen, stringResource(R.string.add_files), stringResource(R.string.add_files_text)) { dismiss(); src.files() }
    SheetRow(Icons.Outlined.DocumentScanner, stringResource(R.string.add_scan), stringResource(R.string.add_scan_text)) { dismiss(); src.scan() }
    SheetRow(Icons.Outlined.PhotoLibrary, stringResource(R.string.add_photos), stringResource(R.string.add_photos_text)) { dismiss(); src.photos() }
}

@Composable
private fun ItemSheet(i: PcItem, s: PcState, repo: Repository, dismiss: () -> Unit) {
    val c = LocalContext.current
    fun act(block: suspend () -> Unit) {
        dismiss()
        repo.command("Datei") { block() }
    }
    Sheet(i.name, dismiss) {
        if (i.status == "error" && i.error.isNotBlank()) Text(i.error, Modifier.padding(horizontal = 24.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.error)
        if (i.results.containsKey("pdf")) FileActions(
            open = { act { view(c, repo, repo.fetch(i, "pdf"), false) } },
            share = { act { view(c, repo, repo.fetch(i, "pdf"), true) } },
            save = { act { repo.saveToDownloads(repo.fetch(i, "pdf")); repo.markSaved(itemKey(s, i)); repo.notice(Message(R.string.msg_saved)) } },
        )
        if (i.results.containsKey("txt")) SheetRow(Icons.Outlined.FileOpen, stringResource(R.string.open_txt)) { act { view(c, repo, repo.fetch(i, "txt"), false) } }
        if (i.results.containsKey("report")) SheetRow(Icons.Outlined.FileOpen, stringResource(R.string.open_report)) { act { view(c, repo, repo.fetch(i, "report"), false) } }
        if (i.status != "running") SheetRow(Icons.Outlined.RemoveCircleOutline, stringResource(R.string.remove_from_list)) {
            dismiss(); repo.command("Liste") { it.remove(listOf(i.id)) }
        }
    }
}
