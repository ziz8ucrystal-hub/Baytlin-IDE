package baytline.io.FrontStage.Designs.Icons

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * مدير الأيقونات لـ Baytline IDE (SBDP Style)
 * مرتبط بـ Colors و Themes و Components
 */
object IconManager {
    
    // === أنواع الأيقونات ===
    enum class IconType {
        // النظام
        HOME, SETTINGS, BACK, CLOSE, MENU,
        
        // المكتبات
        LIBRARY, DOWNLOAD, UPLOAD, FOLDER,
        
        // البرمجة
        CODE, PLAY, DEBUG, BUILD, RUN,
        
        // التنسيق
        FORMAT, MINIFY, BEAUTIFY,
        
        // الواجهة
        EDITOR, PREVIEW, TERMINAL,
        
        // الحالة
        SUCCESS, ERROR, WARNING, INFO,
        
        // الأدوات
        SEARCH, FILTER, SORT, REFRESH
    }
    
    // === تكوين الأيقونة ===
    data class IconConfig(
        val size: Dp = 24.dp,
        val tint: Color = Color.Unspecified,
        val enabled: Boolean = true
    )
    
    // === Composable للأيقونات ===
    
    @Composable
    fun BaytlineIcon(
        type: IconType,
        config: IconConfig = IconConfig(),
        modifier: Modifier = Modifier
    ) {
        val iconVector = rememberIconVector(type)
        val tint = if (config.enabled) config.tint else config.tint.copy(alpha = 0.38f)
        
        Image(
            imageVector = iconVector,
            contentDescription = getIconDescription(type),
            modifier = modifier.size(config.size),
            colorFilter = if (tint != Color.Unspecified) {
                ColorFilter.tint(tint)
            } else {
                null
            }
        )
    }
    
    @Composable
    fun rememberIconVector(type: IconType): ImageVector {
        return when (type) {
            IconType.HOME -> homeIcon()
            IconType.SETTINGS -> settingsIcon()
            IconType.CODE -> codeIcon()
            IconType.PLAY -> playIcon()
            IconType.DEBUG -> debugIcon()
            IconType.BUILD -> buildIcon()
            IconType.LIBRARY -> libraryIcon()
            IconType.DOWNLOAD -> downloadIcon()
            IconType.FORMAT -> formatIcon()
            IconType.PREVIEW -> previewIcon()
            IconType.SUCCESS -> successIcon()
            IconType.ERROR -> errorIcon()
            IconType.WARNING -> warningIcon()
            IconType.INFO -> infoIcon()
            IconType.SEARCH -> searchIcon()
            // ... باقي الأيقونات
            else -> defaultIcon()
        }
    }
    
    private fun getIconDescription(type: IconType): String {
        return when (type) {
            IconType.HOME -> "الرئيسية"
            IconType.SETTINGS -> "الإعدادات"
            IconType.CODE -> "الكود"
            IconType.PLAY -> "تشغيل"
            IconType.DEBUG -> "تصحيح"
            IconType.BUILD -> "بناء"
            IconType.LIBRARY -> "مكتبة"
            IconType.DOWNLOAD -> "تحميل"
            IconType.FORMAT -> "تنسيق"
            IconType.PREVIEW -> "معاينة"
            IconType.SUCCESS -> "نجاح"
            IconType.ERROR -> "خطأ"
            IconType.WARNING -> "تحذير"
            IconType.INFO -> "معلومات"
            IconType.SEARCH -> "بحث"
            else -> "أيقونة"
        }
    }
    
    // === توليد الأيقونات برمجياً ===
    
    @Composable
    private fun homeIcon(): ImageVector {
        return ImageVector.Builder(
            name = "home",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fillAlpha = 1f,
                strokeAlpha = 1f,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 9f)
                lineTo(12f, 2f)
                lineTo(21f, 9f)
                verticalLineTo(20f)
                curveTo(21f, 20.2652f, 20.8946f, 20.5196f, 20.7071f, 20.7071f)
                curveTo(20.5196f, 20.8946f, 20.2652f, 21f, 20f, 21f)
                horizontalLineTo(16f)
                curveTo(15.7348f, 21f, 15.4804f, 20.8946f, 15.2929f, 20.7071f)
                curveTo(15.1054f, 20.5196f, 15f, 20.2652f, 15f, 20f)
                verticalLineTo(14f)
                curveTo(15f, 13.7348f, 14.8946f, 13.4804f, 14.7071f, 13.2929f)
                curveTo(14.5196f, 13.1054f, 14.2652f, 13f, 14f, 13f)
                horizontalLineTo(10f)
                curveTo(9.73478f, 13f, 9.48043f, 13.1054f, 9.29289f, 13.2929f)
                curveTo(9.10536f, 13.5196f, 9f, 13.7348f, 9f, 14f)
                verticalLineTo(20f)
                curveTo(9f, 20.2652f, 8.89464f, 20.5196f, 8.70711f, 20.7071f)
                curveTo(8.51957f, 20.8946f, 8.26522f, 21f, 8f, 21f)
                horizontalLineTo(4f)
                curveTo(3.73478f, 21f, 3.48043f, 20.8946f, 3.29289f, 20.7071f)
                curveTo(3.10536f, 20.5196f, 3f, 20.2652f, 3f, 20f)
                verticalLineTo(9f)
                close()
            }
        }.build()
    }
    
    @Composable
    private fun codeIcon(): ImageVector {
        return ImageVector.Builder(
            name = "code",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fillAlpha = 1f,
                strokeAlpha = 1f,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 18f)
                lineTo(22f, 12f)
                lineTo(16f, 6f)
                moveTo(8f, 6f)
                lineTo(2f, 12f)
                lineTo(8f, 18f)
            }
        }.build()
    }
    
    @Composable
    private fun libraryIcon(): ImageVector {
        return ImageVector.Builder(
            name = "library",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fillAlpha = 1f,
                strokeAlpha = 1f,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 19.5f)
                verticalLineTo(4.5f)
                curveTo(4f, 3.94772f, 4.44772f, 3.5f, 5f, 3.5f)
                horizontalLineTo(9f)
                curveTo(9.55228f, 3.5f, 10f, 3.94772f, 10f, 4.5f)
                verticalLineTo(19.5f)
                curveTo(10f, 20.0523f, 9.55228f, 20.5f, 9f, 20.5f)
                horizontalLineTo(5f)
                curveTo(4.44772f, 20.5f, 4f, 20.0523f, 4f, 19.5f)
                close()
                moveTo(14f, 19.5f)
                verticalLineTo(4.5f)
                curveTo(14f, 3.94772f, 14.4477f, 3.5f, 15f, 3.5f)
                horizontalLineTo(19f)
                curveTo(19.5523f, 3.5f, 20f, 3.94772f, 20f, 4.5f)
                verticalLineTo(19.5f)
                curveTo(20f, 20.0523f, 19.5523f, 20.5f, 19f, 20.5f)
                horizontalLineTo(15f)
                curveTo(14.4477f, 20.5f, 14f, 20.0523f, 14f, 19.5f)
                close()
            }
        }.build()
    }
    
    @Composable
    private fun defaultIcon(): ImageVector {
        return ImageVector.Builder(
            name = "default",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                fillAlpha = 1f,
                strokeAlpha = 1f,
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f)
                lineTo(2f, 7f)
                lineTo(12f, 12f)
                lineTo(22f, 7f)
                lineTo(12f, 2f)
                close()
                moveTo(2f, 17f)
                lineTo(12f, 22f)
                lineTo(22f, 17f)
                moveTo(2f, 12f)
                lineTo(12f, 17f)
                lineTo(22f, 12f)
            }
        }.build()
    }
    
    // === أيقونات BackStage ===
    
    @Composable
    fun BackStageIcon(
        component: BackStageComponent,
        config: IconConfig = IconConfig()
    ) {
        val iconType = when (component) {
            BackStageComponent.BUILDING -> IconType.BUILD
            BackStageComponent.LIBRARIES -> IconType.LIBRARY
            BackStageComponent.RUNNERS -> IconType.PLAY
            BackStageComponent.DEBUGGER -> IconType.DEBUG
        }
        
        BaytlineIcon(iconType, config)
    }
    
    enum class BackStageComponent {
        BUILDING, LIBRARIES, RUNNERS, DEBUGGER
    }
    
    // === أيقونات Effects ===
    
    @Composable
    fun EffectsIcon(
        effect: EffectsType,
        config: IconConfig = IconConfig()
    ) {
        val iconType = when (effect) {
            EffectsType.SOUND -> IconType.PLAY
            EffectsType.VIBRATION -> IconType.WARNING
            EffectsType.BLUR -> IconType.FORMAT
        }
        
        BaytlineIcon(iconType, config)
    }
    
    enum class EffectsType {
        SOUND, VIBRATION, BLUR
    }
}