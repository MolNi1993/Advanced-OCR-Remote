package app.advancedocrremote.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.clearAndSetSemantics

private val LINES = floatArrayOf(0.52f, 0f, 0.86f, 0.74f, 0.82f, 0.62f, 0f, 0.86f, 0.70f, 0.80f, 0.44f)

/**
 * Das Blatt aus dem Programmsymbol als Fortschrittsanzeige: Der Scanstrahl steht auf Höhe des Fortschritts,
 * darüber ist der Text erkannt (kräftig), darunter noch blass.
 */
@Composable
fun ScanPage(fraction: Float, active: Boolean, modifier: Modifier = Modifier) {
    val dark = isSystemInDarkTheme()
    val pos by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(600), label = "Strahl")
    val glow = if (active) {
        val t = rememberInfiniteTransition(label = "Schein")
        t.animateFloat(0.35f, 0.75f, infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse), label = "Schein").value
    } else 0f
    Canvas(modifier.clearAndSetSemantics { }) {
        val w = size.width
        val h = size.height
        val fold = w * 0.24f
        val r = w * 0.07f
        val sheet = Path().apply {
            moveTo(r, 0f); lineTo(w - fold, 0f); lineTo(w, fold); lineTo(w, h - r)
            quadraticTo(w, h, w - r, h); lineTo(r, h); quadraticTo(0f, h, 0f, h - r)
            lineTo(0f, r); quadraticTo(0f, 0f, r, 0f); close()
        }
        drawPath(sheet, Brush.verticalGradient(
            if (dark) listOf(Color(0xFFEDF2FF), Color(0xFFD3DEF5)) else listOf(Color.White, Color(0xFFE8F1FF))))
        drawPath(Path().apply { moveTo(w - fold, 0f); lineTo(w - fold, fold); lineTo(w, fold); close() }, Color(0xFFBFD7FF))
        val top = h * 0.13f
        val step = (h * 0.80f) / LINES.size
        val beam = h * 0.06f + pos * h * 0.88f
        val pale = Color(0xFFB6C4D8)
        LINES.forEachIndexed { i, len ->
            if (len == 0f) return@forEachIndexed
            val y = top + i * step
            val thick = if (i == 0) step * 0.52f else step * 0.38f
            val k = ((beam - y) / (step * 0.8f)).coerceIn(0f, 1f)
            drawRoundRect(lerp(pale, if (i == 0) Navy else Color(0xFF334155), k),
                Offset(w * 0.13f, y - thick / 2), Size(w * 0.74f * len / 0.86f, thick), CornerRadius(thick / 2))
        }
        if (active) {
            val hGlow = h * 0.16f
            drawRect(Brush.verticalGradient(listOf(Beam.copy(alpha = 0f), Beam.copy(alpha = glow)), beam - hGlow, beam),
                Offset(w * 0.02f, (beam - hGlow).coerceAtLeast(0f)), Size(w * 0.96f, beam - (beam - hGlow).coerceAtLeast(0f)))
            drawRoundRect(Brush.horizontalGradient(0f to Beam.copy(alpha = 0f), 0.12f to Beam, 0.88f to Beam, 1f to Beam.copy(alpha = 0f),
                startX = -w * 0.12f, endX = w * 1.12f),
                Offset(-w * 0.12f, beam - h * 0.012f), Size(w * 1.24f, h * 0.024f), CornerRadius(h * 0.012f))
        }
    }
}
