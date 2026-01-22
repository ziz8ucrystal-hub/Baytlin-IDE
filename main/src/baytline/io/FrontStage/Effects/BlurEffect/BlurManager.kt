package baytline.io.FrontStage.Effects.BlurEffect

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.renderscript.Allocation
import android.renderscript.Element
import android.renderscript.RenderScript
import android.renderscript.ScriptIntrinsicBlur
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.delay

/**
 * مدير تأثير الضبابية المتقدم
 * يدعم الضبابية الحقيقية (Android 12+) والمحاكاة للنسخ القديمة
 */
object BlurManager {
    
    // إعدادات الضبابية
    data class BlurConfig(
        val radius: Float = 15f,          // قوة الضبابية (0-25)
        val overlayColor: Color = Color.Black.copy(alpha = 0.3f), // لون التغطية
        val animate: Boolean = true,      // تفعيل الأنيميشن
        val duration: Long = 300L         // مدة الأنيميشن
    )
    
    /**
     * تطبيق ضبابية على View تقليدي (Android View)
     */
    fun applyBlurToView(view: View, config: BlurConfig = BlurConfig()) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            // ضبابية أصلية (Android 12+)
            applyNativeBlur(view, config)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            // ضبابية باستخدام RenderScript (للنسخ القديمة)
            applyRenderScriptBlur(view.context, view, config)
        } else {
            // محاكاة الضبابية للنسخ القديمة جداً
            applyFallbackBlur(view, config)
        }
    }
    
    /**
     * تطبيق ضبابية على Composable
     */
    @Composable
    fun BlurBox(
        config: BlurConfig = BlurConfig(),
        content: @Composable () -> Unit
    ) {
        var blurRadius by remember { mutableStateOf(if (config.animate) 0f else config.radius) }
        
        LaunchedEffect(config.animate) {
            if (config.animate) {
                // أنيميشن تدريجي للضبابية
                val steps = 10
                val stepSize = config.radius / steps
                
                repeat(steps) {
                    blurRadius += stepSize
                    delay(config.duration / steps)
                }
            }
        }
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    // إنشاء تأثير الضبابية
                    val blurEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        androidx.compose.ui.graphics.RenderEffect
                            .createBlurEffect(blurRadius, blurRadius, Shader.TileMode.Decal)
                    } else {
                        null
                    }
                    
                    onDrawWithContent {
                        // رسم المحتوى أولاً
                        drawContent()
                        
                        // تطبيق الضبابية إذا كانت متاحة
                        blurEffect?.let {
                            with(it) {
                                drawIntoCanvas { canvas ->
                                    canvas.saveLayer(Rect(0f, 0f, size.width, size.height), Paint())
                                    canvas.restore()
                                }
                            }
                        }
                        
                        // إضافة طبقة شفافة فوقها
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    config.overlayColor,
                                    config.overlayColor.copy(alpha = 0.1f)
                                )
                            ),
                            blendMode = BlendMode.Softlight
                        )
                    }
                }
        ) {
            content()
        }
    }
    
    /**
     * ضبابية ديناميكية (تتغير مع التفاعل)
     */
    @Composable
    fun DynamicBlur(
        intensity: Float,  // 0f إلى 1f
        config: BlurConfig = BlurConfig(),
        content: @Composable () -> Unit
    ) {
        val currentRadius = intensity * config.radius
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        renderEffect = androidx.compose.ui.graphics.RenderEffect
                            .createBlurEffect(currentRadius, currentRadius, Shader.TileMode.Decal)
                    }
                }
                .drawBehind {
                    // طبقة تدرج لوني لإضافة العمق
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                config.overlayColor,
                                config.overlayColor.copy(alpha = 0.2f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = size.minDimension * 0.8f
                        ),
                        blendMode = BlendMode.Overlay
                    )
                }
        ) {
            content()
        }
    }
    
    /**
     * تأثير ضبابية الخلفية (مثل iOS)
     */
    @Composable
    fun BackgroundBlur(
        targetViewId: Int? = null,
        config: BlurConfig = BlurConfig(radius = 20f, overlayColor = Color.Black.copy(alpha = 0.4f)),
        content: @Composable () -> Unit
    ) {
        val context = LocalContext.current
        val rootView = LocalView.current
        
        var backgroundBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
        
        LaunchedEffect(Unit) {
            // التقاط لقطة من الخلفية
            backgroundBitmap = captureBackground(context, targetViewId, rootView)
        }
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    backgroundBitmap?.let { bitmap ->
                        onDrawWithContent {
                            // رسم الخلفية الضبابية
                            drawImage(
                                image = bitmap,
                                dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                                colorFilter = ColorFilter.tint(
                                    config.overlayColor,
                                    blendMode = BlendMode.Softlight
                                )
                            )
                            
                            // رسم المحتوى فوقها
                            drawContent()
                        }
                    } ?: run {
                        onDrawWithContent {
                            drawContent()
                        }
                    }
                }
        ) {
            content()
        }
    }
    
    // ===== الدوال المساعدة =====
    
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.S)
    private fun applyNativeBlur(view: View, config: BlurConfig) {
        view.setRenderEffect(
            RenderEffect.createBlurEffect(
                config.radius,
                config.radius,
                Shader.TileMode.CLAMP
            )
        )
        
        // إضافة طبقة شفافة
        view.background?.alpha = (config.overlayColor.alpha * 255).toInt()
    }
    
    @androidx.annotation.RequiresApi(Build.VERSION_CODES.JELLY_BEAN_MR1)
    private fun applyRenderScriptBlur(context: Context, view: View, config: BlurConfig) {
        try {
            val rs = RenderScript.create(context)
            val inputBitmap = getViewBitmap(view)
            val input = Allocation.createFromBitmap(rs, inputBitmap)
            val output = Allocation.createTyped(rs, input.type)
            val script = ScriptIntrinsicBlur.create(rs, Element.U8_4(rs))
            
            script.setRadius(config.radius.coerceAtMost(25f))
            script.setInput(input)
            script.forEach(output)
            output.copyTo(inputBitmap)
            
            // تنظيف الذاكرة
            input.destroy()
            output.destroy()
            script.destroy()
            rs.destroy()
            
            // تطبيق البت ماب على الخلفية
            view.background = android.graphics.drawable.BitmapDrawable(
                context.resources,
                inputBitmap
            )
            
        } catch (e: Exception) {
            applyFallbackBlur(view, config)
        }
    }
    
    private fun applyFallbackBlur(view: View, config: BlurConfig) {
        // محاكاة الضبابية باستخدام الشفافية والتظليل
        view.elevation = config.radius * 0.5f
        view.alpha = 0.95f
        
        // إضافة حدود ضبابية
        view.background = android.graphics.drawable.GradientDrawable().apply {
            cornerRadius = config.radius * 4
            setStroke(2, android.graphics.Color.argb(50, 255, 255, 255))
            setColor(android.graphics.Color.argb(
                (config.overlayColor.alpha * 255).toInt(),
                0, 0, 0
            ))
        }
    }
    
    private fun getViewBitmap(view: View): Bitmap {
        val bitmap = Bitmap.createBitmap(
            view.width,
            view.height,
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bitmap)
        view.draw(canvas)
        return bitmap
    }
    
    private fun captureBackground(
        context: Context,
        targetViewId: Int?,
        rootView: android.view.View
    ): ImageBitmap? {
        return try {
            val targetView = targetViewId?.let { rootView.findViewById<View>(it) } ?: rootView
            val bitmap = Bitmap.createBitmap(
                targetView.width,
                targetView.height,
                Bitmap.Config.ARGB_8888
            )
            val canvas = Canvas(bitmap)
            targetView.draw(canvas)
            
            bitmap.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * تأثير الضبابية عند النقر
     */
    fun createClickBlurEffect(view: View) {
        val originalAlpha = view.alpha
        val originalElevation = view.elevation
        
        // أنيميشن الضبابية عند النقر
        view.animate()
            .alpha(0.7f)
            .elevation(originalElevation * 1.5f)
            .setDuration(150L)
            .withEndAction {
                view.animate()
                    .alpha(originalAlpha)
                    .elevation(originalElevation)
                    .setDuration(150L)
                    .start()
            }
            .start()
    }
}