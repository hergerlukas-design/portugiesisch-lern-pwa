package de.palavras.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Azulejo: Kobaltblau trägt, Kachelweiß stützt, Dachziegelrot setzt Akzente. */
@Immutable
data class Palette(
    val ground: Color, val well: Color, val on: Color, val tile: Color, val ink: Color, val soft: Color,
    val line: Color, val cobalt: Color, val roof: Color, val good: Color, val wash: Color,
)

private val Light = Palette(
    ground = Color(0xFF1D3FAE), well = Color(0xFF17338B), on = Color.White, tile = Color.White, ink = Color(0xFF101C47),
    soft = Color(0xFF4C5884), line = Color(0xFFCFD8F3), cobalt = Color(0xFF1D3FAE), roof = Color(0xFFC93D1C),
    good = Color(0xFF0B7355), wash = Color(0xFFE9EEFC),
)
private val Dark = Palette(
    ground = Color(0xFF0C1A4C), well = Color(0xFF0A153D), on = Color(0xFFF2F5FF), tile = Color(0xFF14245F), ink = Color(0xFFF2F5FF),
    soft = Color(0xFFB4C1EE), line = Color(0xFF34488F), cobalt = Color(0xFFA9BCFF), roof = Color(0xFFFF8A69),
    good = Color(0xFF67D8B2), wash = Color(0xFF1D3075),
)

val LocalPalette = staticCompositionLocalOf { Light }
val WordFont = FontFamily(Font(R.font.young_serif))
val TextFont = FontFamily(
    Font(R.font.figtree_regular, FontWeight.Normal),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
    Font(R.font.figtree_bold, FontWeight.Bold),
)

@Composable
fun PalavrasTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val p = if (dark) Dark else Light
    val base = if (dark) darkColorScheme() else lightColorScheme()
    MaterialTheme(
        colorScheme = base.copy(
            primary = p.cobalt, onPrimary = p.tile, surface = p.tile, onSurface = p.ink,
            surfaceContainer = p.tile, surfaceContainerHigh = p.tile, onSurfaceVariant = p.soft, outline = p.line,
        ),
    ) {
        CompositionLocalProvider(
            LocalPalette provides p,
            LocalContentColor provides p.on,
            LocalTextStyle provides TextStyle(fontFamily = TextFont, fontSize = 16.sp, lineHeight = 23.sp),
            content = content,
        )
    }
}
