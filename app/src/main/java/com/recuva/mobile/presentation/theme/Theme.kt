package com.recuva.mobile.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.recuva.mobile.domain.model.ThemeMode

object Brand {
    val blue = Color(0xFF5B8CFF)
    val purple = Color(0xFF9B6BFF)
    val gradient = Brush.linearGradient(listOf(blue, purple))
    val good = Color(0xFF3DDC97)
    val warn = Color(0xFFFFC857)
    val orange = Color(0xFFFF9F5A)
    val bad = Color(0xFFFF6B7A)
}

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6C9BFF), onPrimary = Color(0xFF06122B),
    primaryContainer = Color(0xFF1D2D5C), onPrimaryContainer = Color(0xFFDCE6FF),
    secondary = Color(0xFFA78BFA), onSecondary = Color(0xFF1A0B3D),
    background = Color(0xFF0A0F1F), onBackground = Color(0xFFE8ECF8),
    surface = Color(0xFF121A30), onSurface = Color(0xFFE8ECF8),
    surfaceVariant = Color(0xFF1B2540), onSurfaceVariant = Color(0xFFA3ADC9),
    outline = Color(0xFF2C3858), error = Color(0xFFFF6B7A)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF3F6DE8), onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE6FF), onPrimaryContainer = Color(0xFF0B1F57),
    secondary = Color(0xFF7B52E0), onSecondary = Color.White,
    background = Color(0xFFF5F7FD), onBackground = Color(0xFF0F1630),
    surface = Color.White, onSurface = Color(0xFF0F1630),
    surfaceVariant = Color(0xFFE8ECF8), onSurfaceVariant = Color(0xFF515B7A),
    outline = Color(0xFFD0D6EA), error = Color(0xFFD64557)
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp)
)

@Composable
fun isDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun RecuvaTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isDarkTheme(mode)) DarkColors else LightColors,
        typography = AppTypography,
        shapes = Shapes(
            small = RoundedCornerShape(10.dp), medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp), extraLarge = RoundedCornerShape(32.dp)
        ),
        content = content
    )
}
