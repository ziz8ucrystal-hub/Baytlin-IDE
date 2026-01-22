package baytline.io.FrontStage.Animations.OpenAnimation

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import baytline.io.FrontStage.Effects.BlurEffect.BlurManager
import baytline.io.FrontStage.Effects.SoundEffect.SoundPlayer
import baytline.io.FrontStage.Effects.VibringEffect.VibrationController
import kotlinx.coroutines.delay

/**
 * أنيميشن الفتح من الزر (SBDP Style)
 * للانتقال بين الشاشات
 */
object FromButton {
    
    // === إعدادات الأنيميشن ===
    data class OpenAnimationConfig(
        val duration: Int = 400,
        val startScale: Float = 0.8f,
        val endScale: Float = 1f,
        val fadeIn: Boolean = true,
        val slideFrom: SlideDirection = SlideDirection.BOTTOM,
        val enableEffects: Boolean = true
    )
    
    enum class SlideDirection {
        TOP, BOTTOM, LEFT, RIGHT, CENTER
    }
    
    // === حالة الأنيميشن ===
    @Composable
    fun rememberOpenAnimationState(
        config: OpenAnimationConfig = OpenAnimationConfig()
    ): OpenAnimationState {
        return remember { OpenAnimationState(config) }
    }
    
    class OpenAnimationState(
        private val config: OpenAnimationConfig
    ) {
        var progress by mutableStateOf(0f)
        var isAnimating by mutableStateOf(false)
        var buttonBounds: Rect? = null
        
        suspend fun animateOpen(fromBounds: Rect? = null) {
            if (isAnimating) return
            
            buttonBounds = fromBounds
            isAnimating = true
            progress = 0f
            
            val steps = 20
            val stepDuration = config.duration / steps.toLong()
            
            repeat(steps) {
                progress = (it + 1) / steps.toFloat()
                delay(stepDuration)
            }
            
            progress = 1f
            delay(100)
            isAnimating = false
        }
        
        fun getCurrentTransform(
            containerSize: Size
        ): OpenTransform {
            if (buttonBounds == null || progress == 0f) {
                return OpenTransform(
                    scale = config.startScale,
                    alpha = if (config.fadeIn) 0f else 1f,
                    offsetX = 0f,
                    offsetY = 0f,
                    transformOrigin = TransformOrigin.Center
                )
            }
            
            val bounds = buttonBounds!!
            val startX = bounds.center.x
            val startY = bounds.center.y
            val endX = containerSize.width / 2
            val endY = containerSize.height / 2
            
            // حساب الإزاحة بناء على اتجاه الانزلاق
            val (offsetX, offsetY) = when (config.slideFrom) {
                SlideDirection.TOP -> Pair(0f, -containerSize.height * (1 - progress))
                SlideDirection.BOTTOM -> Pair(0f, containerSize.height * (1 - progress))
                SlideDirection.LEFT -> Pair(-containerSize.width * (1 - progress), 0f)
                SlideDirection.RIGHT -> Pair(containerSize.width * (1 - progress), 0f)
                SlideDirection.CENTER -> {
                    val currentX = startX + (endX - startX) * progress
                    val currentY = startY + (endY - startY) * progress
                    Pair(currentX - endX, currentY - endY)
                }
            }
            
            // حساب التكبير
            val scale = config.startScale + (config.endScale - config.startScale) * progress
            
            // حساب الشفافية
            val alpha = if (config.fadeIn) progress else 1f
            
            // نقطة التحول الأصلية (من مركز الزر)
            val transformOrigin = TransformOrigin(
                pivotFractionX = startX / containerSize.width,
                pivotFractionY = startY / containerSize.height
            )
            
            return OpenTransform(
                scale = scale,
                alpha = alpha,
                offsetX = offsetX,
                offsetY = offsetY,
                transformOrigin = transformOrigin
            )
        }
    }
    
    data class OpenTransform(
        val scale: Float,
        val alpha: Float,
        val offsetX: Float,
        val offsetY: Float,
        val transformOrigin: TransformOrigin
    )
    
    // === أنيميشن فتح الشاشة ===
    @Composable
    fun ScreenOpenAnimation(
        isOpen: Boolean,
        fromButtonId: String? = null,
        config: OpenAnimationConfig = OpenAnimationConfig(),
        onAnimationComplete: () -> Unit = {},
        content: @Composable () -> Unit
    ) {
        val openState = rememberOpenAnimationState(config)
        val context = LocalContext.current
        
        LaunchedEffect(isOpen) {
            if (isOpen) {
                // تشغيل المؤثرات قبل البدء (SBDP Link)
                if (config.enableEffects) {
                    val soundPlayer = SoundPlayer.getInstance(context)
                    val vibrationController = VibrationController.getInstance(context)
                    val blurManager = BlurManager
                    
                    soundPlayer.playSound(SoundPlayer.SoundType.OPEN)
                    vibrationController.vibrate(VibrationController.VibrationPattern.NOTIFICATION)
                    
                    // تأثير الضبابية
                    blurManager.applyBlurToView(LocalView.current)
                }
                
                // بدء الأنيميشن
                openState.animateOpen()
                onAnimationComplete()
            } else {
                openState.progress = 0f
            }
        }
        
        if (isOpen || openState.isAnimating) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val transform = openState.getCurrentTransform(size.toSize())
                        
                        scaleX = transform.scale
                        scaleY = transform.scale
                        alpha = transform.alpha
                        translationX = transform.offsetX
                        translationY = transform.offsetY
                        transformOrigin = transform.transformOrigin
                    }
            ) {
                content()
            }
        }
    }
    
    // === أنيميشن فتح الحوار ===
    @Composable
    fun DialogOpenAnimation(
        visible: Boolean,
        config: OpenAnimationConfig = OpenAnimationConfig(
            startScale = 0.9f,
            slideFrom = SlideDirection.BOTTOM,
            fadeIn = true
        ),
        onDismiss: () -> Unit = {},
        content: @Composable () -> Unit
    ) {
        var containerSize by remember { mutableStateOf(IntSize.Zero) }
        
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(config.duration)) +
                   scaleIn(
                       animationSpec = tween(config.duration),
                       initialScale = config.startScale
                   ) +
                   slideInVertically(
                       animationSpec = tween(config.duration),
                       initialOffsetY = { fullHeight -> fullHeight / 10 }
                   ),
            exit = fadeOut(animationSpec = tween(config.duration / 2)) +
                   scaleOut(
                       animationSpec = tween(config.duration / 2),
                       targetScale = config.startScale
                   ) +
                   slideOutVertically(
                       animationSpec = tween(config.duration / 2),
                       targetOffsetY = { fullHeight -> fullHeight / 10 }
                   )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { coordinates ->
                        containerSize = coordinates.size
                    }
            ) {
                content()
            }
            
            // تشغيل المؤثرات عند الظهور (SBDP Link)
            if (visible) {
                LaunchedEffect(Unit) {
                    val soundPlayer = SoundPlayer.getInstance(LocalContext.current)
                    soundPlayer.playSound(SoundPlayer.SoundType.NOTIFICATION)
                    
                    delay(config.duration.toLong())
                    onDismiss()
                }
            }
        }
    }
    
    // === أنيميشن فتح القائمة ===
    @Composable
    fun MenuOpenAnimation(
        expanded: Boolean,
        anchorBounds: Rect?,
        content: @Composable () -> Unit
    ) {
        val config = OpenAnimationConfig(
            duration = 300,
            startScale = 0.95f,
            slideFrom = SlideDirection.TOP,
            fadeIn = true
        )
        
        ScreenOpenAnimation(
            isOpen = expanded,
            config = config
        ) {
            content()
        }
    }
}