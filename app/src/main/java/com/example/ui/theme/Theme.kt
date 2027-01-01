package com.example.ui.theme

import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val AireamShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private fun buildLightScheme(accent: AccentColor): ColorScheme = when (accent) {
    AccentColor.AIREAM -> lightColorScheme(
        primary = AireamLightPrimary,
        onPrimary = AireamLightOnPrimary,
        primaryContainer = AireamLightPrimaryContainer,
        onPrimaryContainer = AireamLightOnPrimaryContainer,
        secondary = AireamLightSecondary,
        onSecondary = Color.White,
        secondaryContainer = AireamLightSecondaryContainer,
        onSecondaryContainer = AireamLightOnSecondaryContainer,
        tertiary = AireamLightTertiary,
        background = Color(0xFFF9F7FF),
        onBackground = Color(0xFF1B132B),
        surface = Color(0xFFF9F7FF),
        onSurface = Color(0xFF1B132B),
        surfaceVariant = Color(0xFFEDE8F9),
        onSurfaceVariant = Color(0xFF4B3F61),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF4F0FD),
        surfaceContainer = Color(0xFFF1EDFF),
        surfaceContainerHigh = Color(0xFFE8E1F8),
        surfaceContainerHighest = Color(0xFFDFD6F2),
        outline = Color(0xFF7A6D91),
        outlineVariant = Color(0xFFCEC3E3)
    )
    AccentColor.PURPLE, AccentColor.DYNAMIC -> lightColorScheme(
        primary = PurpleLightPrimary,
        onPrimary = PurpleLightOnPrimary,
        primaryContainer = PurpleLightPrimaryContainer,
        onPrimaryContainer = PurpleLightOnPrimaryContainer,
        secondary = PurpleLightSecondary,
        onSecondary = Color.White,
        secondaryContainer = PurpleLightSecondaryContainer,
        onSecondaryContainer = PurpleLightOnSecondaryContainer,
        tertiary = PurpleLightTertiary,
        background = Color(0xFFFAF7FD),
        onBackground = Color(0xFF1A1522),
        surface = Color(0xFFFAF7FD),
        onSurface = Color(0xFF1A1522),
        surfaceVariant = Color(0xFFECE4F5),
        onSurfaceVariant = Color(0xFF4C4359),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF5EFFB),
        surfaceContainer = Color(0xFFEFE7F7),
        surfaceContainerHigh = Color(0xFFE8DEF2),
        surfaceContainerHighest = Color(0xFFE0D4ED),
        outline = Color(0xFF7D728C),
        outlineVariant = Color(0xFFCFC3DF)
    )
    AccentColor.BLUE -> lightColorScheme(
        primary = BlueLightPrimary,
        onPrimary = Color.White,
        primaryContainer = BlueLightPrimaryContainer,
        onPrimaryContainer = BlueLightOnPrimaryContainer,
        secondary = BlueLightSecondary,
        onSecondary = Color.White,
        secondaryContainer = BlueLightSecondaryContainer,
        onSecondaryContainer = BlueLightOnSecondaryContainer,
        background = Color(0xFFF6F9FE),
        onBackground = Color(0xFF141B26),
        surface = Color(0xFFF6F9FE),
        onSurface = Color(0xFF141B26),
        surfaceVariant = Color(0xFFE1E8F5),
        onSurfaceVariant = Color(0xFF444D5E),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF0F4FC),
        surfaceContainer = Color(0xFFE8EEF8),
        surfaceContainerHigh = Color(0xFFDFE7F4),
        surfaceContainerHighest = Color(0xFFD6DFEE),
        outline = Color(0xFF717B8E),
        outlineVariant = Color(0xFFC4CEE0)
    )
    AccentColor.GREEN -> lightColorScheme(
        primary = GreenLightPrimary,
        onPrimary = Color.White,
        primaryContainer = GreenLightPrimaryContainer,
        onPrimaryContainer = GreenLightOnPrimaryContainer,
        secondary = GreenLightSecondary,
        onSecondary = Color.White,
        secondaryContainer = GreenLightSecondaryContainer,
        onSecondaryContainer = GreenLightOnSecondaryContainer,
        background = Color(0xFFF4FBF7),
        onBackground = Color(0xFF121F1A),
        surface = Color(0xFFF4FBF7),
        onSurface = Color(0xFF121F1A),
        surfaceVariant = Color(0xFFDCEDE5),
        onSurfaceVariant = Color(0xFF3E5148),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFECF6F0),
        surfaceContainer = Color(0xFFE4F0E9),
        surfaceContainerHigh = Color(0xFFDBE9E1),
        surfaceContainerHighest = Color(0xFFD2E2D9),
        outline = Color(0xFF6B7F75),
        outlineVariant = Color(0xFFBDD1C7)
    )
    AccentColor.ORANGE -> lightColorScheme(
        primary = OrangeLightPrimary,
        onPrimary = Color.White,
        primaryContainer = OrangeLightPrimaryContainer,
        onPrimaryContainer = OrangeLightOnPrimaryContainer,
        secondary = OrangeLightSecondary,
        onSecondary = Color.White,
        secondaryContainer = OrangeLightSecondaryContainer,
        onSecondaryContainer = OrangeLightOnSecondaryContainer,
        background = Color(0xFFFFF8F5),
        onBackground = Color(0xFF231712),
        surface = Color(0xFFFFF8F5),
        onSurface = Color(0xFF231712),
        surfaceVariant = Color(0xFFF5E3DA),
        onSurfaceVariant = Color(0xFF56433A),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFDF1EB),
        surfaceContainer = Color(0xFFF8E9E1),
        surfaceContainerHigh = Color(0xFFF2E0D6),
        surfaceContainerHighest = Color(0xFFECD7CB),
        outline = Color(0xFF867166),
        outlineVariant = Color(0xFFD8C2B7)
    )
    AccentColor.RED -> lightColorScheme(
        primary = RedLightPrimary,
        onPrimary = Color.White,
        primaryContainer = RedLightPrimaryContainer,
        onPrimaryContainer = RedLightOnPrimaryContainer,
        secondary = RedLightSecondary,
        onSecondary = Color.White,
        secondaryContainer = RedLightSecondaryContainer,
        onSecondaryContainer = RedLightOnSecondaryContainer,
        background = Color(0xFFFFF7F8),
        onBackground = Color(0xFF231518),
        surface = Color(0xFFFFF7F8),
        onSurface = Color(0xFF231518),
        surfaceVariant = Color(0xFFF4E0E4),
        onSurfaceVariant = Color(0xFF553F44),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFFCEFF2),
        surfaceContainer = Color(0xFFF7E7EB),
        surfaceContainerHigh = Color(0xFFF1DDE2),
        surfaceContainerHighest = Color(0xFFEAD3D9),
        outline = Color(0xFF846D73),
        outlineVariant = Color(0xFFD7BFC5)
    )
}

private fun buildDarkScheme(accent: AccentColor): ColorScheme = when (accent) {
    AccentColor.AIREAM -> darkColorScheme(
        primary = AireamDarkPrimary,
        onPrimary = AireamDarkOnPrimary,
        primaryContainer = AireamDarkPrimaryContainer,
        onPrimaryContainer = AireamDarkOnPrimaryContainer,
        secondary = AireamDarkSecondary,
        onSecondary = Color(0xFF472800),
        secondaryContainer = AireamDarkSecondaryContainer,
        onSecondaryContainer = AireamDarkOnSecondaryContainer,
        tertiary = AireamDarkTertiary,
        background = Color(0xFF150E22),
        onBackground = Color(0xFFF1EDFF),
        surface = Color(0xFF150E22),
        onSurface = Color(0xFFF1EDFF),
        surfaceVariant = Color(0xFF281D3D),
        onSurfaceVariant = Color(0xFFCBBFE0),
        surfaceContainerLowest = Color(0xFF0E0918),
        surfaceContainerLow = Color(0xFF1B132B),
        surfaceContainer = Color(0xFF231836),
        surfaceContainerHigh = Color(0xFF2D2044),
        surfaceContainerHighest = Color(0xFF382952),
        outline = Color(0xFF8E7FA8),
        outlineVariant = Color(0xFF46375E)
    )
    AccentColor.PURPLE, AccentColor.DYNAMIC -> darkColorScheme(
        primary = PurpleDarkPrimary,
        onPrimary = PurpleDarkOnPrimary,
        primaryContainer = PurpleDarkPrimaryContainer,
        onPrimaryContainer = PurpleDarkOnPrimaryContainer,
        secondary = PurpleDarkSecondary,
        onSecondary = Color(0xFF420063),
        secondaryContainer = PurpleDarkSecondaryContainer,
        onSecondaryContainer = PurpleDarkOnSecondaryContainer,
        tertiary = PurpleDarkTertiary,
        background = Color(0xFF131018),
        onBackground = Color(0xFFEDE6F5),
        surface = Color(0xFF131018),
        onSurface = Color(0xFFEDE6F5),
        surfaceVariant = Color(0xFF2B2436),
        onSurfaceVariant = Color(0xFFCBBFD9),
        surfaceContainerLowest = Color(0xFF0D0B11),
        surfaceContainerLow = Color(0xFF1A1621),
        surfaceContainer = Color(0xFF201B29),
        surfaceContainerHigh = Color(0xFF2A2336),
        surfaceContainerHighest = Color(0xFF342C42),
        outline = Color(0xFF9387A3),
        outlineVariant = Color(0xFF463D54)
    )
    AccentColor.BLUE -> darkColorScheme(
        primary = BlueDarkPrimary,
        onPrimary = BlueDarkOnPrimary,
        primaryContainer = BlueDarkPrimaryContainer,
        onPrimaryContainer = BlueDarkOnPrimaryContainer,
        secondary = BlueDarkSecondary,
        onSecondary = Color(0xFF002F65),
        secondaryContainer = BlueDarkSecondaryContainer,
        onSecondaryContainer = BlueDarkOnSecondaryContainer,
        background = Color(0xFF0E131B),
        onBackground = Color(0xFFE3E8F2),
        surface = Color(0xFF0E131B),
        onSurface = Color(0xFFE3E8F2),
        surfaceVariant = Color(0xFF222B3A),
        onSurfaceVariant = Color(0xFFBDC7DA),
        surfaceContainerLowest = Color(0xFF090D13),
        surfaceContainerLow = Color(0xFF151C27),
        surfaceContainer = Color(0xFF1A2230),
        surfaceContainerHigh = Color(0xFF232C3D),
        surfaceContainerHighest = Color(0xFF2C364A),
        outline = Color(0xFF8590A6),
        outlineVariant = Color(0xFF3C475B)
    )
    AccentColor.GREEN -> darkColorScheme(
        primary = GreenDarkPrimary,
        onPrimary = GreenDarkOnPrimary,
        primaryContainer = GreenDarkPrimaryContainer,
        onPrimaryContainer = GreenDarkOnPrimaryContainer,
        secondary = GreenDarkSecondary,
        onSecondary = Color(0xFF00382D),
        secondaryContainer = GreenDarkSecondaryContainer,
        onSecondaryContainer = GreenDarkOnSecondaryContainer,
        background = Color(0xFF0D1612),
        onBackground = Color(0xFFE0EFE8),
        surface = Color(0xFF0D1612),
        onSurface = Color(0xFFE0EFE8),
        surfaceVariant = Color(0xFF1F2F28),
        onSurfaceVariant = Color(0xFFB6CDC2),
        surfaceContainerLowest = Color(0xFF080F0C),
        surfaceContainerLow = Color(0xFF141F1A),
        surfaceContainer = Color(0xFF192620),
        surfaceContainerHigh = Color(0xFF21312A),
        surfaceContainerHighest = Color(0xFF2A3C34),
        outline = Color(0xFF80978C),
        outlineVariant = Color(0xFF374C42)
    )
    AccentColor.ORANGE -> darkColorScheme(
        primary = OrangeDarkPrimary,
        onPrimary = OrangeDarkOnPrimary,
        primaryContainer = OrangeDarkPrimaryContainer,
        onPrimaryContainer = OrangeDarkOnPrimaryContainer,
        secondary = OrangeDarkSecondary,
        onSecondary = Color(0xFF532000),
        secondaryContainer = OrangeDarkSecondaryContainer,
        onSecondaryContainer = OrangeDarkOnSecondaryContainer,
        background = Color(0xFF17100D),
        onBackground = Color(0xFFF3E4DD),
        surface = Color(0xFF17100D),
        onSurface = Color(0xFFF3E4DD),
        surfaceVariant = Color(0xFF31241E),
        onSurfaceVariant = Color(0xFFD5BEB2),
        surfaceContainerLowest = Color(0xFF100A08),
        surfaceContainerLow = Color(0xFF1E1612),
        surfaceContainer = Color(0xFF251B16),
        surfaceContainerHigh = Color(0xFF30231D),
        surfaceContainerHighest = Color(0xFF3B2C25),
        outline = Color(0xFF9C8579),
        outlineVariant = Color(0xFF4F3E35)
    )
    AccentColor.RED -> darkColorScheme(
        primary = RedDarkPrimary,
        onPrimary = RedDarkOnPrimary,
        primaryContainer = RedDarkPrimaryContainer,
        onPrimaryContainer = RedDarkOnPrimaryContainer,
        secondary = RedDarkSecondary,
        onSecondary = Color(0xFF5B0D25),
        secondaryContainer = RedDarkSecondaryContainer,
        onSecondaryContainer = RedDarkOnSecondaryContainer,
        background = Color(0xFF170F11),
        onBackground = Color(0xFFF3E2E6),
        surface = Color(0xFF170F11),
        onSurface = Color(0xFFF3E2E6),
        surfaceVariant = Color(0xFF302125),
        onSurfaceVariant = Color(0xFFD3BAC0),
        surfaceContainerLowest = Color(0xFF10090B),
        surfaceContainerLow = Color(0xFF1E1518),
        surfaceContainer = Color(0xFF251A1D),
        surfaceContainerHigh = Color(0xFF2F2226),
        surfaceContainerHighest = Color(0xFF3A2B2F),
        outline = Color(0xFF9A8087),
        outlineVariant = Color(0xFF4E3B40)
    )
}

private fun ColorScheme.asOledBlack(): ColorScheme = copy(
    background = OledBlack,
    surface = OledBlack,
    surfaceDim = OledBlack,
    surfaceBright = OledSurfaceHigh,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = OledBlack,
    surfaceContainer = OledSurfaceContainer,
    surfaceContainerHigh = OledSurfaceHigh,
    surfaceContainerHighest = OledSurfaceHighest,
    surfaceVariant = OledSurfaceContainer,
    outline = OledOutline,
    outlineVariant = OledOutlineVariant
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AireamTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentColor: AccentColor = AccentColor.AIREAM,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.OLED -> true
    }
    val useOled = themeMode == ThemeMode.OLED
    val canUseDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        accentColor == AccentColor.DYNAMIC

    val baseScheme = when {
        canUseDynamic && useDark -> dynamicDarkColorScheme(context)
        canUseDynamic && !useDark -> dynamicLightColorScheme(context)
        useDark -> buildDarkScheme(accentColor)
        else -> buildLightScheme(accentColor)
    }

    val colorScheme = if (useOled) baseScheme.asOledBlack() else baseScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findComponentActivity() ?: return@SideEffect
            val barStyle = if (useDark) {
                SystemBarStyle.dark(AndroidColor.TRANSPARENT)
            } else {
                SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
            }
            activity.enableEdgeToEdge(
                statusBarStyle = barStyle,
                navigationBarStyle = barStyle
            )
            val window = activity.window
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDark
            insetsController.isAppearanceLightNavigationBars = !useDark
        }
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        typography = AireamTypography,
        shapes = AireamShapes,
        content = content
    )
}

private tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}
