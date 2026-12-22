package app.advancedocrremote

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/** Kleines Verbindungsprotokoll für die Fehlersuche. Enthält keine Dokumentinhalte und keine Zugangsschlüssel. */
object Protocol {
    private const val LIMIT = 200_000L
    private var file: File? = null
    private val io = Executors.newSingleThreadExecutor { Thread(it, "log").apply { isDaemon = true } }

    fun init(context: Context) {
        file = File(context.filesDir, "log.txt")
        add("App ${BuildConfig.VERSION_NAME}, Android ${android.os.Build.VERSION.RELEASE}, ${android.os.Build.MODEL}")
    }

    fun add(text: String) {
        Log.i("OcrRemote", text)
        val f = file ?: return
        val line = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT).format(Date()) + "  " + text + "\n"
        io.execute {
            runCatching {
                if (f.length() > LIMIT) f.writeText(f.readText().takeLast((LIMIT / 2).toInt()).substringAfter('\n'))
                f.appendText(line)
            }
        }
    }

    fun error(what: String, e: Throwable) = add("$what: ${e.javaClass.simpleName}: ${e.message}" +
        (e.cause?.let { " (${it.javaClass.simpleName}: ${it.message})" } ?: ""))

    fun read(): String = runCatching { file?.readText() }.getOrNull().orEmpty()
}
