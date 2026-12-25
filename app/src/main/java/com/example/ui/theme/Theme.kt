package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val TelegramLightColorScheme = lightColorScheme(
    primary = TelegramBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8F0FD),
    onPrimaryContainer = Color(0xFF0A4D73),
    secondary = TelegramBlueDark,
    onSecondary = Color.White,
    secondaryContainer = LightSurfaceVariant,
    onSecondaryContainer = LightOnSurface,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = Color(0xFFEBF0F5),
    error = ErrorRed,
    onError = Color.White,
)

private val TelegramDarkColorScheme = darkColorScheme(
    primary = TelegramBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1F3B52),
    onPrimaryContainer = Color(0xFF8CD0F5),
    secondary = Color(0xFF56B4E9),
    onSecondary = Color(0xFF082032),
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkOnSurface,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = Color(0xFF1B2734),
    error = Color(0xFFEF5350),
    onError = Color.White,
)

data class TelegramExtraColors(
    val isDark: Boolean,
    val outgoingBubble: Color,
    val incomingBubble: Color,
    val outgoingMeta: Color,
    val incomingMeta: Color,
    val onlineDot: Color,
    val mutedBadge: Color,
    val headerSurface: Color,
)

val LocalTelegramColors = staticCompositionLocalOf {
    TelegramExtraColors(
        isDark = false,
        outgoingBubble = BubbleOutgoingLight,
        incomingBubble = BubbleIncomingLight,
        outgoingMeta = BubbleMetaOutgoingLight,
        incomingMeta = BubbleMetaIncomingLight,
        onlineDot = OnlineGreen,
        mutedBadge = MutedBadgeLight,
        headerSurface = TelegramHeaderLight,
    )
}

val TelegramShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TelegramTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) TelegramDarkColorScheme else TelegramLightColorScheme
    val extras = if (darkTheme) {
        TelegramExtraColors(
            isDark = true,
            outgoingBubble = BubbleOutgoingDark,
            incomingBubble = BubbleIncomingDark,
            outgoingMeta = BubbleMetaOutgoingDark,
            incomingMeta = BubbleMetaIncomingDark,
            onlineDot = OnlineGreen,
            mutedBadge = MutedBadgeDark,
            headerSurface = TelegramHeaderDark,
        )
    } else {
        TelegramExtraColors(
            isDark = false,
            outgoingBubble = BubbleOutgoingLight,
            incomingBubble = BubbleIncomingLight,
            outgoingMeta = BubbleMetaOutgoingLight,
            incomingMeta = BubbleMetaIncomingLight,
            onlineDot = OnlineGreen,
            mutedBadge = MutedBadgeLight,
            headerSurface = TelegramHeaderLight,
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                @Suppress("DEPRECATION")
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                @Suppress("DEPRECATION")
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
            }
        }
    }

    CompositionLocalProvider(LocalTelegramColors provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TelegramTypography,
            shapes = TelegramShapes,
            content = content,
        )
    }
}
