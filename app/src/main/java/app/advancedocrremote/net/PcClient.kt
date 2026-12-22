package app.advancedocrremote.net

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionSpec
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.BufferedSink
import okio.source
import java.io.File
import java.io.IOException
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.NetworkInterface
import java.net.Proxy
import java.net.SocketTimeoutException
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.Base64
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Der PC hat geantwortet, aber abgelehnt. [code] ist der Fehlercode der Schnittstelle. */
class ApiException(val status: Int, val code: String, message: String) : Exception("$status $code $message")

/** Der PC ist unter keiner Adresse erreichbar. */
class NotReachableException(cause: Throwable? = null) : IOException("PC not reachable", cause)

/** Vertraut genau einem Zertifikat: dem, dessen Fingerabdruck im QR-Code stand. */
internal class PinnedTrust(private val fingerprint: String) : X509TrustManager {
    override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) = throw CertificateException()
    override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {
        val cert = chain?.firstOrNull() ?: throw CertificateException("no certificate")
        val hash = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
        if (Base64.getUrlEncoder().withoutPadding().encodeToString(hash) != fingerprint)
            throw CertificateException("unknown certificate")
    }
    override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
}

/** Nur für Tests: ersetzt die Socket-Fabrik, um Netzwerkzugriffe im Hauptthread aufzudecken. */
internal var testSocketFactory: javax.net.SocketFactory? = null

private fun pinnedClient(fingerprint: String): OkHttpClient {
    val trust = PinnedTrust(fingerprint)
    val ssl = SSLContext.getInstance("TLS").apply { init(null, arrayOf(trust), SecureRandom()) }
    return OkHttpClient.Builder()
        .sslSocketFactory(ssl.socketFactory, trust)
        // Der Name spielt keine Rolle, der PC wird am Fingerabdruck erkannt (PinnedTrust).
        .hostnameVerifier { _, _ -> true }
        .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS))
        .followRedirects(false)
        .proxy(Proxy.NO_PROXY)               // immer direkt, nie über einen im WLAN eingetragenen Proxy
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .apply { testSocketFactory?.let { socketFactory(it) } }
        .build()
}

private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }
private val JSON = "application/json; charset=utf-8".toMediaType()
private val BINARY = "application/octet-stream".toMediaType()

private suspend fun Call.await(): Response = suspendCancellableCoroutine { c ->
    c.invokeOnCancellation { runCatching { cancel() } }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) { if (c.isActive) c.resumeWithException(e) }
        override fun onResponse(call: Call, response: Response) {
            if (c.isActive) c.resume(response) else response.close()
        }
    })
}

/** Sucht im Heimnetz per Rundruf nach dem PC mit dieser Kennung. Liefert Adresse und Port. */
suspend fun discover(instance: String, port: Int = DEFAULT_PORT, extra: List<String> = emptyList()): Pair<String, Int>? =
    withContext(Dispatchers.IO) {
        runCatching {
            DatagramSocket().use { s ->
                s.broadcast = true
                s.soTimeout = 700
                val msg = "PDFOCR-REMOTE?$instance".toByteArray()
                val targets = buildSet {
                    add("255.255.255.255")
                    addAll(extra)
                    NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                        .filter { runCatching { it.isUp && !it.isLoopback }.getOrDefault(false) }
                        .flatMap { it.interfaceAddresses }.mapNotNullTo(this) { it.broadcast?.hostAddress }
                }
                repeat(2) {
                    targets.forEach { t ->
                        runCatching { s.send(DatagramPacket(msg, msg.size, InetAddress.getByName(t), port)) }
                    }
                    try {
                        val p = DatagramPacket(ByteArray(256), 256)
                        s.receive(p)
                        val a = json.decodeFromString(JsonObject.serializer(), String(p.data, 0, p.length))
                        val id = (a["id"] as? JsonPrimitive)?.content
                        val answered = (a["port"] as? JsonPrimitive)?.content?.toIntOrNull()
                        if (id == instance && answered != null) return@runCatching p.address.hostAddress!! to answered
                    } catch (_: SocketTimeoutException) {
                    }
                }
                null
            }
        }.getOrNull()
    }

/**
 * Schnittstelle zum gekoppelten PC. Findet selbst heraus, unter welcher Adresse er gerade erreichbar ist:
 * zuletzt benutzte zuerst, dann alle bekannten gleichzeitig (Heimnetz, VPN), dann Suche im Heimnetz.
 */
class PcClient(
    val pairing: Pairing,
    lastAddress: String? = null,
    private val trace: (String) -> Unit = {},
    private val onAddress: (address: String, port: Int) -> Unit = { _, _ -> },
) {
    private val http = pinnedClient(pairing.fingerprint)
    private val slow = http.newBuilder().readTimeout(3, TimeUnit.MINUTES).writeTimeout(2, TimeUnit.MINUTES).build()

    @Volatile var endpoint: Pair<String, Int>? = null
        private set
    private var preferred: Pair<String, Int>? = lastAddress?.let {
        val i = it.lastIndexOf(':')
        if (i > 0) it.substring(0, i) to (it.substring(i + 1).toIntOrNull() ?: pairing.port) else null
    }

    /** Adresse vergessen, z. B. nach einem Netzwechsel. */
    fun reset() {
        endpoint = null
        inBackground { http.connectionPool.evictAll() }
    }

    fun close() = inBackground {
        http.dispatcher.cancelAll()
        slow.dispatcher.cancelAll()
        http.connectionPool.evictAll()
    }

    /** Auch das Schließen einer TLS-Verbindung sendet Daten und ist im Hauptthread von Android verboten. */
    private fun inBackground(block: () -> Unit) {
        runCatching { http.dispatcher.executorService.execute { runCatching(block) } }
    }

    private suspend fun probe(host: String, port: Int): Boolean = withContext(Dispatchers.IO) { try {
        val url = HttpUrl.Builder().scheme("https").host(host).port(port).addPathSegments("api/v1/hello").build()
        val quick = http.newBuilder().callTimeout(8, TimeUnit.SECONDS).build()
        quick.newCall(Request.Builder().url(url).build()).await().use { r ->
            r.isSuccessful && json.decodeFromString(Hello.serializer(), r.body!!.string()).id == pairing.instance
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val reason = generateSequence<Throwable>(e) { it.cause }.last()
        trace("$host:$port not reachable: ${reason.message ?: e.javaClass.simpleName}")
        false
    } }

    private suspend fun resolve(): Pair<String, Int> {
        endpoint?.let { return it }
        val known = buildList {
            preferred?.let { add(it) }
            pairing.addresses.forEach { add(it to pairing.port) }
        }.distinct()
        val hit = firstReachable(known) ?: discover(pairing.instance)?.takeIf { probe(it.first, it.second) }
            ?: throw NotReachableException()
        endpoint = hit
        preferred = hit
        onAddress(hit.first, hit.second)
        return hit
    }

    private suspend fun firstReachable(list: List<Pair<String, Int>>): Pair<String, Int>? = coroutineScope {
        val answers = Channel<Pair<String, Int>?>(list.size.coerceAtLeast(1))
        list.forEachIndexed { i, a ->
            launch {
                if (i > 0) delay(400)           // die bewährte Adresse bekommt einen kleinen Vorsprung
                answers.send(a.takeIf { probe(it.first, it.second) })
            }
        }
        var found: Pair<String, Int>? = null
        for (n in list.indices) {
            found = answers.receive()
            if (found != null) break
        }
        coroutineContext.cancelChildren()
        found
    }

    /** Läuft vollständig im Hintergrund: Android verbietet Netzwerkzugriffe im Hauptthread. */
    private suspend fun call(client: OkHttpClient, build: (HttpUrl.Builder) -> Request.Builder): Response = withContext(Dispatchers.IO) {
        val (host, port) = resolve()
        val base = HttpUrl.Builder().scheme("https").host(host).port(port).addPathSegments("api/v1")
        val req = build(base).header("Authorization", "Bearer ${pairing.token}").build()
        val r = try {
            client.newCall(req).await()
        } catch (e: IOException) {
            endpoint = null
            throw e
        }
        if (!r.isSuccessful) r.use { throw apiError(it) }
        r
    }

    private suspend fun <T> get(s: KSerializer<T>, path: String, vararg query: Pair<String, String>): T {
        val r = call(http) { u ->
            u.addPathSegments(path)
            query.forEach { (k, v) -> u.addQueryParameter(k, v) }
            Request.Builder().url(u.build())
        }
        return withContext(Dispatchers.IO) { r.use { json.decodeFromString(s, it.body!!.string()) } }
    }

    private suspend fun post(path: String, body: JsonObject = JsonObject(emptyMap())) = withContext(Dispatchers.IO) {
        call(http) { u ->
            Request.Builder().url(u.addPathSegments(path).build()).post(body.toString().toRequestBody(JSON))
        }.close()
    }

    /** Wartet bis zu [wait] Sekunden auf eine Änderung gegenüber Stand [since]. */
    suspend fun state(since: Long, wait: Int): PcState =
        get(PcState.serializer(), "state", "since" to "$since", "wait" to "$wait")

    suspend fun results(): List<ResultFile> = get(ResultList.serializer(), "results").results

    suspend fun start(items: List<String>? = null) =
        post("start", buildJsonObject { if (items != null) put("items", strings(items)) })

    suspend fun pause(on: Boolean) = post("pause", buildJsonObject { put("on", JsonPrimitive(on)) })
    suspend fun cancel() = post("cancel")
    suspend fun unpair() = post("unpair")

    /** Ohne Angabe: alle fertigen Einträge aus der Liste am PC nehmen. */
    suspend fun remove(items: List<String>? = null) =
        post("remove", buildJsonObject { if (items != null) put("items", strings(items)) })

    suspend fun settings(s: OcrSettings) = post("settings", buildJsonObject {
        put("mode", JsonPrimitive(s.mode))
        put("languages", strings(s.languages))
        put("existing_text", JsonPrimitive(s.existing_text))
        put("save_txt", JsonPrimitive(s.save_txt))
        put("save_report", JsonPrimitive(s.save_report))
    })

    suspend fun upload(file: File, name: String, progress: (Long) -> Unit): UploadedItem {
        val body = object : RequestBody() {
            override fun contentType() = BINARY
            override fun contentLength() = file.length()
            override fun writeTo(sink: BufferedSink) {
                var sent = 0L
                file.source().use { src ->
                    while (true) {
                        val n = src.read(sink.buffer, 128 * 1024L)
                        if (n < 0) break
                        sink.emitCompleteSegments()
                        sent += n
                        progress(sent)
                    }
                }
            }
        }
        val r = call(slow) { u ->
            Request.Builder().url(u.addPathSegment("upload").addQueryParameter("name", name).build()).post(body)
        }
        return withContext(Dispatchers.IO) { r.use { json.decodeFromString(UploadedItem.serializer(), it.body!!.string()) } }
    }

    suspend fun downloadItem(id: String, kind: String, target: File, progress: (Long, Long) -> Unit = { _, _ -> }) =
        download(listOf("items", id, "result", kind), target, progress)

    suspend fun downloadResult(name: String, target: File, progress: (Long, Long) -> Unit = { _, _ -> }) =
        download(listOf("results", name), target, progress)

    private suspend fun download(path: List<String>, target: File, progress: (Long, Long) -> Unit) {
        val part = File(target.parentFile, target.name + ".teil")
        val r = call(slow) { u ->
            path.forEach { u.addPathSegment(it) }
            Request.Builder().url(u.build())
        }
        withContext(Dispatchers.IO) {
            try {
                r.use { resp ->
                    val total = resp.body!!.contentLength()
                    var got = 0L
                    resp.body!!.byteStream().use { input ->
                        part.outputStream().use { out ->
                            val buf = ByteArray(128 * 1024)
                            while (true) {
                                val n = input.read(buf)
                                if (n < 0) break
                                out.write(buf, 0, n)
                                got += n
                                progress(got, total)
                            }
                        }
                    }
                    if (total >= 0 && got != total) throw IOException("incomplete")
                }
                target.delete()
                if (!part.renameTo(target)) throw IOException("file cannot be saved")
            } finally {
                part.delete()
            }
        }
    }

    companion object {
        /** Löst den Kopplungscode ein. Der Code wird nur an den PC mit dem passenden Zertifikat gesendet. */
        suspend fun pair(offer: PairingOffer, deviceName: String, trace: (String) -> Unit = {}): Pairing = withContext(Dispatchers.IO) {
            val draft = Pairing(offer.instance, offer.name, offer.port, offer.addresses, offer.fingerprint, "")
            val finder = PcClient(draft, trace = trace)
            try {
                val (host, port) = finder.resolve()
                val url = HttpUrl.Builder().scheme("https").host(host).port(port).addPathSegments("api/v1/pair").build()
                val body = buildJsonObject {
                    put("code", JsonPrimitive(offer.code))
                    put("device", JsonPrimitive(deviceName))
                }.toString().toRequestBody(JSON)
                val a = finder.http.newCall(Request.Builder().url(url).post(body).build()).await().use { r ->
                    val text = r.body!!.string()
                    if (!r.isSuccessful) throw apiError(r.code, text)
                    json.decodeFromString(PairAnswer.serializer(), text)
                }
                draft.copy(token = a.token, name = a.name.ifBlank { offer.name }, port = port)
            } finally {
                finder.close()
            }
        }

        private fun strings(l: List<String>) = JsonArray(l.map { JsonPrimitive(it) })
        private fun apiError(r: Response) = apiError(r.code, runCatching { r.body?.string() }.getOrNull().orEmpty())
        private fun apiError(status: Int, text: String): ApiException {
            val e = runCatching { json.decodeFromString(ErrorAnswer.serializer(), text) }.getOrDefault(ErrorAnswer())
            return ApiException(status, e.error, e.message)
        }
    }
}
