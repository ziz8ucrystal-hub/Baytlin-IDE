package baytline.io.FrontStage.Animations.ReturnAnimation

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import baytline.io.FrontStage.Effects.SoundEffect.SoundPlayer
import baytline.io.FrontStage.Effects.VibringEffect.VibrationController
import kotlinx.coroutines.delay

/**
 * أنيميشن الرجوع للشاشة السابقة (SBDP Style)
 * مرتبط بـ Navigation و Effects
 */
object FromButton {
    
    // === إعدادات الأنيميشن ===
    data class ReturnAnimationConfig(
        val duration: Int = 300,
        val shrinkToScale: Float = 0.8f,
        val slideTo: SlideDirection = SlideDirection.BOTTOM,
        val fadeOut: Boolean = true,
        val enableSpringEffect: Boolean = true
    )
    
    enum class SlideDirection {
        TOP, BOTTOM, LEFT, RIGHT, CENTER
    }
    
    // === حالة الأنيميشن ===
    @Composable
    fun rememberReturnAnimationState(
        config: ReturnAnimationConfig = ReturnAnimationConfig()
    ): ReturnAnimationState {
        return remember { ReturnAnimationState(config) }
    }
    
    class ReturnAnimationState(
        private val config: ReturnAnimationConfig
    ) {
        var progress by mutableStateOf(1f) // تبدأ مفتوحة
        var isReturning by mutableStateOf(false)
        var targetBounds: Rect? = null
        
        suspend fun animateReturn(toBounds: Rect? = null) {
            if (isReturning) return
            
            targetBounds = toBounds
            isReturning = true
            progress = 1f
            
            val steps = 20
            val stepDuration = config.duration / steps.toLong()
            
            repeat(steps) {
                progress = 1f - ((it + 1) / steps.toFloat())
                delay(stepDuration)
            }
            
            progress = 0f
            isReturning = false
        }
        
        fun getCurrentTransform(
            containerSize: androidx.compose.ui.geometry.Size
        ): ReturnTransform {
            if (targetBounds == null || progress == 1f) {
                return ReturnTransform(
                    scale = 1f,
                    alpha = 1f,
                    offsetX = 0f,
                    offsetY = 0f
                )
            }
            
            val bounds = targetBounds!!
            val currentX = containerSize.width / 2
            val currentY = containerSize.height / 2
            val targetX = bounds.center.x
            val targetY = bounds.center.y
            
            // حساب الإزاحة بناء على اتجاه الانزلاق
            val (offsetX, offsetY) = when (config.slideTo) {
                SlideDirection.TOP -> Pair(0f, -containerSize.height * (1 - progress))
                SlideDirection.BOTTOM -> Pair(0f, containerSize.height * (1 - progress))
                SlideDirection.LEFT -> Pair(-containerSize.width * (1 - progress), 0f)
                SlideDirection.RIGHT -> Pair(containerSize.width * (1 - progress), 0f)
                SlideDirection.CENTER -> {
                    Pair(
                        targetX - currentX * progress,
                        targetY - currentY * progress
                    )
                }
            }
            
            // حساب التصغير
            val scale = 1f - ((1f - config.shrinkToScale) * (1 - progress))
            
            // حساب الشفافية
            val alpha = if (config.fadeOut) progress else 1f
            
            // تأثير الزنبرك (ترتد)
            val springEffect = if (config.enableSpringEffect && progress < 0.3f) {
                sin(progress * 10f) * 0.05f
            } else {
                0f
            }
            
            return ReturnTransform(
                scale = scale + springEffect,
                alpha = alpha,
                offsetX = offsetX,
                offsetY = offsetY,
                transformOrigin = TransformOrigin(
                    pivotFractionX = targetX / containerSize.width,
                    pivotFractionY = targetY / containerSize.height
                )
            )
        }
    }
    
    data class ReturnTransform(
        val scale: Float,
        val alpha: Float,
        val offsetX: Float,
        val offsetY: Float,
        val transformOrigin: TransformOrigin = TransformOrigin.Center
    )
    
    // === أنيميشن رجوع الشاشة ===
    @Composable
    fun ScreenReturnAnimation(
        isReturning: Boolean,
        toButtonId: String? = null,
        config: ReturnAnimationConfig = ReturnAnimationConfig(),
        onAnimationComplete: () -> Unit = {},
        content: @Composable () -> Unit
    ) {
        val returnState = rememberReturnAnimationState(config)
        val context = LocalContext.current
        
        LaunchedEffect(isReturning) {
            if (isReturning) {
                // تشغيل المؤثرات (SBDP Link)
                val soundPlayer = SoundPlayer.getInstance(context)
                val vibrationController = VibrationController.getInstance(context)
                
                soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                vibrationController.vibrate(VibrationController.VibrationPattern.CLICK)
                
                // بدء أنيميشن الرجوع
                returnState.animateReturn()
                onAnimationComplete()
            } else {
                returnState.progress = 1f
            }
        }
        
        if (!isReturning || returnState.isReturning) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val transform = returnState.getCurrentTransform(size.toSize())
                        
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
    
    // === أنيميشن رجوع متكامل مع Navigation ===
    @Composable
    fun NavigationReturnAnimation(
        navController: androidx.navigation.NavController,
        currentDestination: String,
        config: ReturnAnimationConfig = ReturnAnimationConfig(),
        content: @Composable () -> Unit
    ) {
        var isReturning by remember { mutableStateOf(false) }
        
        // الاستماع لأحداث التنقل
        LaunchedEffect(navController) {
            snapshotFlow { navController.currentBackStackEntry }
                .collect { backStackEntry ->
                    if (backStackEntry?.destination?.route != currentDestination) {
                        isReturning = true
                    }
                }
        }
        
        ScreenReturnAnimation(
            isReturning = isReturning,
            config = config,
            onAnimationComplete = {
                isReturning = false
            }
        ) {
            content()
        }
    }
    
    // === أنيميشن رجوع مع تأثير خاص ===
    @Composable
    fun SpecialReturnAnimation(
        onReturn: () -> Unit,
        content: @Composable () -> Unit
    ) {
        var isReturning by remember { mutableStateOf(false) }
        val infiniteTransition = rememberInfiniteTransition()
        
        // تأثير التذبذب أثناء الرجوع
        val bounce by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = keyframes {
                    durationMillis = 1000
                    0.0f at 0
                    0.5f at 250
                    1.0f at 500
                    0.5f at 750
                    0.0f at 1000
                }
            )
        )
        
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (isReturning) {
                        // تأثير الارتداد
                        translationY = bounce * 10f
                        rotationZ = bounce * 5f
                    }
                }
                .clickable {
                    isReturning = true
                    LaunchedEffect(Unit) {
                        delay(300)
                        onReturn()
                        isReturning = false
                    }
                }
        ) {
            content()
        }
    }
}