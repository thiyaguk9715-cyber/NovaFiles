package app.novafiles.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import app.novafiles.core.model.FileCategory
import app.novafiles.core.model.ThemeMode

// Fylo-inspired Light palette: cool off-white canvas + royal cobalt blue + soft periwinkle containers
private val CobaltLight = Color(0xFF2F5BE3)
private val PeriwinkleContainerLight = Color(0xFFDCE4FF)
private val PeriwinkleOnContainerLight = Color(0xFF0A2066)

// Fylo-inspired Dark/AMOLED warm palette: true black / warm espresso + peach-tan accents
private val PeachDark = Color(0xFFE8B98D)
private val PeachOnDark = Color(0xFF3E240E)
private val EspressoContainerDark = Color(0xFF38281B)
private val EspressoOnContainerDark = Color(0xFFFFDCC2)

private val NovaLightColors = lightColorScheme(
    primary = CobaltLight,
    onPrimary = Color.White,
    primaryContainer = PeriwinkleContainerLight,
    onPrimaryContainer = PeriwinkleOnContainerLight,
    secondary = Color(0xFF4F5D8C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3E8FC),
    onSecondaryContainer = Color(0xFF141E40),
    tertiary = Color(0xFFB33E2C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDAD4),
    onTertiaryContainer = Color(0xFF3E0500),
    background = Color(0xFFF9F9FC),
    onBackground = Color(0xFF131620),
    surface = Color(0xFFF9F9FC),
    onSurface = Color(0xFF131620),
    surfaceVariant = Color(0xFFE8ECF5),
    onSurfaceVariant = Color(0xFF4C5366),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF2F4F9),
    surfaceContainer = Color(0xFFECEFF6),
    surfaceContainerHigh = Color(0xFFE5E9F2),
    surfaceContainerHighest = Color(0xFFDCE2EE),
    outline = Color(0xFF72798C),
    outlineVariant = Color(0xFFD6DCE9),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val NovaDarkColors = darkColorScheme(
    primary = PeachDark,
    onPrimary = PeachOnDark,
    primaryContainer = EspressoContainerDark,
    onPrimaryContainer = EspressoOnContainerDark,
    secondary = Color(0xFFD4C3B4),
    onSecondary = Color(0xFF34271B),
    secondaryContainer = Color(0xFF2B231D),
    onSecondaryContainer = Color(0xFFF2DFCF),
    tertiary = Color(0xFFB5CCA8),
    onTertiary = Color(0xFF22351A),
    tertiaryContainer = Color(0xFF2A3623),
    onTertiaryContainer = Color(0xFFD8ECCC),
    background = Color(0xFF0E0C0A),
    onBackground = Color(0xFFF2EBE4),
    surface = Color(0xFF0E0C0A),
    onSurface = Color(0xFFF2EBE4),
    surfaceVariant = Color(0xFF25201B),
    onSurfaceVariant = Color(0xFFC4B8AC),
    surfaceContainerLowest = Color(0xFF080706),
    surfaceContainerLow = Color(0xFF1A1612),
    surfaceContainer = Color(0xFF211B16),
    surfaceContainerHigh = Color(0xFF2A221C),
    surfaceContainerHighest = Color(0xFF352C25),
    outline = Color(0xFF8C7F73),
    outlineVariant = Color(0xFF342C24),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private fun ColorScheme.toAmoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF15120F),
    surfaceContainer = Color(0xFF1B1510),
    surfaceContainerHigh = Color(0xFF241D17),
    surfaceContainerHighest = Color(0xFF2E251E),
    outlineVariant = Color(0xFF2D251E)
)

val NovaShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

val NovaTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 29.sp,
        lineHeight = 35.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.15).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp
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
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum"
    )
)

val LocalNovaIsDark = staticCompositionLocalOf { true }

data class CategoryTileColors(
    val container: Color,
    val badge: Color,
    val content: Color
)

fun categoryTileColors(category: FileCategory, isDark: Boolean): CategoryTileColors {
    return if (isDark) {
        when (category) {
            FileCategory.IMAGES -> CategoryTileColors(Color(0xFF102A22), Color(0xFF1A4638), Color(0xFF7BE8BE))
            FileCategory.VIDEOS -> CategoryTileColors(Color(0xFF33181E), Color(0xFF52252F), Color(0xFFFF9AA9))
            FileCategory.AUDIO -> CategoryTileColors(Color(0xFF302213), Color(0xFF4F3820), Color(0xFFFFC580))
            FileCategory.DOCUMENTS -> CategoryTileColors(Color(0xFF142138), Color(0xFF21365C), Color(0xFF9AC2FF))
            FileCategory.PDFS -> CategoryTileColors(Color(0xFF35171A), Color(0xFF572429), Color(0xFFFF9A9A))
            FileCategory.ARCHIVES -> CategoryTileColors(Color(0xFF262A13), Color(0xFF3E451F), Color(0xFFD6E07B))
            FileCategory.APKS -> CategoryTileColors(Color(0xFF162C1B), Color(0xFF22472B), Color(0xFF8BE8A2))
            FileCategory.OTHER, FileCategory.ALL -> CategoryTileColors(Color(0xFF221F1D), Color(0xFF36312D), Color(0xFFD6CCC4))
        }
    } else {
        when (category) {
            FileCategory.IMAGES -> CategoryTileColors(Color(0xFFE3F7EE), Color(0xFFC2EED9), Color(0xFF0E6B47))
            FileCategory.VIDEOS -> CategoryTileColors(Color(0xFFFFE8EC), Color(0xFFFFCDD6), Color(0xFFB52B49))
            FileCategory.AUDIO -> CategoryTileColors(Color(0xFFFFF1E0), Color(0xFFFFDCBA), Color(0xFF9C5406))
            FileCategory.DOCUMENTS -> CategoryTileColors(Color(0xFFE4EEFF), Color(0xFFC7DCFF), Color(0xFF1E4FA8))
            FileCategory.PDFS -> CategoryTileColors(Color(0xFFFFE8E8), Color(0xFFFFCDCD), Color(0xFFA82424))
            FileCategory.ARCHIVES -> CategoryTileColors(Color(0xFFF4F6DF), Color(0xFFE4E9B6), Color(0xFF55600D))
            FileCategory.APKS -> CategoryTileColors(Color(0xFFE4F7E8), Color(0xFFC3ECCB), Color(0xFF1A6B2F))
            FileCategory.OTHER, FileCategory.ALL -> CategoryTileColors(Color(0xFFECEFF6), Color(0xFFDCE2EE), Color(0xFF3A4256))
        }
    }
}

object CategoryPalette {
    val Images = Color(0xFF2FB883)
    val Videos = Color(0xFFE85673)
    val Audio = Color(0xFFE89135)
    val Documents = Color(0xFF2F5BE3)
    val Pdfs = Color(0xFFD94A4A)
    val Archives = Color(0xFF8C9626)
    val Apks = Color(0xFF34A853)
    val Downloads = Color(0xFF3586E8)
    val Other = Color(0xFF7B8599)
}

object NovaExpressiveMotion {
    fun <T> defaultSpatial() = androidx.compose.animation.core.spring<T>(
        dampingRatio = 0.72f,
        stiffness = 380f
    )
    fun <T> fastSpatial() = androidx.compose.animation.core.spring<T>(
        dampingRatio = 0.68f,
        stiffness = 800f
    )
    fun <T> slowSpatial() = androidx.compose.animation.core.spring<T>(
        dampingRatio = 0.78f,
        stiffness = 200f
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

    CompositionLocalProvider(LocalNovaIsDark provides useDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = NovaShapes,
            typography = NovaTypography,
            content = content
        )
    }
}
