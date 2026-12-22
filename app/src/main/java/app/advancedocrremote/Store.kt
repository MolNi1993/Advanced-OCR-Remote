package app.advancedocrremote

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import app.advancedocrremote.net.Pairing
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json

/** Dauerhafte Angaben: Kopplung und Schalter. Liegt im geschützten App-Speicher, ohne Cloud-Sicherung. */
class Store(context: Context) {
    private val p: SharedPreferences = context.getSharedPreferences("app", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    var pairing: Pairing?
        get() = p.getString("pairing", null)?.let { runCatching { json.decodeFromString(Pairing.serializer(), it) }.getOrNull() }
        set(v) = p.edit(commit = true) {
            if (v == null) { remove("pairing"); remove("address"); remove("fetched") }
            else putString("pairing", json.encodeToString(Pairing.serializer(), v))
        }

    /** Zuletzt erfolgreiche Adresse, „host:port“. */
    var address: String?
        get() = p.getString("address", null)
        set(v) = p.edit { putString("address", v) }

    private val _autoStart = MutableStateFlow(p.getBoolean("autoStart", true))
    val autoStart: StateFlow<Boolean> = _autoStart
    fun setAutoStart(on: Boolean) { p.edit { putBoolean("autoStart", on) }; _autoStart.value = on }

    private val _autoSave = MutableStateFlow(p.getBoolean("autoSave", true))
    val autoSave: StateFlow<Boolean> = _autoSave
    fun setAutoSave(on: Boolean) { p.edit { putBoolean("autoSave", on) }; _autoSave.value = on }

    /** Schon automatisch geladene Ergebnisse. */
    var fetched: Set<String>
        get() = p.getStringSet("fetched", emptySet())!!.toSet()
        set(v) = p.edit { putStringSet("fetched", v.toList().takeLast(400).toSet()) }

    /** Letztes gemeldetes Auftragsende, damit es nicht doppelt gemeldet wird. */
    var lastEvent: String
        get() = p.getString("lastEvent", "")!!
        set(v) = p.edit { putString("lastEvent", v) }
}
