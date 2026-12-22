package app.advancedocrremote

import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import app.advancedocrremote.net.ApiException
import app.advancedocrremote.net.PcClient
import app.advancedocrremote.net.discover
import app.advancedocrremote.net.parseOffer
import app.advancedocrremote.net.testSocketFactory
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

/**
 * Läuft gegen eine echte, laufende PC-App (Kopplungslink in PAIR_LINK_FILE, Testdateien in TEST_PDFS).
 * Ohne diese Umgebung werden die Tests übersprungen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = App::class)
class LiveTest {
    private val linkFile = System.getenv("PAIR_LINK_FILE")?.let(::File)
    private val app get() = ApplicationProvider.getApplicationContext<App>()

    @Before fun need() {
        assumeTrue(linkFile?.exists() == true)
        testSocketFactory = StrictSockets
    }

    /** Wirft wie Android, wenn im Hauptthread gelesen oder geschrieben wird. Robolectric prüft das nicht von selbst. */
    private object StrictSockets : javax.net.SocketFactory() {
        private fun check() { if (Looper.myLooper() == Looper.getMainLooper()) throw android.os.NetworkOnMainThreadException() }
        private class S : java.net.Socket() {
            override fun getInputStream(): java.io.InputStream = object : java.io.FilterInputStream(super.getInputStream()) {
                override fun read(): Int { check(); return super.read() }
                override fun read(b: ByteArray, o: Int, l: Int): Int { check(); return super.read(b, o, l) }
            }
            override fun getOutputStream(): java.io.OutputStream = object : java.io.FilterOutputStream(super.getOutputStream()) {
                override fun write(b: Int) { check(); super.write(b) }
                override fun write(b: ByteArray, o: Int, l: Int) { check(); out.write(b, o, l) }
            }
            override fun connect(a: java.net.SocketAddress?, t: Int) { check(); super.connect(a, t) }
        }
        override fun createSocket(): java.net.Socket = S()
        override fun createSocket(h: String?, p: Int) = throw UnsupportedOperationException()
        override fun createSocket(h: String?, p: Int, l: java.net.InetAddress?, lp: Int) = throw UnsupportedOperationException()
        override fun createSocket(h: java.net.InetAddress?, p: Int) = throw UnsupportedOperationException()
        override fun createSocket(h: java.net.InetAddress?, p: Int, l: java.net.InetAddress?, lp: Int) = throw UnsupportedOperationException()
    }

    private fun link(): String {
        File("/tmp/newcode").writeText("")            // Testhilfe: neuen Code anfordern
        val old = linkFile!!.readText()
        repeat(100) { if (linkFile.readText().let { t -> t != old && t.contains("&c=") }) return linkFile.readText().local(); Thread.sleep(100) }
        error("kein neuer Code")
    }
    private fun String.local() = replace(Regex("a=[^&]*"), "a=10.255.255.1,127.0.0.1")   // erste Adresse absichtlich tot

    private fun until(what: String, seconds: Int = 240, ok: () -> Boolean) {
        val end = System.currentTimeMillis() + seconds * 1000
        while (!ok()) {
            if (System.currentTimeMillis() > end) error("Zeit abgelaufen: $what · ${app.repo.link.value} ${app.repo.uploads.value}\n${Protocol.read()}")
            shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(30))
            Thread.sleep(30)
        }
    }

    private fun <T> run(block: suspend () -> T): T {
        val d = CoroutineScope(Dispatchers.IO).async { runCatching { block() } }
        until("Aufruf") { d.isCompleted }
        return d.getCompleted().getOrThrow()
    }

    private fun share(f: File, name: String): Uri {
        val uri = Uri.parse("content://dateien.test/$name")
        shadowOf(app.contentResolver).registerInputStreamSupplier(uri) { f.inputStream() }
        return uri
    }

    @Test fun ganzer_ablauf() {
        val repo = app.repo
        assertEquals(Link.UNPAIRED, repo.link.value)
        repo.attach()
        val offer = parseOffer(link())
        run { repo.pair(offer) }
        until("verbunden") { repo.link.value == Link.ONLINE && repo.state.value != null }
        assertEquals("127.0.0.1", repo.client!!.endpoint!!.first)
        println("Verbunden mit ${repo.state.value!!.pc}, ${repo.state.value!!.version}")

        // Code ist verbraucht
        val again = runCatching { run { PcClient.pair(offer, "x") } }.exceptionOrNull()
        assertEquals("bad_code", (again as ApiException).code)

        // Einstellungen
        repo.changeSettings { it.copy(mode = "standard", languages = listOf("deu", "fra"), save_txt = true) }
        until("Einstellungen") { repo.state.value!!.settings.let { it.mode == "standard" && it.languages == listOf("deu", "fra") && it.save_txt } }

        // Zwei PDFs und eine unbrauchbare Datei senden, Start folgt von selbst
        val pdfs = System.getenv("TEST_PDFS")!!.split(":").map(::File)
        val bad = File.createTempFile("defekt", ".pdf").apply { writeText("kein pdf") }
        val finished = mutableListOf<Finished>()
        val job = CoroutineScope(Dispatchers.Unconfined).async { repo.finished.collect { finished += it } }
        repo.send(listOf(share(pdfs[0], "Brief äöü.pdf"), share(pdfs[1], "Zweite.pdf"), share(bad, "kaputt.pdf"), share(bad, "notiz.docx")))
        until("läuft") { repo.state.value!!.running }
        assertTrue(repo.busy.value)
        until("fertig", 400) { repo.state.value!!.let { !it.running && it.items.count { i -> i.done } == 2 } }
        val s = repo.state.value!!
        assertEquals(setOf("Brief äöü.pdf", "Zweite.pdf"), s.items.map { it.name }.toSet())
        assertEquals("finished 2/2", s.event!!.let { "${it.kind} ${it.ok}/${it.n}" })
        assertEquals(1, finished.size)
        val failed = repo.uploads.value
        assertEquals(mapOf("kaputt.pdf" to R.string.err_unreadable, "notiz.docx" to R.string.err_unsupported), failed.associate { it.name to it.error!!.res })
        failed.forEach { repo.dismiss(it.id) }

        // Ergebnisse holen
        val item = s.items.first { it.name.startsWith("Brief") }
        val f = run { repo.fetch(item, "pdf") }
        assertEquals(item.results["pdf"], f.length())
        assertTrue(f.readBytes().copyOf(5).decodeToString() == "%PDF-")
        assertTrue(run { repo.fetch(item, "txt") }.readText().length > 200)
        assertTrue(run { repo.fetch(item, "report") }.length() > 0)
        val list = run { repo.client!!.results() }
        assertTrue(list.any { it.name == "Brief äöü_OCR.pdf" })
        val byName = run { repo.fetch(list.first { it.name == "Brief äöü_OCR.pdf" }) }
        assertEquals(f.length(), byName.length())
        until("automatisch gespeichert", 20) { s.items.all { itemKey(s, it) in repo.saved.value } }

        // Anhalten, fortsetzen, abbrechen
        repo.command("Start") { it.start(listOf(item.id)) }
        until("läuft wieder") { repo.state.value!!.running }
        repo.command("Pause") { it.pause(true) }
        until("angehalten") { repo.state.value!!.paused }
        repo.command("Weiter") { it.pause(false) }
        until("weiter") { !repo.state.value!!.paused }
        repo.command("Abbruch") { it.cancel() }
        until("abgebrochen") { repo.state.value!!.let { !it.running && it.event?.kind == "cancelled" } }

        repo.command("Liste") { it.remove(repo.state.value!!.items.map { i -> i.id }) }
        until("Liste leer") { repo.state.value!!.items.isEmpty() }

        // Suche im Heimnetz
        val found = run { discover(offer.instance, extra = listOf("127.0.0.1")) }
        assertNotNull(found)
        assertNull(run { discover("falsch", extra = listOf("127.0.0.1")) })

        // Falsches Zertifikat: keine Verbindung, kein Token auf der Leitung
        val wrong = PcClient(repo.pairing.value!!.copy(fingerprint = "B".repeat(43)))
        assertTrue(runCatching { run { wrong.state(-1, 0) } }.isFailure)

        repo.unpair()
        until("getrennt") { repo.link.value == Link.UNPAIRED }
        assertNull(repo.store.pairing)
        job.cancel()
        println("Protokoll:\n" + Protocol.read())
    }
}
