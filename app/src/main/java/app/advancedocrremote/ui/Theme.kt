package app.advancedocrremote.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em

// Farben aus dem Programmsymbol: Marineblau, Blau und der türkise Scanstrahl
val Navy = Color(0xFF1E3A8A)
val Blue = Color(0xFF2563EB)
val Beam = Color(0xFF5EEAD4)

private val Light = lightColorScheme(
    primary = Blue, onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FF), onPrimaryContainer = Navy,
    secondary = Color(0xFF0F766E), onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5F5EF), onSecondaryContainer = Color(0xFF0B4F4A),
    background = Color(0xFFF3F6FC), onBackground = Color(0xFF131C31),
    surface = Color(0xFFF3F6FC), onSurface = Color(0xFF131C31),
    surfaceVariant = Color(0xFFE3E9F5), onSurfaceVariant = Color(0xFF4A5670),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color.White, surfaceContainer = Color(0xFFEAEFF9),
    surfaceContainerHigh = Color(0xFFE6ECF8), surfaceContainerHighest = Color(0xFFDFE6F4),
    outline = Color(0xFF7C88A3), outlineVariant = Color(0xFFCBD4E6),
    error = Color(0xFFB3261E), errorContainer = Color(0xFFFBE3E1), onErrorContainer = Color(0xFF7A1812),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF8FB2FF), onPrimary = Color(0xFF0A2160),
    primaryContainer = Color(0xFF223F85), onPrimaryContainer = Color(0xFFDCE7FF),
    secondary = Beam, onSecondary = Color(0xFF04332E),
    secondaryContainer = Color(0xFF134B46), onSecondaryContainer = Color(0xFFC9F7EF),
    background = Color(0xFF0D1424), onBackground = Color(0xFFE4EAF7),
    surface = Color(0xFF0D1424), onSurface = Color(0xFFE4EAF7),
    surfaceVariant = Color(0xFF26314A), onSurfaceVariant = Color(0xFFAAB6D0),
    surfaceContainerLowest = Color(0xFF090F1C), surfaceContainerLow = Color(0xFF151E33), surfaceContainer = Color(0xFF141D31),
    surfaceContainerHigh = Color(0xFF1D2840), surfaceContainerHighest = Color(0xFF26324D),
    outline = Color(0xFF7E8BA8), outlineVariant = Color(0xFF33405C),
    error = Color(0xFFFFB4AB), errorContainer = Color(0xFF5C1A16), onErrorContainer = Color(0xFFFFDAD6),
)

@Composable
fun AppTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val t = Typography()
    MaterialTheme(
        colorScheme = if (dark) Dark else Light,
        typography = t.copy(
            headlineMedium = t.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em),
            titleLarge = t.titleLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.01).em),
            titleMedium = t.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        ),
        content = content,
    )
}
