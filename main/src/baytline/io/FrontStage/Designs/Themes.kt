package baytline.io.FrontStage.Designs

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * نظام الثيمات لـ Baytline IDE (SBDP Style)
 * مرتبط بـ Colors و Effects و BackStage
 */
class Themes(context: Context) {
    
    companion object {
        private const val PREFS_NAME = "baytline_themes"
        private const val KEY_THEME = "current_theme"
        private const val KEY_ACCENT = "accent_color"
        
        @Composable
        fun currentTheme(): ThemeMode {
            return Themes(LocalContext.current).getCurrentTheme()
        }
    }
    
    enum class ThemeMode {
        DARK,      // داكن
        LIGHT,     // فاتح
        AUTO,      // تلقائي
        CONTRAST   // عالي التباين
    }
    
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    
    var currentTheme by mutableStateOf(getCurrentTheme())
    var accentColor by mutableStateOf(getAccentColor())
    
    // === دوال الإدارة ===
    
    fun setTheme(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        currentTheme = mode
    }
    
    fun getCurrentTheme(): ThemeMode {
        val saved = prefs.getString(KEY_THEME, ThemeMode.DARK.name)
        return ThemeMode.valueOf(saved ?: ThemeMode.DARK.name)
    }
    
    fun setAccentColor(color: Int) {
        prefs.edit().putInt(KEY_ACCENT, color).apply()
        accentColor = Color(color)
    }
    
    fun getAccentColor(): Color {
        val saved = prefs.getInt(KEY_ACCENT, BaytlineColors.PrimaryYellow.toArgb())
        return Color(saved)
    }
    
    // === أنظمة الألوان ===
    
    @Composable
    fun getColorScheme(): androidx.compose.material3.ColorScheme {
        return when (getEffectiveTheme()) {
            ThemeMode.DARK, ThemeMode.AUTO -> darkColorScheme()
            ThemeMode.LIGHT -> lightColorScheme()
            ThemeMode.CONTRAST -> highContrastColorScheme()
        }
    }
    
    @Composable
    fun getEffectiveTheme(): ThemeMode {
        return when (currentTheme) {
            ThemeMode.AUTO -> if (isSystemInDarkTheme()) ThemeMode.DARK else ThemeMode.LIGHT
            else -> currentTheme
        }
    }
    
    private fun darkColorScheme() = darkColorScheme(
        primary = accentColor,
        secondary = BaytlineColors.Gradients.Ocean[1],
        tertiary = BaytlineColors.Gradients.Royal[0],
        background = BaytlineColors.Dark.Background,
        surface = BaytlineColors.Dark.Surface,
        surfaceVariant = BaytlineColors.Dark.SurfaceVariant,
        onBackground = BaytlineColors.Dark.OnSurface,
        onSurface = BaytlineColors.Dark.OnSurface,
        onSurfaceVariant = BaytlineColors.Dark.OnSurfaceVariant,
        outline = BaytlineColors.Dark.Outline
    )
    
    private fun lightColorScheme() = lightColorScheme(
        primary = accentColor,
        secondary = BaytlineColors.Gradients.Ocean[1],
        tertiary = BaytlineColors.Gradients.Royal[0],
        background = BaytlineColors.Light.Background,
        surface = BaytlineColors.Light.Surface,
        surfaceVariant = BaytlineColors.Light.SurfaceVariant,
        onBackground = BaytlineColors.Light.OnSurface,
        onSurface = BaytlineColors.Light.OnSurface,
        onSurfaceVariant = BaytlineColors.Light.OnSurfaceVariant,
        outline = BaytlineColors.Light.Outline
    )
    
    private fun highContrastColorScheme() = lightColorScheme(
        primary = Color.Black,
        secondary = Color.White,
        tertiary = Color(0xFFFF0000),
        background = Color.White,
        surface = Color.White,
        onBackground = Color.Black,
        onSurface = Color.Black,
        outline = Color.Black
    )
    
    // === دوال المساعدة ===
    
    @Composable
    fun isDarkTheme(): Boolean {
        return getEffectiveTheme() == ThemeMode.DARK
    }
    
    fun getThemeName(): String {
        return when (currentTheme) {
            ThemeMode.DARK -> "داكن"
            ThemeMode.LIGHT -> "فاتح"
            ThemeMode.AUTO -> "تلقائي"
            ThemeMode.CONTRAST -> "عالية التباين"
        }
    }
    
    // === Composable Themes ===
    
    @Composable
    fun BaytlineTheme(
        content: @Composable () -> Unit
    ) {
        val colorScheme = getColorScheme()
        
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography.getTypography(),
            shapes = androidx.compose.material3.Shapes(
                extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
                small = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                medium = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                large = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
            )
        ) {
            content()
        }
    }
    
    // === التحكم في الثيمات الديناميكية ===
    
    fun cycleTheme() {
        val nextTheme = when (currentTheme) {
            ThemeMode.DARK -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.AUTO
            ThemeMode.AUTO -> ThemeMode.CONTRAST
            ThemeMode.CONTRAST -> ThemeMode.DARK
        }
        setTheme(nextTheme)
    }
    
    fun toggleDarkLight() {
        setTheme(if (currentTheme == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK)
    }
}