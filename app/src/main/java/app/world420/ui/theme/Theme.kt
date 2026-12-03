package app.world420.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object W420 {
    val Background = Color(0xFF081B14)
    val Surface = Color(0xFF0E2B20)
    val SurfaceHigh = Color(0xFF143826)
    val Green = Color(0xFF39E87A)
    val Mint = Color(0xFFB7F7CC)
    val Text = Color(0xFFF5F8F6)
    val TextDim = Color(0xFF9DB5A8)
    val Outline = Color(0xFF1F4A35)
}

private val scheme = darkColorScheme(
    primary = W420.Green,
    onPrimary = Color(0xFF032313),
    primaryContainer = W420.SurfaceHigh,
    onPrimaryContainer = W420.Mint,
    secondary = W420.Mint,
    onSecondary = Color(0xFF032313),
    background = W420.Background,
    onBackground = W420.Text,
    surface = W420.Surface,
    onSurface = W420.Text,
    surfaceVariant = W420.SurfaceHigh,
    onSurfaceVariant = W420.TextDim,
    surfaceContainer = W420.Surface,
    surfaceContainerHigh = W420.SurfaceHigh,
    outline = W420.Outline,
    outlineVariant = W420.Outline,
)

/** Números tabulares para que el countdown no "baile". */
val CountdownStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Black,
    fontSize = 56.sp,
    letterSpacing = (-1).sp,
    fontFeatureSettings = "tnum",
)

private val base = Typography()
private val typography = Typography(
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
)

@Composable
fun World420Theme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
