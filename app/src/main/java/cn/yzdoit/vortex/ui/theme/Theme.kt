package cn.yzdoit.vortex.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Immutable
data class VortexExtendedColors(
    val isDark: Boolean,
    val canvas: Color,
    val cardSurface: Color,
    val pillSurface: Color,
    val borderSubtle: Color,
    val dividerHairline: Color,
    val brandBlue: Color,
    val onBrandBlue: Color,
    val brandBlueSoft: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val darkPill: Color,
    val onDarkPill: Color,
    val statusGreen: Color,
    val statusGreenSoft: Color,
    val statusAmber: Color,
    val statusAmberSoft: Color,
    val statusRed: Color,
    val statusRedSoft: Color,
    val mapRealBlue: Color,
    val mapMockOrange: Color
)

private val LightVortexColors = VortexExtendedColors(
    isDark = false,
    canvas = BgCanvasLight,
    cardSurface = BgPureLight,
    pillSurface = SurfacePillLight,
    borderSubtle = BorderSubtleLight,
    dividerHairline = DividerHairlineLight,
    brandBlue = BrandBlueLight,
    onBrandBlue = OnBrandBlueLight,
    brandBlueSoft = BrandBlueSoftLight,
    textPrimary = TextPrimaryLight,
    textSecondary = TextSecondaryLight,
    textMuted = TextMutedLight,
    darkPill = DarkPillLight,
    onDarkPill = OnDarkPillLight,
    statusGreen = StatusGreenLight,
    statusGreenSoft = StatusGreenSoftLight,
    statusAmber = StatusAmberLight,
    statusAmberSoft = StatusAmberSoftLight,
    statusRed = StatusRedLight,
    statusRedSoft = StatusRedSoftLight,
    mapRealBlue = MapRealBlueLight,
    mapMockOrange = MapMockOrangeLight
)

private val DarkVortexColors = VortexExtendedColors(
    isDark = true,
    canvas = BgCanvasDark,
    cardSurface = BgPureDark,
    pillSurface = SurfacePillDark,
    borderSubtle = BorderSubtleDark,
    dividerHairline = DividerHairlineDark,
    brandBlue = BrandBlueDark,
    onBrandBlue = OnBrandBlueDark,
    brandBlueSoft = BrandBlueSoftDark,
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    textMuted = TextMutedDark,
    darkPill = DarkPillDark,
    onDarkPill = OnDarkPillDark,
    statusGreen = StatusGreenDark,
    statusGreenSoft = StatusGreenSoftDark,
    statusAmber = StatusAmberDark,
    statusAmberSoft = StatusAmberSoftDark,
    statusRed = StatusRedDark,
    statusRedSoft = StatusRedSoftDark,
    mapRealBlue = MapRealBlueDark,
    mapMockOrange = MapMockOrangeDark
)

private val LocalVortexColors = staticCompositionLocalOf { LightVortexColors }

val MaterialTheme.vortexColors: VortexExtendedColors
    @Composable
    @ReadOnlyComposable
    get() = LocalVortexColors.current

private val DarkColorScheme = darkColorScheme(
    primary = BrandBlueDark,
    onPrimary = OnBrandBlueDark,
    primaryContainer = BrandBlueSoftDark,
    onPrimaryContainer = BrandBlueDark,
    secondary = SurfacePillDark,
    onSecondary = TextPrimaryDark,
    secondaryContainer = SurfacePillDark,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = StatusAmberDark,
    onTertiary = Color(0xFF2B1C05),
    tertiaryContainer = StatusAmberSoftDark,
    onTertiaryContainer = StatusAmberDark,
    background = BgCanvasDark,
    onBackground = TextPrimaryDark,
    surface = BgPureDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfacePillDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = BorderSubtleDark,
    outlineVariant = DividerHairlineDark,
    error = StatusRedDark,
    onError = Color(0xFF2A0909),
    errorContainer = StatusRedSoftDark,
    onErrorContainer = StatusRedDark,
    inverseSurface = DarkPillDark,
    inverseOnSurface = OnDarkPillDark
)

private val LightColorScheme = lightColorScheme(
    primary = BrandBlueLight,
    onPrimary = OnBrandBlueLight,
    primaryContainer = BrandBlueSoftLight,
    onPrimaryContainer = BrandBlueLight,
    secondary = SurfacePillLight,
    onSecondary = TextPrimaryLight,
    secondaryContainer = SurfacePillLight,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = StatusAmberLight,
    onTertiary = Color.White,
    tertiaryContainer = StatusAmberSoftLight,
    onTertiaryContainer = StatusAmberLight,
    background = BgCanvasLight,
    onBackground = TextPrimaryLight,
    surface = BgPureLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfacePillLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = BorderSubtleLight,
    outlineVariant = DividerHairlineLight,
    error = StatusRedLight,
    onError = Color.White,
    errorContainer = StatusRedSoftLight,
    onErrorContainer = StatusRedLight,
    inverseSurface = DarkPillLight,
    inverseOnSurface = OnDarkPillLight
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun VortexTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val extendedColors = if (darkTheme) DarkVortexColors else LightVortexColors
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalVortexColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
