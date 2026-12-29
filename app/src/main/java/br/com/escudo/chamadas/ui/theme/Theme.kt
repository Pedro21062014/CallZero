package br.com.escudo.chamadas.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import br.com.escudo.chamadas.data.ThemeMode

val ShieldTeal = Color(0xFF0F5C6E)
val ShieldTealLight = Color(0xFF1B7E94)
val ShieldEmerald = Color(0xFF059669)
val ShieldEmeraldSoft = Color(0xFFD1FAE5)
val ShieldRed = Color(0xFFDC2626)
val ShieldRedSoft = Color(0xFFFEE2E2)
val ShieldAmber = Color(0xFFD97706)
val ShieldAmberSoft = Color(0xFFFEF3C7)

private val LightColors = lightColorScheme(
    primary = ShieldTeal,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5EFF5),
    onPrimaryContainer = Color(0xFF062C35),
    secondary = Color(0xFF1E7E6C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1F2EA),
    onSecondaryContainer = Color(0xFF06332B),
    tertiary = Color(0xFF335C81),
    background = Color(0xFFF4F7F9),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFE9EFF3),
    onSurfaceVariant = Color(0xFF4B5563),
    outline = Color(0xFFD1D9E0),
    outlineVariant = Color(0xFFE5EBEF),
    error = ShieldRed,
    onError = Color.White,
    errorContainer = ShieldRedSoft,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5FC6DA),
    onPrimary = Color(0xFF003541),
    primaryContainer = Color(0xFF134B58),
    onPrimaryContainer = Color(0xFFD5EFF5),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF00382F),
    secondaryContainer = Color(0xFF0F4C42),
    onSecondaryContainer = Color(0xFFD1F2EA),
    tertiary = Color(0xFF93C5FD),
    background = Color(0xFF0C1217),
    onBackground = Color(0xFFE8EEF2),
    surface = Color(0xFF151E26),
    onSurface = Color(0xFFE8EEF2),
    surfaceVariant = Color(0xFF212D37),
    onSurfaceVariant = Color(0xFF9FB0BD),
    outline = Color(0xFF32414E),
    outlineVariant = Color(0xFF23303B),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5C1A1A),
    onErrorContainer = Color(0xFFFECACA)
)

private val EscudoTypography = Typography(
    headlineLarge = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.Normal, lineHeight = 19.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun EscudoTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = EscudoTypography,
        content = content
    )
}
