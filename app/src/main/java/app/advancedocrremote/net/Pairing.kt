package app.advancedocrremote.net

import kotlinx.serialization.Serializable
import java.net.URI
import java.net.URLDecoder

const val API_VERSION = 1
const val DEFAULT_PORT = 47866

/** Inhalt des QR-Codes: Adressen, Zertifikat-Fingerabdruck und einmaliger Kopplungscode. */
data class PairingOffer(
    val instance: String,
    val name: String,
    val port: Int,
    val addresses: List<String>,
    val fingerprint: String,
    val code: String,
)

/** Gespeicherte Verbindung zum PC. */
@Serializable
data class Pairing(
    val instance: String,
    val name: String,
    val port: Int,
    val addresses: List<String>,
    val fingerprint: String,
    val token: String,
)

class BadOfferException(val tooNew: Boolean) : Exception()

/** Kopplungslinks der PC-App: öffentliche Ausgabe und Ausgabe mit eigenem Namen. */
val PAIR_SCHEMES = setOf("advancedocr-remote", "pdfocr-remote")

private val HOST = Regex("""\d{1,3}(\.\d{1,3}){3}""")

/** Liest den Kopplungslink. Wirft [BadOfferException], wenn es kein gültiger Code dieser App ist. */
fun parseOffer(text: String): PairingOffer {
    val uri = runCatching { URI(text.trim()) }.getOrNull() ?: throw BadOfferException(false)
    if (uri.scheme !in PAIR_SCHEMES || uri.host != "pair") throw BadOfferException(false)
    val q = uri.rawQuery.orEmpty().split("&").mapNotNull {
        val i = it.indexOf('=')
        if (i < 0) null else it.substring(0, i) to URLDecoder.decode(it.substring(i + 1), "UTF-8")
    }.toMap()
    if ((q["v"]?.toIntOrNull() ?: 0) > API_VERSION) throw BadOfferException(true)
    val offer = PairingOffer(
        instance = q["i"].orEmpty(),
        name = q["n"].orEmpty().ifBlank { "PC" }.take(60),
        port = q["p"]?.toIntOrNull() ?: 0,
        addresses = q["a"].orEmpty().split(",").filter { HOST.matches(it) },
        fingerprint = q["f"].orEmpty(),
        code = q["c"].orEmpty(),
    )
    val ok = offer.instance.isNotEmpty() && offer.port in 1..65535 && offer.fingerprint.length == 43 && offer.code.isNotEmpty()
    if (!ok) throw BadOfferException(false)
    return offer
}
