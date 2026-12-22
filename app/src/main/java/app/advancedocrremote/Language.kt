package app.advancedocrremote

import android.content.Context
import android.content.res.Configuration
import androidx.core.content.edit
import java.util.Locale

/** Sprache der App, unabhängig von der Systemsprache. */
object Language {
    val ALL = listOf(
        "en" to "English", "de" to "Deutsch", "zh" to "中文（普通话）", "hi" to "हिन्दी", "es" to "Español", "fr" to "Français",
        "ar" to "العربية", "bn" to "বাংলা", "pt" to "Português", "ru" to "Русский", "ur" to "اردو",
    )

    private fun prefs(c: Context) = c.getSharedPreferences("language", Context.MODE_PRIVATE)

    fun code(c: Context): String = prefs(c).getString("code", null) ?: BuildConfig.DEFAULT_LANGUAGE

    /** Falsch nur beim allerersten Start, dann erscheint die Sprachauswahl. */
    fun chosen(c: Context): Boolean = !BuildConfig.ASK_LANGUAGE || prefs(c).contains("code")

    fun choose(c: Context, code: String) {
        prefs(c).edit(commit = true) { putString("code", code) }
        Notifications.createChannels(c.applicationContext)
    }

    /** Kontext, dessen Texte und Schreibrichtung der gewählten Sprache folgen (Ziffern immer 0–9). */
    fun wrap(base: Context, code: String = code(base)): Context {
        val locale = Locale.forLanguageTag("$code-u-nu-latn")
        Locale.setDefault(locale)
        return base.createConfigurationContext(Configuration(base.resources.configuration).apply { setLocale(locale); setLayoutDirection(locale) })
    }
}
