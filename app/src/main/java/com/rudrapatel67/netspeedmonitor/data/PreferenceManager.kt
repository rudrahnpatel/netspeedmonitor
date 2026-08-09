package com.rudrapatel67.netspeedmonitor.data

import android.content.Context
import android.content.SharedPreferences
import com.rudrapatel67.netspeedmonitor.R
import android.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import androidx.core.content.ContextCompat

enum class NotificationStyle(val displayName: String) {
    CIRCULAR_GAUGE("Circular"),
    PROGRESS_BAR("Progress"),
    GRAPH("Graph")
}

enum class SpeedDisplayMode(val displayName: String) {
    SEPARATED("Separated"),
    COMBINED("Combined")
}

enum class GlobalSpeedUnit(val displayName: String, val unitLabel: String) {
    BYTES("MBps (Bytes)", "MB/s"),
    BITS("Mbps (Bits)", "Mbps")
}

enum class ThemeStyle(val displayName: String, val iconRes: Int) {
    AUTO("Auto", R.drawable.ic_theme_auto),
    CONTENT("Content", R.drawable.ic_theme_content),
    EXPRESSIVE("Expressive", R.drawable.ic_theme_expressive),
    FIDELITY("Fidelity", R.drawable.ic_theme_fidelity),
    FRUIT_SALAD("Fruit Salad", R.drawable.ic_theme_fruit_salad),
    MONOCHROME("Monochrome", R.drawable.ic_theme_monochrome),
    NEUTRAL("Neutral", R.drawable.ic_theme_neutral),
    RAINBOW("Rainbow", R.drawable.ic_theme_rainbow),
    TONAL_SPOT("Tonal Spot", R.drawable.ic_theme_tonal_spot)
}

enum class ThemeColor(val displayName: String, val primaryColorHex: Long) {
    SYSTEM("System", 0xFF006A60),
    BLUE("Ocean Blue", 0xFF0061A4),
    TEAL("Emerald Teal", 0xFF00796B),
    PURPLE("Violet Purple", 0xFF6750A4),
    AMBER("Sunset Amber", 0xFF825500),
    GREEN("Forest Green", 0xFF1B6D36),
    PINK("Rose Pink", 0xFF984061),
    RED("Crimson Red", 0xFFB3261E),
    SLATE("Slate Gray", 0xFF4F616E)
}

class PreferenceManager(private val context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    
    private val _notificationStyle = MutableStateFlow(getNotificationStyle())
    val notificationStyle: StateFlow<NotificationStyle> = _notificationStyle.asStateFlow()

    private val _speedDisplayMode = MutableStateFlow(getSpeedDisplayMode())
    val speedDisplayMode: StateFlow<SpeedDisplayMode> = _speedDisplayMode.asStateFlow()

    private val _globalSpeedUnit = MutableStateFlow(getGlobalSpeedUnit())
    val globalSpeedUnit: StateFlow<GlobalSpeedUnit> = _globalSpeedUnit.asStateFlow()

    private val _isAmoled = MutableStateFlow(getIsAmoled())
    val isAmoled: StateFlow<Boolean> = _isAmoled.asStateFlow()

    private val _themeStyle = MutableStateFlow(getThemeStyle())
    val themeStyle: StateFlow<ThemeStyle> = _themeStyle.asStateFlow()

    private val _themeColor = MutableStateFlow(getThemeColor())
    val themeColor: StateFlow<ThemeColor> = _themeColor.asStateFlow()

    fun setNotificationStyle(style: NotificationStyle) {
        prefs.edit().putString(KEY_NOTIFICATION_STYLE, style.name).apply()
        _notificationStyle.value = style
    }

    private fun getNotificationStyle(): NotificationStyle {
        val styleName = prefs.getString(KEY_NOTIFICATION_STYLE, NotificationStyle.PROGRESS_BAR.name)
        return try {
            NotificationStyle.valueOf(styleName ?: NotificationStyle.PROGRESS_BAR.name)
        } catch (e: Exception) {
            NotificationStyle.PROGRESS_BAR
        }
    }

    fun setSpeedDisplayMode(mode: SpeedDisplayMode) {
        prefs.edit().putString(KEY_SPEED_DISPLAY_MODE, mode.name).apply()
        _speedDisplayMode.value = mode
    }

    private fun getSpeedDisplayMode(): SpeedDisplayMode {
        val modeName = prefs.getString(KEY_SPEED_DISPLAY_MODE, SpeedDisplayMode.SEPARATED.name)
        return try {
            SpeedDisplayMode.valueOf(modeName ?: SpeedDisplayMode.SEPARATED.name)
        } catch (e: Exception) {
            SpeedDisplayMode.SEPARATED
        }
    }

    fun setGlobalSpeedUnit(unit: GlobalSpeedUnit) {
        prefs.edit().putString(KEY_GLOBAL_SPEED_UNIT, unit.name).apply()
        _globalSpeedUnit.value = unit
    }

    private fun getGlobalSpeedUnit(): GlobalSpeedUnit {
        val unitName = prefs.getString(KEY_GLOBAL_SPEED_UNIT, GlobalSpeedUnit.BYTES.name)
        return try {
            GlobalSpeedUnit.valueOf(unitName ?: GlobalSpeedUnit.BYTES.name)
        } catch (e: Exception) {
            GlobalSpeedUnit.BYTES
        }
    }

    fun setIsAmoled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_IS_AMOLED, enabled).apply()
        _isAmoled.value = enabled
    }

    private fun getIsAmoled(): Boolean {
        return prefs.getBoolean(KEY_IS_AMOLED, false)
    }

    fun setThemeStyle(style: ThemeStyle) {
        prefs.edit().putString(KEY_THEME_STYLE, style.name).apply()
        _themeStyle.value = style
    }

    private fun getThemeStyle(): ThemeStyle {
        val styleName = prefs.getString(KEY_THEME_STYLE, ThemeStyle.TONAL_SPOT.name)
        return try {
            ThemeStyle.valueOf(styleName ?: ThemeStyle.TONAL_SPOT.name)
        } catch (e: Exception) {
            ThemeStyle.TONAL_SPOT
        }
    }

    fun setThemeColor(color: ThemeColor) {
        prefs.edit().putString(KEY_THEME_COLOR, color.name).apply()
        _themeColor.value = color
    }

    private fun getThemeColor(): ThemeColor {
        val colorName = prefs.getString(KEY_THEME_COLOR, ThemeColor.TEAL.name)
        return try {
            ThemeColor.valueOf(colorName ?: ThemeColor.TEAL.name)
        } catch (e: Exception) {
            ThemeColor.TEAL
        }
    }

    /**
     * Returns the current theme's primary accent color as an Android ARGB int.
     * Uses the same HSV derivation as Theme.kt so the notification matches the app UI.
     */
    fun getNotificationAccentArgb(): Int {
        val color = themeColor.value
        val style = themeStyle.value

        if (color == ThemeColor.SYSTEM) {
            return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                ContextCompat.getColor(context, android.R.color.system_accent1_300)
            } else {
                Color.parseColor("#006A60")
            }
        }
        if (style == ThemeStyle.MONOCHROME) {
            return Color.parseColor("#CCCCCC")
        }

        val seedArgb = (color.primaryColorHex or 0xFF000000L).toInt()
        val seedHsv = FloatArray(3)
        Color.colorToHSV(seedArgb, seedHsv)
        val seedH = seedHsv[0]
        val seedSat = seedHsv[1].coerceIn(0f, 1f)

        // Match the saturation adjustment in Theme.kt's deriveStyleParams primary
        val primS = when (style) {
            ThemeStyle.EXPRESSIVE -> minOf(seedSat * 1.25f, 1.0f)
            ThemeStyle.FIDELITY   -> minOf(seedSat, 0.95f)
            ThemeStyle.FRUIT_SALAD -> minOf(seedSat * 1.05f, 0.92f)
            ThemeStyle.NEUTRAL    -> minOf(seedSat * 0.22f, 0.22f)
            ThemeStyle.RAINBOW    -> minOf(seedSat * 1.3f, 1.0f)
            ThemeStyle.CONTENT    -> minOf(seedSat * 0.92f, 0.88f)
            else                  -> minOf(seedSat * 0.82f, 0.78f)
        }
        val primH = if (style == ThemeStyle.FRUIT_SALAD) {
            (seedH + 25f) % 360f
        } else {
            seedH
        }

        // V=0.84 matches dark-theme primary brightness in Theme.kt
        return Color.HSVToColor(floatArrayOf(primH, primS, 0.84f))
    }

    companion object {
        private const val PREFS_NAME = "netspeed_prefs"
        private const val KEY_NOTIFICATION_STYLE = "notification_style"
        private const val KEY_SPEED_DISPLAY_MODE = "speed_display_mode"
        private const val KEY_GLOBAL_SPEED_UNIT = "global_speed_unit"
        private const val KEY_IS_AMOLED = "is_amoled"
        private const val KEY_THEME_STYLE = "theme_style"
        private const val KEY_THEME_COLOR = "theme_color"
        
        @Volatile
        private var INSTANCE: PreferenceManager? = null
        
        fun getInstance(context: Context): PreferenceManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PreferenceManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
}

