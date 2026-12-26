package app.novafiles.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import app.novafiles.core.model.ThemeMode

// Original NovaFiles expressive palette (high contrast, crafted for AMOLED clarity)
private val NovaTealLight = Color(0xFF006B60)
private val NovaTealContainerLight = Color(0xFF9DF2E5)
private val NovaIndigoLight = Color(0xFF3E56B5)
private val NovaIndigoContainerLight = Color(0xFFDEE2FF)
private val NovaCoralLight = Color(0xFFB33E2C)
private val NovaCoralContainerLight = Color(0xFFFFDAD3)

private val NovaTealDark = Color(0xFF3AE6CE)
private val NovaTealOnDark = Color(0xFF003731)
private val NovaTealContainerDark = Color(0xFF074E46)
private val NovaIndigoDark = Color(0xFFA9BDFF)
private val NovaIndigoContainerDark = Color(0xFF23398C)
private val NovaCoralDark = Color(0xFFFFB4A6)
private val NovaCoralContainerDark = Color(0xFF6A2317)

private val NovaLightColors = lightColorScheme(
    primary = NovaTealLight,
    onPrimary = Color.White,
    primaryContainer = NovaTealContainerLight,
    onPrimaryContainer = Color(0xFF00201C),
    secondary = NovaIndigoLight,
    onSecondary = Color.White,
    secondaryContainer = NovaIndigoContainerLight,
    onSecondaryContainer = Color(0xFF001453),
    tertiary = NovaCoralLight,
    onTertiary = Color.White,
    tertiaryContainer = NovaCoralContainerLight,
    onTertiaryContainer = Color(0xFF3E0500),
    background = Color(0xFFF5F7FA),
    onBackground = Color(0xFF10151C),
    surface = Color(0xFFF5F7FA),
    onSurface = Color(0xFF10151C),
    surfaceVariant = Color(0xFFE4E9F0),
    onSurfaceVariant = Color(0xFF424B57),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F3F8),
    surfaceContainer = Color(0xFFE9EDF4),
    surfaceContainerHigh = Color(0xFFE1E6EE),
    surfaceContainerHighest = Color(0xFFD9E0E9),
    outline = Color(0xFF6F7A88),
    outlineVariant = Color(0xFFC5CDD8),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val NovaDarkColors = darkColorScheme(
    primary = NovaTealDark,
    onPrimary = NovaTealOnDark,
    primaryContainer = NovaTealContainerDark,
    onPrimaryContainer = Color(0xFF9DF2E5),
    secondary = NovaIndigoDark,
    onSecondary = Color(0xFF0B216E),
    secondaryContainer = NovaIndigoContainerDark,
    onSecondaryContainer = Color(0xFFDEE2FF),
    tertiary = NovaCoralDark,
    onTertiary = Color(0xFF611309),
    tertiaryContainer = NovaCoralContainerDark,
    onTertiaryContainer = Color(0xFFFFDAD3),
    background = Color(0xFF0C1016),
    onBackground = Color(0xFFE5EAF2),
    surface = Color(0xFF0C1016),
    onSurface = Color(0xFFE5EAF2),
    surfaceVariant = Color(0xFF1E2530),
    onSurfaceVariant = Color(0xFFB3BCCB),
    surfaceContainerLowest = Color(0xFF070A0E),
    surfaceContainerLow = Color(0xFF121720),
    surfaceContainer = Color(0xFF171D28),
    surfaceContainerHigh = Color(0xFF1E2633),
    surfaceContainerHighest = Color(0xFF262F3F),
    outline = Color(0xFF7B8798),
    outlineVariant = Color(0xFF2F3848),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private fun ColorScheme.toAmoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF090B0E),
    surfaceContainer = Color(0xFF111419),
    surfaceContainerHigh = Color(0xFF171C23),
    surfaceContainerHighest = Color(0xFF1F252E),
    outlineVariant = Color(0xFF262D38)
)

val NovaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

val NovaTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 23.sp,
        lineHeight = 29.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.05.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.25.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.35.sp,
        fontFeatureSettings = "tnum"
    )
)

// Expressive accent palette for categories (balanced for light/dark/AMOLED)
object CategoryPalette {
    val Images = Color(0xFF39C6B8)
    val Videos = Color(0xFF7B8CFF)
    val Audio = Color(0xFFFF7FA3)
    val Documents = Color(0xFF4CA8FF)
    val Pdfs = Color(0xFFFF735B)
    val Archives = Color(0xFFFFB547)
    val Apks = Color(0xFF56D47F)
    val Downloads = Color(0xFF47D1FF)
    val Other = Color(0xFF94A3B8)
}

private val NovaExpressiveMotion = object : MotionScheme {
    override fun <T> defaultSpatialSpec() = androidx.compose.animation.core.spring<T>(
        dampingRatio = 0.72f,
        stiffness = 380f
    )
    override fun <T> fastSpatialSpec() = androidx.compose.animation.core.spring<T>(
        dampingRatio = 0.68f,
        stiffness = 800f
    )
    override fun <T> slowSpatialSpec() = androidx.compose.animation.core.spring<T>(
        dampingRatio = 0.78f,
        stiffness = 200f
    )
    override fun <T> defaultEffectsSpec() = androidx.compose.animation.core.spring<T>(
        dampingRatio = 1.0f,
        stiffness = 1600f
    )
    override fun <T> fastEffectsSpec() = androidx.compose.animation.core.spring<T>(
        dampingRatio = 1.0f,
        stiffness = 3800f
    )
    override fun <T> slowEffectsSpec() = androidx.compose.animation.core.spring<T>(
        dampingRatio = 1.0f,
        stiffness = 800f
    )
}

@Composable
fun NovaFilesTheme(
    themeMode: ThemeMode = ThemeMode.AMOLED,
    useDynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }

    val baseScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> NovaDarkColors
        else -> NovaLightColors
    }

    val colorScheme = if (themeMode == ThemeMode.AMOLED) baseScheme.toAmoled() else baseScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = NovaExpressiveMotion,
        shapes = NovaShapes,
        typography = NovaTypography,
        content = content
    )
}
