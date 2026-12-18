package pl.kadrixter.wydatki.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import pl.kadrixter.wydatki.R
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Kolor z HSL (odcień 0..360, nasycenie i jasność 0..100), jak hsl2hex w planie lekcji. */
fun hsl(h: Float, s: Float, l: Float): Color {
    val sat = s / 100f
    val lig = l / 100f
    fun k(n: Int) = (n + h / 30f) % 12f
    val a = sat * min(lig, 1 - lig)
    fun f(n: Int): Float = lig - a * max(-1f, min(k(n) - 3f, min(9f - k(n), 1f)))
    return Color((f(0) * 255).roundToInt(), (f(8) * 255).roundToInt(), (f(4) * 255).roundToInt())
}

/** Akcenty z planu lekcji; domyślny „iris”. */
val ACCENTS = listOf(
    "iris" to Color(0xFF8F87F1), "sky" to Color(0xFF6AA9D8), "teal" to Color(0xFF4FB3A9),
    "sage" to Color(0xFF8DB580), "amber" to Color(0xFFE3A94F), "coral" to Color(0xFFE5825F),
    "rose" to Color(0xFFDE7C9B), "lilac" to Color(0xFFB48CDB), "sand" to Color(0xFFCDB894),
    "slate" to Color(0xFFA0AAB8)
)

@Immutable
data class Palette(
    val bg: Color,
    val surface: Color,
    val surface2: Color,
    val line: Color,
    val text: Color,
    val muted: Color,
    val faint: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    /** Kolor wpływów: stonowany, nie jaskrawy. */
    val income: Color,
    /** Kolor ostrzeżeń (limity, alerty). */
    val warn: Color,
)

/** Ciemny motyw „neutral” z planu lekcji (odcień 230, nasycenie 5). */
fun darkPalette(accent: Color = ACCENTS[0].second, hue: Float = 230f, sat: Float = 5f): Palette {
    val soft = min(sat, 10f)
    return Palette(
        bg = hsl(hue, sat, 7.5f),
        surface = hsl(hue, sat, 10.8f),
        surface2 = hsl(hue, sat, 14.5f),
        line = hsl(hue, sat, 18.5f),
        text = hsl(hue, soft, 91f),
        muted = hsl(hue, soft, 63f),
        faint = hsl(hue, soft, 40f),
        accent = accent,
        accentSoft = accent.copy(alpha = .15f),
        onAccent = Color(0xFF16141C),
        income = Color(0xFF8DB580),
        warn = Color(0xFFE3A94F),
    )
}

val LocalPalette = staticCompositionLocalOf { darkPalette() }

val Bricolage = FontFamily(Font(R.font.bricolage, FontWeight.Normal), Font(R.font.bricolage, FontWeight.SemiBold), Font(R.font.bricolage, FontWeight.Bold))
val JBMono = FontFamily(Font(R.font.jbmono, FontWeight.Normal), Font(R.font.jbmono, FontWeight.Medium))

private val typography = Typography(
    headlineLarge = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.Bold, fontSize = 30.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.Bold, fontSize = 24.sp),
    titleLarge = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = Bricolage, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 21.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp),
)

/** Style z cyframi o stałej szerokości (kwoty, godziny). */
val MonoStyle = TextStyle(fontFamily = JBMono, fontFeatureSettings = "tnum")

@Composable
fun WydatkiTheme(palette: Palette = darkPalette(), content: @Composable () -> Unit) {
    val scheme = darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        primaryContainer = palette.accentSoft,
        onPrimaryContainer = palette.text,
        secondary = palette.accent,
        onSecondary = palette.onAccent,
        background = palette.bg,
        onBackground = palette.text,
        surface = palette.surface,
        onSurface = palette.text,
        surfaceVariant = palette.surface2,
        onSurfaceVariant = palette.muted,
        surfaceContainer = palette.surface,
        surfaceContainerLow = palette.surface,
        surfaceContainerHigh = palette.surface2,
        surfaceContainerHighest = palette.surface2,
        outline = palette.line,
        outlineVariant = palette.line,
        error = Color(0xFFE5825F),
    )
    androidx.compose.runtime.CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
