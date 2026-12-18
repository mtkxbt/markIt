package me.mytkyaw.markit.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import me.mytkyaw.markit.R

enum class ThemeMode {
    LIGHT,
    DARK,
}

val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
)

@Immutable
data class MarkItColors(
    val canvas: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val pearl: Color,
    val borderHairline: Color,
    val dividerSoft: Color,
    val ink: Color,
    val inkMuted: Color,
    val inkSecondary: Color,
    val accent: Color,
    val accentHover: Color,
    val accentBorder: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val focusRing: Color,
    val danger: Color,
    val dangerFill: Color,
    val dangerSoft: Color,
    val backdrop: Color,
    val isDark: Boolean,
)

val LightMarkItColors = MarkItColors(
    canvas = Color(0xFFF8F9FA),
    surface = Color(0xFFFFFFFF),
    surfaceSubtle = Color(0xFFF1F3F5),
    pearl = Color(0xFFF4F5F6),
    borderHairline = Color(0xFFE5E8EB),
    dividerSoft = Color(0xFFE5E8EB),
    ink = Color(0xFF04111D),
    inkMuted = Color(0xFF646D75),
    inkSecondary = Color(0xFF353840),
    accent = Color(0xFF0086FF),
    accentHover = Color(0xFF0073E6),
    accentBorder = Color.Transparent,
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0x1A0086FF),
    focusRing = Color(0xFF0086FF),
    danger = Color(0xFFD70015),
    dangerFill = Color(0xFFD70015),
    dangerSoft = Color(0x14D70015),
    backdrop = Color(0x7A04111D),
    isDark = false,
)

val DarkMarkItColors = MarkItColors(
    canvas = Color(0xFF101011),
    surface = Color(0xFF18191C),
    surfaceSubtle = Color(0xFF202225),
    pearl = Color(0xFF202225),
    borderHairline = Color(0xFF2D3139),
    dividerSoft = Color(0xFF2D3139),
    ink = Color(0xFFFFFFFF),
    inkMuted = Color(0xFF8A939B),
    inkSecondary = Color(0xFFC3C8CE),
    accent = Color(0xFF0086FF),
    accentHover = Color(0xFF1A94FF),
    accentBorder = Color(0x24FFFFFF),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0x290086FF),
    focusRing = Color(0xFF0086FF),
    danger = Color(0xFFFF6961),
    dangerFill = Color(0xFFD70015),
    dangerSoft = Color(0x29FF453A),
    backdrop = Color(0xB8000000),
    isDark = true,
)

val LocalMarkItColors = staticCompositionLocalOf { LightMarkItColors }

private val MarkItTypography = Typography(
    displayLarge = TextStyle(fontFamily = InterFontFamily),
    displayMedium = TextStyle(fontFamily = InterFontFamily),
    displaySmall = TextStyle(fontFamily = InterFontFamily),
    headlineLarge = TextStyle(fontFamily = InterFontFamily),
    headlineMedium = TextStyle(fontFamily = InterFontFamily),
    headlineSmall = TextStyle(fontFamily = InterFontFamily),
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        letterSpacing = (-0.38).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 23.4.sp,
        letterSpacing = (-0.37).sp,
    ),
    titleSmall = TextStyle(fontFamily = InterFontFamily),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.8.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 22.8.sp,
    ),
    bodySmall = TextStyle(fontFamily = InterFontFamily),
    labelLarge = TextStyle(fontFamily = InterFontFamily),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
    ),
)

@Composable
fun MarkItTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit,
) {
    val palette = if (themeMode == ThemeMode.DARK) DarkMarkItColors else LightMarkItColors
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity()
            if (activity != null) {
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = !palette.isDark
                controller.isAppearanceLightNavigationBars = !palette.isDark
            }
        }
    }

    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.canvas,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceSubtle,
            onSurfaceVariant = palette.inkMuted,
            outline = palette.borderHairline,
            error = palette.danger,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            background = palette.canvas,
            onBackground = palette.ink,
            surface = palette.surface,
            onSurface = palette.ink,
            surfaceVariant = palette.surfaceSubtle,
            onSurfaceVariant = palette.inkMuted,
            outline = palette.borderHairline,
            error = palette.danger,
            onError = Color.White,
        )
    }

    CompositionLocalProvider(LocalMarkItColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MarkItTypography,
        ) {
            ProvideTextStyle(
                value = TextStyle(
                    fontFamily = InterFontFamily,
                    fontSize = 15.sp,
                    lineHeight = 21.8.sp,
                    letterSpacing = if (palette.isDark) 0.15.sp else 0.sp,
                ),
                content = content,
            )
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

object ThemePreferenceStore {
    private const val PREFS_NAME = "markit_theme_prefs"
    private const val KEY_THEME = "theme_mode"

    fun load(context: Context, systemDark: Boolean): ThemeMode {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_THEME, null)
        return when (saved) {
            "dark" -> ThemeMode.DARK
            "light" -> ThemeMode.LIGHT
            else -> if (systemDark) ThemeMode.DARK else ThemeMode.LIGHT
        }
    }

    fun save(context: Context, mode: ThemeMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, if (mode == ThemeMode.DARK) "dark" else "light")
            .apply()
    }
}

@Composable
fun rememberInitialThemeMode(context: Context): ThemeMode {
    val systemDark = isSystemInDarkTheme()
    return ThemePreferenceStore.load(context, systemDark)
}
