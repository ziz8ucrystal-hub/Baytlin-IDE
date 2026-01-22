package baytline.io.FrontStage.Designs

import androidx.compose.ui.graphics.Color

/**
 * نظام الألوان لـ Baytline IDE (SBDP Style)
 * مرتبط بـ Themes و Effects و BackStage
 */
object BaytlineColors {
    
    // === الألوان الأساسية ===
    val PrimaryBlack = Color(0xFF121212)      // الخلفية الرئيسية
    val PrimaryWhite = Color(0xFFFFFFFF)      // النص الرئيسي
    val PrimaryYellow = Color(0xFFFFC107)     // اللون الأساسي
    
    // === ألوان الوضع الداكن ===
    object Dark {
        val Background = Color(0xFF121212)
        val Surface = Color(0xFF1E1E1E)
        val SurfaceVariant = Color(0xFF2D2D2D)
        val OnSurface = Color(0xFFFFFFFF)
        val OnSurfaceVariant = Color(0xFFB0B0B0)
        val Outline = Color(0xFF424242)
    }
    
    // === ألوان الوضع الفاتح ===
    object Light {
        val Background = Color(0xFFFFFFFF)
        val Surface = Color(0xFFF5F5F5)
        val SurfaceVariant = Color(0xFFE0E0E0)
        val OnSurface = Color(0xFF000000)
        val OnSurfaceVariant = Color(0xFF616161)
        val Outline = Color(0xFFE0E0E0)
    }
    
    // === ألوان الحالة ===
    object Status {
        val Success = Color(0xFF4CAF50)       // نجاح
        val Error = Color(0xFFF44336)         // خطأ
        val Warning = Color(0xFFFF9800)       // تحذير
        val Info = Color(0xFF2196F3)          // معلومات
        val Disabled = Color(0xFF9E9E9E)      // معطل
    }
    
    // === ألوان التدرجات ===
    object Gradients {
        val Sunset = listOf(
            Color(0xFFFF6B6B),
            Color(0xFFFFA726),
            Color(0xFFFFC107)
        )
        
        val Ocean = listOf(
            Color(0xFF2196F3),
            Color(0xFF03A9F4),
            Color(0xFF00BCD4)
        )
        
        val Forest = listOf(
            Color(0xFF4CAF50),
            Color(0xFF8BC34A),
            Color(0xFFCDDC39)
        )
        
        val Royal = listOf(
            Color(0xFF9C27B0),
            Color(0xFF673AB7),
            Color(0xFF3F51B5)
        )
    }
    
    // === ألوان التأثيرات ===
    object Effects {
        val BlurOverlay = Color(0x80000000)   // تغطية ضبابية
        val GlowEffect = Color(0x40FFC107)    // توهج أصفر
        val ShadowLight = Color(0x1A000000)    // ظل فاتح
        val ShadowDark = Color(0x33000000)     // ظل داكن
    }
    
    // === ألوان BackStage ===
    object BackStage {
        val Building = Color(0xFFFF9800)      # بناء
        val Libraries = Color(0xFF2196F3)     # مكتبات
        val Runners = Color(0xFF4CAF50)       # مشغلات
        val Debugger = Color(0xFFF44336)      # مصحح
    }
    
    // === دوال مساعدة ===
    
    /**
     * الحصول على لون بناء على النظام
     */
    @Composable
    fun dynamicColor(
        light: Color,
        dark: Color
    ): Color {
        val isDark = baytline.io.FrontStage.Designs.Themes(LocalContext.current)
            .getCurrentTheme() == baytline.io.FrontStage.Designs.Themes.ThemeMode.DARK
        
        return if (isDark) dark else light
    }
    
    /**
     * لون مع شفافية
     */
    fun Color.withAlpha(alpha: Float): Color {
        return this.copy(alpha = alpha)
    }
    
    /**
     * لون متدرج بناء على النسبة
     */
    fun gradientColor(
        progress: Float,
        colors: List<Color> = Gradients.Sunset
    ): Color {
        val segments = colors.size - 1
        val segment = (progress * segments).coerceIn(0f, segments.toFloat())
        val segmentIndex = segment.toInt()
        val segmentProgress = segment - segmentIndex
        
        return if (segmentIndex >= colors.size - 1) {
            colors.last()
        } else {
            lerp(
                colors[segmentIndex],
                colors[segmentIndex + 1],
                segmentProgress
            )
        }
    }
    
    private fun lerp(start: Color, end: Color, fraction: Float): Color {
        return Color(
            red = start.red + (end.red - start.red) * fraction,
            green = start.green + (end.green - start.green) * fraction,
            blue = start.blue + (end.blue - start.blue) * fraction,
            alpha = start.alpha + (end.alpha - start.alpha) * fraction
        )
    }
    
    /**
     * توليد لون عشوائي من الباليت
     */
    fun randomFromPalette(): Color {
        val palette = listOf(
            PrimaryYellow,
            Status.Success,
            Status.Info,
            Gradients.Royal[0],
            Gradients.Ocean[1]
        )
        return palette.random()
    }
}