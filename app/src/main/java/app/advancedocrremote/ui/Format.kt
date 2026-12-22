package app.advancedocrremote.ui

import android.content.Context
import app.advancedocrremote.R
import java.text.DateFormat
import java.util.Date
import java.util.Locale

fun formatDuration(sec: Int): String {
    val s = sec.coerceAtLeast(0)
    return if (s >= 3600) String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
    else String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60)
}

fun formatSize(bytes: Long): String {
    val l = Locale.getDefault()
    return when {
        bytes >= 1_000_000_000 -> String.format(l, "%.1f GB", bytes / 1e9)
        bytes >= 1_000_000 -> String.format(l, "%.1f MB", bytes / 1e6)
        bytes >= 1000 -> String.format(l, "%.0f KB", bytes / 1e3)
        else -> "$bytes B"
    }
}

fun formatTime(epochSeconds: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(epochSeconds * 1000))

/** Arbeitsschritt des PCs in Worten. Unbekannte Schritte neuerer Versionen erscheinen allgemein. */
fun stageText(c: Context, stage: String): String = c.getString(
    when (stage) {
        "init" -> R.string.stage_init
        "render" -> R.string.stage_render
        "orientierung" -> R.string.stage_orientation
        "vorverarbeitung" -> R.string.stage_preprocess
        "layout" -> R.string.stage_layout
        "detektion" -> R.string.stage_detect
        "erkennung" -> R.string.stage_paddle
        "tesseract" -> R.string.stage_tesseract
        "abgleich" -> R.string.stage_compare
        "struktur" -> R.string.stage_structure
        "fertig" -> R.string.stage_page_done
        "uebersprungen" -> R.string.stage_skipped
        else -> R.string.stage_other
    }
)
