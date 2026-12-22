package app.advancedocrremote.net

import kotlinx.serialization.Serializable

/** Zustand des PCs, wie ihn die Schnittstelle /api/v1/state liefert. */
@Serializable
data class PcState(
    val v: Long = -1,
    val unchanged: Boolean = false,
    val session: String = "",
    val pc: String = "",
    val version: String = "",
    val engine: String = "",
    val running: Boolean = false,
    val paused: Boolean = false,
    val cancelling: Boolean = false,
    val progress: Progress = Progress(),
    val settings: OcrSettings = OcrSettings(),
    val languages: List<List<String>> = emptyList(),
    val items: List<PcItem> = emptyList(),
    val event: PcEvent? = null,
) {
    fun languageName(code: String) = languages.firstOrNull { it.firstOrNull() == code }?.getOrNull(1) ?: code
}

@Serializable
data class Progress(
    val fraction: Double = 0.0,
    val elapsed: Int = 0,
    val remaining: Int? = null,
    val file: Int = 0,
    val files: Int = 0,
    val page: Int = 0,
    val pages: Int = 0,
    val stage: String = "",
)

@Serializable
data class OcrSettings(
    val mode: String = "maximum",
    val languages: List<String> = emptyList(),
    val existing_text: String = "skip",
    val save_txt: Boolean = false,
    val save_report: Boolean = true,
)

@Serializable
data class PcItem(
    val id: String,
    val name: String,
    val pages: Int = 0,
    val status: String = "waiting",
    val queued: Boolean = false,
    val error: String = "",
    val mine: Boolean = false,
    val results: Map<String, Long> = emptyMap(),
) {
    val done get() = status == "done"
}

/** Abschluss eines Auftrags: finished, cancelled oder failed. */
@Serializable
data class PcEvent(
    val seq: Int = 0,
    val kind: String = "",
    val ok: Int = 0,
    val n: Int = 0,
    val message: String = "",
    val time: Long = 0,
)

@Serializable
data class ResultFile(val name: String, val size: Long = 0, val time: Long = 0)

@Serializable
data class ResultList(val results: List<ResultFile> = emptyList())

@Serializable
data class UploadedItem(val id: String, val name: String, val pages: Int = 0)

@Serializable
data class Hello(val app: String = "", val api: Int = 0, val id: String = "")

@Serializable
data class PairAnswer(
    val device_id: String,
    val token: String,
    val id: String,
    val name: String = "PC",
    val version: String = "",
    val api: Int = 1,
)

@Serializable
data class ErrorAnswer(val error: String = "", val message: String = "")
