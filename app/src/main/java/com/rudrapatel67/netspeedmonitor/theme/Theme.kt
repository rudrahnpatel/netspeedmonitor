package com.rudrapatel67.netspeedmonitor.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rudrapatel67.netspeedmonitor.data.PreferenceManager
import com.rudrapatel67.netspeedmonitor.data.ThemeColor
import com.rudrapatel67.netspeedmonitor.data.ThemeStyle

@Composable
fun NetSpeedTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val preferenceManager = remember { PreferenceManager.getInstance(context) }
    val themeStyle by preferenceManager.themeStyle.collectAsStateWithLifecycle()
    val themeColor by preferenceManager.themeColor.collectAsStateWithLifecycle()
    val isAmoled by preferenceManager.isAmoled.collectAsStateWithLifecycle()

    val colorScheme = remember(darkTheme, themeStyle, themeColor, isAmoled) {
        generateColorScheme(context, darkTheme, themeStyle, themeColor, isAmoled)
    }

    MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}

/**
 * Holds all style-specific overrides derived from the seed color.
 * Each field is a (h, s, v) triple for [hsv].
 *
 * primH/S/V      - primary color
 * secH/S         - secondary hue & saturation (brightness mirrors primary tier)
 * terH/S         - tertiary hue & saturation
 * containerSMul  - saturation multiplier for primary container
 * surfVarSMul    - saturation multiplier for surfaceVariant
 */
private data class StyleParams(
    val primH: Float, val primS: Float,
    val secH: Float, val secS: Float,
    val terH: Float, val terS: Float,
    val containerSMul: Float = 1f,
    val surfVarSMul: Float = 0.18f
)

private fun deriveStyleParams(seedH: Float, seedSat: Float, style: ThemeStyle): StyleParams {
    return when (style) {
        // Tonal Spot: standard balanced palette, slight secondary hue rotation
        ThemeStyle.TONAL_SPOT -> StyleParams(
            primH = seedH, primS = minOf(seedSat * 0.82f, 0.78f),
            secH = (seedH + 20f) % 360f, secS = minOf(seedSat * 0.55f, 0.55f),
            terH = (seedH + 40f) % 360f, terS = minOf(seedSat * 0.45f, 0.45f),
            surfVarSMul = 0.15f
        )
        // Auto: same as Tonal Spot (default)
        ThemeStyle.AUTO -> StyleParams(
            primH = seedH, primS = minOf(seedSat * 0.82f, 0.78f),
            secH = (seedH + 20f) % 360f, secS = minOf(seedSat * 0.55f, 0.55f),
            terH = (seedH + 40f) % 360f, terS = minOf(seedSat * 0.45f, 0.45f),
            surfVarSMul = 0.15f
        )
        // Expressive: vivid, boosted saturation, wide hue spread
        ThemeStyle.EXPRESSIVE -> StyleParams(
            primH = seedH, primS = minOf(seedSat * 1.25f, 1.0f),
            secH = (seedH + 70f) % 360f, secS = minOf(seedSat * 1.1f, 0.95f),
            terH = (seedH + 140f) % 360f, terS = minOf(seedSat * 1.1f, 0.95f),
            containerSMul = 1.2f, surfVarSMul = 0.25f
        )
        // Content: faithful to seed, moderate secondary, tight rotation
        ThemeStyle.CONTENT -> StyleParams(
            primH = seedH, primS = minOf(seedSat * 0.92f, 0.88f),
            secH = (seedH + 12f) % 360f, secS = minOf(seedSat * 0.72f, 0.70f),
            terH = (seedH + 25f) % 360f, terS = minOf(seedSat * 0.60f, 0.58f),
            surfVarSMul = 0.18f
        )
        // Fidelity: most faithful to seed, minimal rotation, full saturation kept
        ThemeStyle.FIDELITY -> StyleParams(
            primH = seedH, primS = minOf(seedSat, 0.95f),
            secH = seedH, secS = minOf(seedSat * 0.85f, 0.82f),
            terH = (seedH + 8f) % 360f, terS = minOf(seedSat * 0.75f, 0.72f),
            containerSMul = 1.1f, surfVarSMul = 0.20f
        )
        // Fruit Salad: analogous palette, shifts primary hue +25, very saturated
        ThemeStyle.FRUIT_SALAD -> StyleParams(
            primH = (seedH + 25f) % 360f, primS = minOf(seedSat * 1.05f, 0.92f),
            secH = seedH, secS = minOf(seedSat, 0.88f),
            terH = (seedH + 55f) % 360f, terS = minOf(seedSat * 0.9f, 0.85f),
            containerSMul = 1.1f, surfVarSMul = 0.20f
        )
        // Neutral: heavily desaturated, almost gray
        ThemeStyle.NEUTRAL -> StyleParams(
            primH = seedH, primS = minOf(seedSat * 0.22f, 0.22f),
            secH = seedH, secS = minOf(seedSat * 0.12f, 0.12f),
            terH = seedH, terS = minOf(seedSat * 0.08f, 0.08f),
            surfVarSMul = 0.05f
        )
        // Rainbow: triadic, maximum saturation on all three roles
        ThemeStyle.RAINBOW -> StyleParams(
            primH = seedH, primS = minOf(seedSat * 1.3f, 1.0f),
            secH = (seedH + 120f) % 360f, secS = minOf(seedSat * 1.2f, 1.0f),
            terH = (seedH + 240f) % 360f, terS = minOf(seedSat * 1.2f, 1.0f),
            containerSMul = 1.3f, surfVarSMul = 0.30f
        )
        // Monochrome handled separately
        ThemeStyle.MONOCHROME -> StyleParams(
            primH = 0f, primS = 0f,
            secH = 0f, secS = 0f,
            terH = 0f, terS = 0f
        )
    }
}

fun generateColorScheme(
    context: Context,
    darkTheme: Boolean,
    themeStyle: ThemeStyle,
    themeColor: ThemeColor,
    isAmoled: Boolean = false
): ColorScheme {
    // System dynamic color (wallpaper-based) only if user picks SYSTEM
    if (themeColor == ThemeColor.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val baseScheme = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        return if (darkTheme && isAmoled) {
            baseScheme.copy(
                background = Color(0xFF000000),
                surface = Color(0xFF000000),
                surfaceVariant = Color(0xFF121212)
            )
        } else {
            baseScheme
        }
    }

    // Monochrome: no hue, pure gray scale
    if (themeStyle == ThemeStyle.MONOCHROME) {
        return if (darkTheme) {
            darkColorScheme(
                primary = Color(0xFFE0E0E0),
                onPrimary = Color(0xFF1A1A1A),
                primaryContainer = Color(0xFF3A3A3A),
                onPrimaryContainer = Color(0xFFE8E8E8),
                secondary = Color(0xFFBDBDBD),
                onSecondary = Color(0xFF1A1A1A),
                secondaryContainer = Color(0xFF2C2C2C),
                onSecondaryContainer = Color(0xFFDEDEDE),
                tertiary = Color(0xFF9E9E9E),
                onTertiary = Color(0xFF1A1A1A),
                background = if (isAmoled) Color(0xFF000000) else Color(0xFF111111),
                onBackground = Color(0xFFE6E6E6),
                surface = if (isAmoled) Color(0xFF000000) else Color(0xFF111111),
                onSurface = Color(0xFFE6E6E6),
                surfaceVariant = if (isAmoled) Color(0xFF121212) else Color(0xFF212121),
                onSurfaceVariant = Color(0xFFBBBBBB)
            )
        } else {
            lightColorScheme(
                primary = Color(0xFF212121),
                onPrimary = Color(0xFFFFFFFF),
                primaryContainer = Color(0xFFE0E0E0),
                onPrimaryContainer = Color(0xFF111111),
                secondary = Color(0xFF424242),
                onSecondary = Color(0xFFFFFFFF),
                secondaryContainer = Color(0xFFF5F5F5),
                onSecondaryContainer = Color(0xFF212121),
                tertiary = Color(0xFF616161),
                onTertiary = Color(0xFFFFFFFF),
                background = Color(0xFFF9F9F9),
                onBackground = Color(0xFF111111),
                surface = Color(0xFFF9F9F9),
                onSurface = Color(0xFF111111),
                surfaceVariant = Color(0xFFEEEEEE),
                onSurfaceVariant = Color(0xFF424242)
            )
        }
    }

    // Seed color - ensure full alpha before converting
    val seedArgb = (themeColor.primaryColorHex or 0xFF000000L).toInt()
    val seedHsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seedArgb, seedHsv)
    val seedH = seedHsv[0]
    val seedSat = seedHsv[1].coerceIn(0f, 1f)

    val p = deriveStyleParams(seedH, seedSat, themeStyle)

    return if (darkTheme) {
        // Dark theme tonal targets:
        // primary: V=0.84 (tone~80), onPrimary: V=0.12 (tone~10)
        // container: V=0.28 (tone~30), onContainer: V=0.94 (tone~90)
        darkColorScheme(
            primary = hsv(p.primH, p.primS, 0.84f),
            onPrimary = hsv(p.primH, p.primS, 0.12f),
            primaryContainer = hsv(p.primH, minOf(p.primS * p.containerSMul, 0.9f), 0.28f),
            onPrimaryContainer = hsv(p.primH, p.primS * 0.35f, 0.94f),

            secondary = hsv(p.secH, p.secS, 0.80f),
            onSecondary = hsv(p.secH, p.secS, 0.12f),
            secondaryContainer = hsv(p.secH, p.secS * 0.8f, 0.24f),
            onSecondaryContainer = hsv(p.secH, p.secS * 0.3f, 0.94f),

            tertiary = hsv(p.terH, p.terS, 0.80f),
            onTertiary = hsv(p.terH, p.terS, 0.12f),
            tertiaryContainer = hsv(p.terH, p.terS * 0.8f, 0.24f),
            onTertiaryContainer = hsv(p.terH, p.terS * 0.3f, 0.94f),

            background = if (isAmoled) Color(0xFF000000) else Color(0xFF101416),
            onBackground = Color(0xFFE1E3E5),
            surface = if (isAmoled) Color(0xFF000000) else Color(0xFF101416),
            onSurface = Color(0xFFE1E3E5),
            surfaceVariant = if (isAmoled) Color(0xFF121212) else hsv(p.primH, p.surfVarSMul, 0.18f),
            onSurfaceVariant = hsv(p.primH, p.surfVarSMul * 0.6f, 0.78f),
            outline = hsv(p.primH, p.surfVarSMul * 0.5f, 0.58f),
            outlineVariant = hsv(p.primH, p.surfVarSMul * 0.7f, 0.30f),

            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),

            inverseSurface = Color(0xFFE1E3E5),
            inverseOnSurface = Color(0xFF2E3133),
            inversePrimary = hsv(p.primH, p.primS, 0.46f)
        )
    } else {
        // Light theme tonal targets:
        // primary: V=0.50 (tone~40), onPrimary: white
        // container: V=0.96 (tone~90), onContainer: V=0.16 (tone~10)
        lightColorScheme(
            primary = hsv(p.primH, p.primS, 0.50f),
            onPrimary = Color.White,
            primaryContainer = hsv(p.primH, minOf(p.primS * 0.38f * p.containerSMul, 0.6f), 0.97f),
            onPrimaryContainer = hsv(p.primH, p.primS, 0.16f),

            secondary = hsv(p.secH, p.secS, 0.46f),
            onSecondary = Color.White,
            secondaryContainer = hsv(p.secH, p.secS * 0.32f, 0.97f),
            onSecondaryContainer = hsv(p.secH, p.secS, 0.16f),

            tertiary = hsv(p.terH, p.terS, 0.46f),
            onTertiary = Color.White,
            tertiaryContainer = hsv(p.terH, p.terS * 0.32f, 0.97f),
            onTertiaryContainer = hsv(p.terH, p.terS, 0.16f),

            background = Color(0xFFF5F8FA),
            onBackground = Color(0xFF191C1E),
            surface = Color(0xFFF5F8FA),
            onSurface = Color(0xFF191C1E),
            surfaceVariant = hsv(p.primH, p.surfVarSMul * 0.7f, 0.93f),
            onSurfaceVariant = hsv(p.primH, p.surfVarSMul * 0.5f, 0.30f),
            outline = hsv(p.primH, p.surfVarSMul * 0.4f, 0.46f),
            outlineVariant = hsv(p.primH, p.surfVarSMul * 0.3f, 0.82f),

            error = Color(0xFFB3261E),
            onError = Color.White,
            errorContainer = Color(0xFFF9DEDC),
            onErrorContainer = Color(0xFF410E0B),

            inverseSurface = Color(0xFF2E3133),
            inverseOnSurface = Color(0xFFEFF1F3),
            inversePrimary = hsv(p.primH, p.primS, 0.82f)
        )
    }
}

/**
 * Create a Compose [Color] from HSV components.
 * @param h Hue 0-360, s Saturation 0-1, v Value/Brightness 0-1
 */
private fun hsv(h: Float, s: Float, v: Float): Color {
    val argb = android.graphics.Color.HSVToColor(
        floatArrayOf(h, s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))
    )
    return Color(argb)
}
