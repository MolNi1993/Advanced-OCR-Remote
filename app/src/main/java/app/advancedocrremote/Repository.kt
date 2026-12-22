package app.advancedocrremote

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import app.advancedocrremote.net.ApiException
import app.advancedocrremote.net.OcrSettings
import app.advancedocrremote.net.Pairing
import app.advancedocrremote.net.PcClient
import app.advancedocrremote.net.PcItem
import app.advancedocrremote.net.PcState
import app.advancedocrremote.net.PairingOffer
import app.advancedocrremote.net.ResultFile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

enum class Link { UNPAIRED, CONNECTING, ONLINE, OFFLINE }

enum class UploadStatus { PREPARING, WAITING, SENDING, FAILED }

data class Upload(
    val id: String,
    val name: String,
    val size: Long = 0,
    val sent: Long = 0,
    val status: UploadStatus = UploadStatus.PREPARING,
    val error: Message? = null,
    val file: File? = null,
)

/** Text für die Oberfläche, unabhängig vom Context. */
data class Message(@param:StringRes val res: Int, val args: List<Any> = emptyList()) {
    constructor(res: Int, vararg a: Any) : this(res, a.toList())
    fun text(c: Context): String = c.getString(res, *args.toTypedArray())
}

/** Abschluss, der als Benachrichtigung gemeldet werden soll. */
data class Finished(val kind: String, val ok: Int, val n: Int, val message: String, val single: PcItem?)

val ACCEPTED = setOf("pdf", "png", "jpg", "jpeg", "tif", "tiff", "bmp", "gif", "webp", "jp2", "jpx", "pnm", "pbm", "pgm", "ppm")

private val HEIF = setOf("heic", "heif", "avif")

/** Herzstück der App: hält die Verbindung, die Sendewarteschlange und die Ergebnisse. */
class Repository(private val context: Context, val store: Store) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _pairing = MutableStateFlow(store.pairing)
    val pairing: StateFlow<Pairing?> = _pairing.asStateFlow()
    private val _link = MutableStateFlow(if (store.pairing == null) Link.UNPAIRED else Link.CONNECTING)
    val link: StateFlow<Link> = _link.asStateFlow()
    private val _state = MutableStateFlow<PcState?>(null)
    val state: StateFlow<PcState?> = _state.asStateFlow()
    private val _uploads = MutableStateFlow<List<Upload>>(emptyList())
    val uploads: StateFlow<List<Upload>> = _uploads.asStateFlow()
    private val _messages = MutableSharedFlow<Message>(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val messages: SharedFlow<Message> = _messages
    private val _finished = MutableSharedFlow<Finished>(extraBufferCapacity = 4, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val finished: SharedFlow<Finished> = _finished
    private val _downloading = MutableStateFlow<Map<String, Float>>(emptyMap())
    /** Laufende Downloads: Schlüssel → Anteil. */
    val downloading: StateFlow<Map<String, Float>> = _downloading.asStateFlow()

    @Volatile var client: PcClient? = null
        private set
    private val watchers = MutableStateFlow(0)
    private val kick = MutableStateFlow(0)
    private val outbox = File(context.cacheDir, "ausgang").apply { deleteRecursively(); mkdirs() }
    private val resultDir = File(context.cacheDir, "ergebnisse").apply { mkdirs() }

    /** Es gibt etwas, das auch bei geschlossener App weiterlaufen soll. */
    val busy: StateFlow<Boolean> = combine(_uploads, _state, _downloading) { u, s, d ->
        u.any { it.status != UploadStatus.FAILED } || s?.running == true || d.isNotEmpty()
    }.stateIn(scope, SharingStarted.Eagerly, false)

    init {
        scope.launch {
            combine(_pairing, watchers, kick) { p, w, k -> Triple(p, w > 0, k) }.collectLatest { (p, watched, _) ->
                if (p == null) {
                    client?.close(); client = null
                    _state.value = null
                    _link.value = Link.UNPAIRED
                    return@collectLatest
                }
                val c = client?.takeIf { it.pairing == p } ?: PcClient(p, store.address, Protocol::add) { a, port ->
                    Protocol.add("PC found (port $port)")
                    store.address = "$a:$port"
                }.also { client?.close(); client = it }
                if (watched) watch(c)
            }
        }
        val cm = context.getSystemService(ConnectivityManager::class.java)
        runCatching {
            cm?.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                private var last: Network? = null
                override fun onAvailable(network: Network) {
                    if (last != null && last != network) { Protocol.add("Network changed"); reconnect() }
                    last = network
                }
            })
        }
    }

    // ------------------------------------------------------------- Verbindung
    /** Hält die Verbindung, solange Oberfläche oder Dienst sie brauchen. */
    fun attach() = watchers.update { it + 1 }
    fun detach() = watchers.update { (it - 1).coerceAtLeast(0) }

    fun reconnect() {
        client?.reset()
        kick.update { it + 1 }
    }

    private suspend fun watch(c: PcClient) {
        var since = -1L
        var failures = 0
        if (_link.value != Link.ONLINE) _link.value = Link.CONNECTING
        while (true) {
            try {
                val s = c.state(since, if (since < 0) 0 else 25)
                failures = 0
                since = s.v
                if (_link.value != Link.ONLINE) Protocol.add("Connected, PC version ${s.version}")
                _link.value = Link.ONLINE
                if (!s.unchanged) onState(s)
                delay(150)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                if (e.status == 401) {
                    Protocol.add("The PC no longer knows this device")
                    forget(Message(R.string.msg_revoked))
                    return
                }
                Protocol.error("State", e)
                delay(3000)
            } catch (e: Exception) {
                // Ein einzelner Aussetzer (z. B. WLAN-Wechsel) soll die Anzeige nicht umwerfen.
                failures++
                since = -1
                if (failures == 1) Protocol.error("Connection", e)
                if (failures >= 2 || _link.value != Link.ONLINE) _link.value = Link.OFFLINE
                delay((failures * 1000L).coerceAtMost(8000))
            }
        }
    }

    private fun onState(s: PcState) {
        val old = _state.value
        _state.value = s
        val ev = s.event
        if (ev != null && !s.running) {
            val key = "${s.session}:${ev.seq}"
            if (key != store.lastEvent) {
                store.lastEvent = key
                // Nur melden, wenn wir den Auftrag mitbekommen haben, nicht beim ersten Blick nach dem App-Start.
                if (old != null && old.session == s.session) {
                    val single = s.items.filter { it.mine && it.done }.takeIf { ev.n == 1 }?.lastOrNull()
                    _finished.tryEmit(Finished(ev.kind, ev.ok, ev.n, ev.message, single))
                }
            }
        }
        if (store.autoSave.value) s.items.filter { it.mine && it.done && it.results["pdf"] != null }.forEach { autoSave(s, it) }
    }

    suspend fun pair(offer: PairingOffer) {
        val name = runCatching { Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME) }.getOrNull()
            ?: "${Build.MANUFACTURER} ${Build.MODEL}"
        val p = PcClient.pair(offer, name, Protocol::add)
        store.address = null
        store.pairing = p
        _pairing.value = p
        Protocol.add("Paired")
    }

    /** Trennt die Verbindung und meldet das Gerät am PC ab, wenn er erreichbar ist. */
    fun unpair() = scope.launch {
        val c = client
        forget(null)
        runCatching { c?.unpair() }
    }

    private fun forget(message: Message?) {
        store.pairing = null
        _pairing.value = null
        _uploads.value = emptyList()
        message?.let { _messages.tryEmit(it) }
    }

    // ---------------------------------------------------------------- Befehle
    /** Führt einen Befehl aus und meldet Fehler als Hinweis. */
    fun command(what: String, block: suspend (PcClient) -> Unit): Job = scope.launch {
        val c = client ?: return@launch
        try {
            block(c)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Protocol.error(what, e)
            _messages.tryEmit(describe(e))
        }
    }

    fun notice(m: Message) { _messages.tryEmit(m) }

    private var settingsJob: Job? = null

    /** Zeigt die neue Einstellung sofort und schickt sie kurz darauf gesammelt an den PC. */
    fun changeSettings(change: (OcrSettings) -> OcrSettings) {
        val s = _state.value ?: return
        val new = change(s.settings)
        _state.value = s.copy(settings = new)
        settingsJob?.cancel()
        settingsJob = command("Settings") { delay(250); it.settings(new) }
    }

    fun describe(e: Throwable): Message = when (e) {
        is ApiException -> when (e.code) {
            "unsupported" -> Message(R.string.err_unsupported)
            "unreadable" -> Message(R.string.err_unreadable)
            "password" -> Message(R.string.err_password)
            "disk_full" -> Message(R.string.err_disk_full)
            "too_large" -> Message(R.string.err_too_large)
            "no_files" -> Message(R.string.err_no_files)
            "no_langs" -> Message(R.string.err_no_langs)
            "not_running" -> Message(R.string.err_not_running)
            "no_file" -> Message(R.string.err_no_file)
            "bad_code" -> Message(R.string.err_bad_code)
            else -> Message(R.string.err_api, e.message.orEmpty())
        }
        is IOException -> Message(R.string.err_offline)
        else -> Message(R.string.err_other, e.message ?: e.javaClass.simpleName)
    }

    // ------------------------------------------------------------------ Senden
    private val sending = Mutex()
    private val sentIds = mutableListOf<String>()

    /** Nimmt Dateien an. Sie werden zuerst kopiert, denn die Leseerlaubnis aus „Teilen“ gilt nur kurz. */
    fun send(uris: List<Uri>, fixedName: String? = null) {
        val list = uris.distinct().map { Upload(UUID.randomUUID().toString(), fixedName ?: it.lastPathSegment ?: "file") to it }
        _uploads.update { it + list.map { p -> p.first } }
        scope.launch {
            list.forEach { (u, uri) -> prepare(u, uri, fixedName) }
            pump()
        }
    }

    private suspend fun prepare(u: Upload, uri: Uri, fixedName: String?) = withContext(Dispatchers.IO) {
        try {
            var name = fixedName ?: displayName(uri)
            if (Build.VERSION.SDK_INT >= 28 && name.substringAfterLast('.', "").lowercase() in HEIF) {
                // Das PC-Programm kennt HEIF nicht, deshalb als JPEG in voller Auflösung senden.
                name = name.substringBeforeLast('.') + ".jpg"
                val f = File(outbox, u.id)
                val bmp = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, _, _ ->
                    d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
                f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 95, it) }
                change(u.id) { it.copy(name = name, size = f.length(), file = f, status = UploadStatus.WAITING) }
                return@withContext
            }
            val f = File(outbox, u.id)
            (context.contentResolver.openInputStream(uri) ?: throw IOException("not readable")).use { i ->
                f.outputStream().use { i.copyTo(it) }
            }
            if (name.substringAfterLast('.', "").lowercase() !in ACCEPTED) {
                // Ohne brauchbare Endung entscheidet der Inhalt.
                val ext = sniff(f)
                if (ext == null) {
                    f.delete()
                    change(u.id) { it.copy(name = name, status = UploadStatus.FAILED, error = Message(R.string.err_unsupported)) }
                    return@withContext
                }
                name = "$name.$ext"
            }
            change(u.id) { it.copy(name = name, size = f.length(), file = f, status = UploadStatus.WAITING) }
        } catch (e: Exception) {
            Protocol.error("Read file", e)
            change(u.id) { it.copy(status = UploadStatus.FAILED, error = Message(R.string.err_read)) }
        }
    }

    private fun displayName(uri: Uri): String {
        var name = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "file"
        // Manche Apps teilen Dateien ohne Endung; dann hilft der Dateityp.
        if (name.substringAfterLast('.', "").lowercase() !in ACCEPTED + HEIF) {
            val type = context.contentResolver.getType(uri)
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(type) ?: when (type) {
                "application/pdf" -> "pdf"; "image/jpeg" -> "jpg"; "image/png" -> "png"; else -> null
            }
            if (ext != null && ext in ACCEPTED + HEIF) name = "$name.$ext"
        }
        return name
    }

    private fun change(id: String, f: (Upload) -> Upload) = _uploads.update { l -> l.map { if (it.id == id) f(it) else it } }

    fun retry(id: String) {
        val u = _uploads.value.firstOrNull { it.id == id } ?: return
        if (u.file == null) { dismiss(id); return }
        change(id) { it.copy(status = UploadStatus.WAITING, error = null, sent = 0) }
        scope.launch { pump() }
    }

    fun dismiss(id: String) {
        _uploads.value.firstOrNull { it.id == id }?.file?.delete()
        _uploads.update { l -> l.filter { it.id != id } }
    }

    private suspend fun pump() = sending.withLock {
        val lock = context.getSystemService(PowerManager::class.java)
            ?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "OcrRemote:send")
        try {
            while (true) {
                val u = _uploads.value.firstOrNull { it.status == UploadStatus.WAITING } ?: break
                runCatching { lock?.acquire(20 * 60_000L) }
                transmit(u)
            }
            // Erst wenn alles übertragen ist, damit der PC die Modelle nur einmal laden muss.
            if (sentIds.isNotEmpty() && _uploads.value.none { it.status == UploadStatus.PREPARING }) {
                val ids = sentIds.toList()
                sentIds.clear()
                if (store.autoStart.value) command("Start") { it.start(ids) }.join()
            }
        } finally {
            runCatching { if (lock?.isHeld == true) lock.release() }
        }
    }

    private suspend fun transmit(u: Upload) {
        val c = client ?: return change(u.id) { it.copy(status = UploadStatus.FAILED, error = Message(R.string.err_offline)) }
        change(u.id) { it.copy(status = UploadStatus.SENDING, sent = 0) }
        var tries = 0
        while (true) {
            try {
                var shown = 0L
                val item = c.upload(u.file!!, u.name) { sent ->
                    if (sent - shown > u.size / 100 || sent == u.size) {
                        shown = sent
                        change(u.id) { it.copy(sent = sent) }
                    }
                }
                sentIds += item.id
                dismiss(u.id)
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Protocol.error("Send", e)
                if (e is IOException && ++tries < 3) {
                    delay(1500L * tries)
                    continue
                }
                if (_uploads.value.none { it.id == u.id }) return
                change(u.id) { it.copy(status = UploadStatus.FAILED, error = describe(e)) }
                return
            }
        }
    }

    // --------------------------------------------------------------- Ergebnisse
    private fun autoSave(s: PcState, item: PcItem) {
        val key = itemKey(s, item)
        if (key in _saved.value || (attempts[key] ?: 0) >= 5 || !saving.add(key)) return
        attempts[key] = (attempts[key] ?: 0) + 1
        scope.launch {
            try {
                val f = fetch(item, "pdf")
                saveToDownloads(f)
                markSaved(key)
                Protocol.add("Result saved")
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                markSaved(key)                // gibt es am PC nicht mehr, nicht endlos versuchen
                Protocol.error("Download result", e)
            } catch (e: Exception) {
                Protocol.error("Download result", e)
            } finally {
                saving -= key
            }
        }
    }

    private val saving = mutableSetOf<String>()
    private val attempts = mutableMapOf<String, Int>()
    private val _saved = MutableStateFlow(store.fetched)
    /** Schlüssel (siehe [itemKey]) der Ergebnisse, die schon auf dem Handy liegen. */
    val saved: StateFlow<Set<String>> = _saved.asStateFlow()

    fun markSaved(key: String) {
        _saved.update { it + key }
        store.fetched = _saved.value
    }

    /** Holt eine Ergebnisdatei in den App-Speicher (oder nimmt sie von dort). kind: pdf, txt, report. */
    suspend fun fetch(item: PcItem, kind: String): File {
        val base = item.name.substringBeforeLast('.') + "_OCR"
        val name = when (kind) { "pdf" -> "$base.pdf"; "txt" -> "$base.txt"; else -> base + (if (Language.code(context) == "de") "_Bericht" else "_report") + ".txt" }
        val dir = File(resultDir, "${_state.value?.session}_${item.id}_${item.results["pdf"]}").apply { mkdirs() }
        return load(item.id, File(dir, name), item.results[kind]) { c, t, p -> c.downloadItem(item.id, kind, t, p) }
    }

    suspend fun fetch(r: ResultFile): File {
        val dir = File(resultDir, "ordner_${r.time}").apply { mkdirs() }
        return load(r.name, File(dir, r.name), r.size) { c, t, p -> c.downloadResult(r.name, t, p) }
    }

    private val loading = Mutex()

    private suspend fun load(key: String, target: File, size: Long?, get: suspend (PcClient, File, (Long, Long) -> Unit) -> Unit): File =
        loading.withLock {
            if (target.exists() && target.length() == size) return@withLock target
            val c = client ?: throw IOException("not connected")
            _downloading.update { it + (key to 0f) }
            try {
                var shown = 0f
                get(c, target) { got, total ->
                    val f = if (total > 0) got.toFloat() / total else 0f
                    if (f - shown > 0.02f) { shown = f; _downloading.update { it + (key to f) } }
                }
                target
            } finally {
                _downloading.update { it - key }
            }
        }

    /** Legt eine Kopie im Ordner „Downloads“ ab. */
    suspend fun saveToDownloads(f: File): Uri = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= 29) {
            val cr = context.contentResolver
            val v = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, f.name)
                put(MediaStore.Downloads.MIME_TYPE, mime(f.name))
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/" + BuildConfig.SAVE_FOLDER)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: throw IOException("cannot be saved")
            try {
                (cr.openOutputStream(uri) ?: throw IOException("cannot be saved")).use { o -> f.inputStream().use { it.copyTo(o) } }
                cr.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
            } catch (e: Exception) {
                cr.delete(uri, null, null)
                throw e
            }
            uri
        } else {
            // Vor Android 10 ohne Speicherberechtigung: Ordner der App auf dem gemeinsamen Speicher
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), BuildConfig.SAVE_FOLDER).apply { mkdirs() }
            val t = f.copyTo(File(dir, f.name), overwrite = true)
            shareUri(t)
        }
    }

    fun shareUri(f: File): Uri = FileProvider.getUriForFile(context, context.packageName + ".dateien", f)

    fun trimCache() = scope.launch(Dispatchers.IO) {
        val old = System.currentTimeMillis() - 14L * 24 * 3600 * 1000
        resultDir.listFiles()?.filter { it.lastModified() < old }?.forEach { it.deleteRecursively() }
    }
}

fun mime(name: String) = if (name.endsWith(".pdf", true)) "application/pdf" else "text/plain"

/** Dateityp anhand der ersten Bytes. */
internal fun sniff(f: File): String? {
    val h = f.inputStream().use { i -> ByteArray(12).also { i.read(it) } }.toString(Charsets.ISO_8859_1)
    return when {
        h.startsWith("%PDF") -> "pdf"
        h.startsWith("\u00FF\u00D8\u00FF") -> "jpg"
        h.startsWith("\u0089PNG") -> "png"
        h.startsWith("II*\u0000") || h.startsWith("MM\u0000*") -> "tif"
        h.startsWith("GIF8") -> "gif"
        h.startsWith("RIFF") && h.endsWith("WEBP") -> "webp"
        else -> null
    }
}

/** Eindeutig über Neustarts der PC-App hinweg, denn dort beginnen die Nummern wieder bei 1. */
fun itemKey(s: PcState, item: PcItem) = "${s.session}:${item.id}:${item.results["pdf"]}"
