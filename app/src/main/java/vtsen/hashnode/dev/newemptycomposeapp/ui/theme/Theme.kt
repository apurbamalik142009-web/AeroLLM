package vtsen.hashnode.dev.newemptycomposeapp.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF3B6EA5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4F5),
    onPrimaryContainer = Color(0xFF1E3A5F),
    secondary = Color(0xFF6B6259),
    onSecondary = Color.White,
    background = Color(0xFFF8F5EE),
    onBackground = Color(0xFF2C2C2C),
    surface = Color(0xFFFDFBF6),
    onSurface = Color(0xFF2C2C2C),
    surfaceVariant = Color(0xFFEFE8D8),
    onSurfaceVariant = Color(0xFF6B6259),
    outline = Color(0xFFD9CFBA),
    error = Color(0xFFB91C1C),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC9A87C),
    onPrimary = Color(0xFF1A1612),
    primaryContainer = Color(0xFF3A3228),
    onPrimaryContainer = Color(0xFFE8DFCF),
    secondary = Color(0xFFA89B87),
    onSecondary = Color(0xFF1A1612),
    background = Color(0xFF1A1612),
    onBackground = Color(0xFFE8DFCF),
    surface = Color(0xFF24201B),
    onSurface = Color(0xFFE8DFCF),
    surfaceVariant = Color(0xFF332D26),
    onSurfaceVariant = Color(0xFFA89B87),
    outline = Color(0xFF4A4034),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF450A0A),
    onErrorContainer = Color(0xFFFCA5A5),
)

private val AyqorynTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 50.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.2.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp,
    ),
)

@Composable
fun AyqorynTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AyqorynTypography,
        content = content,
    )
}

@Composable
fun AeroLLMTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    AyqorynTheme(darkTheme = darkTheme, content = content)
}
