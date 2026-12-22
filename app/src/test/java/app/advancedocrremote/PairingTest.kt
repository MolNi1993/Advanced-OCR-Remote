package app.advancedocrremote

import app.advancedocrremote.net.BadOfferException
import app.advancedocrremote.net.parseOffer
import app.advancedocrremote.ui.formatDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PairingTest {
    private val fp = "A".repeat(43)

    @Test fun liest_link() {
        val o = parseOffer(" advancedocr-remote://pair?v=1&i=ab12&n=Mein+PC%C3%A4&p=47866&a=192.168.1.20,100.1.2.3,boese.example&f=$fp&c=xyz \n")
        assertEquals("Mein PCä", o.name)
        assertEquals(listOf("192.168.1.20", "100.1.2.3"), o.addresses)
        assertEquals(47866, o.port)
        assertEquals("ab12", parseOffer("pdfocr-remote://pair?v=1&i=ab12&p=47866&a=192.168.1.20&f=$fp&c=xyz").instance)
    }

    @Test fun lehnt_fremdes_ab() {
        listOf("https://example.com", "", "pdfocr-remote://pair", "pdfocr-remote://pair?v=1&i=a&p=1&a=1.2.3.4&f=kurz&c=x", "WIFI:S:x;;",
            "pdfocr-remote://pair?v=1&i=a&p=99999&f=$fp&c=x").forEach {
            assertEquals(it, false, assertThrows(BadOfferException::class.java) { parseOffer(it) }.tooNew)
        }
        assertEquals(true, assertThrows(BadOfferException::class.java) { parseOffer("pdfocr-remote://pair?v=2&i=a&p=1&f=$fp&c=x") }.tooNew)
    }

    @Test fun erkennt_inhalt() {
        fun f(b: ByteArray) = java.io.File.createTempFile("inhalt", null).apply { writeBytes(b); deleteOnExit() }
        assertEquals("pdf", sniff(f("%PDF-1.7 …".toByteArray())))
        assertEquals("jpg", sniff(f(byteArrayOf(-1, -40, -1, -32, 0, 16, 74, 70, 73, 70, 0, 1))))
        assertEquals("png", sniff(f(byteArrayOf(-119, 80, 78, 71, 13, 10, 26, 10, 0, 0, 0, 13))))
        assertEquals("tif", sniff(f(byteArrayOf(73, 73, 42, 0, 8, 0, 0, 0, 0, 0, 0, 0))))
        assertEquals("webp", sniff(f("RIFF1234WEBP".toByteArray())))
        assertEquals(null, sniff(f("PK\u0003\u0004".toByteArray())))
        assertEquals(null, sniff(f(ByteArray(0))))
    }

    @Test fun zeiten() {
        assertEquals("0:05", formatDuration(5))
        assertEquals("12:34", formatDuration(754))
        assertEquals("1:00:01", formatDuration(3601))
    }
}
