package baytline.io.FrontStage.Animations.ClickAnimation

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import baytline.io.FrontStage.Effects.BlurEffect.BlurManager
import baytline.io.FrontStage.Effects.SoundEffect.SoundPlayer
import baytline.io.FrontStage.Effects.VibringEffect.VibrationController
import kotlinx.coroutines.delay
import kotlin.math.atan2

/**
 * أنيميشن التدحرج الديناميكي (SBDP Style)
 * للعناصر المتحركة مع اللمس
 */
object DynamicRollAnim {
    
    // === حالة الأنيميشن ===
    data class RollState(
        val rotation: Float = 0f,
        val scale: Float = 1f,
        val offset: Offset = Offset.Zero,
        val isRolling: Boolean = false
    )
    
    // === إعدادات الأنيميشن ===
    data class RollConfig(
        val maxRotation: Float = 15f,
        val maxScale: Float = 1.1f,
        val rollBackDuration: Int = 500,
        val sensitivity: Float = 0.5f,
        val enableBlurEffect: Boolean = true
    )
    
    // === حالة الأنيميشن القابلة للتذكر ===
    @Composable
    fun rememberRollAnimation(
        config: RollConfig = RollConfig()
    ): RollAnimation {
        return remember { RollAnimation(config) }
    }
    
    class RollAnimation(
        private val config: RollConfig
    ) {
        var state by mutableStateOf(RollState())
        private var touchStart: Offset? = null
        
        fun onTouchStart(position: Offset) {
            touchStart = position
            state = state.copy(isRolling = true)
        }
        
        fun onTouchMove(currentPosition: Offset) {
            val start = touchStart ?: return
            
            val delta = currentPosition - start
            val distance = delta.getDistance()
            
            // حساب الدوران بناء على اتجاه السحب
            val angle = atan2(delta.y, delta.x)
            val rotation = (angle * 180f / Math.PI.toFloat()) * config.sensitivity
            
            // حساب التكبير بناء على المسافة
            val scale = 1f + (distance * 0.001f * config.sensitivity)
            
            state = state.copy(
                rotation = rotation.coerceIn(-config.maxRotation, config.maxRotation),
                scale = scale.coerceIn(1f, config.maxScale),
                offset = delta * 0.3f
            )
        }
        
        suspend fun onTouchEnd() {
            // أنيميشن العودة للنقطة الأصلية
            animateFloatTo(
                startValue = state.rotation,
                targetValue = 0f,
                duration = config.rollBackDuration
            ) { value ->
                state = state.copy(rotation = value)
            }
            
            animateFloatTo(
                startValue = state.scale,
                targetValue = 1f,
                duration = config.rollBackDuration
            ) { value ->
                state = state.copy(scale = value)
            }
            
            animateOffsetTo(
                startValue = state.offset,
                targetValue = Offset.Zero,
                duration = config.rollBackDuration
            ) { value ->
                state = state.copy(offset = value)
            }
            
            delay(config.rollBackDuration.toLong())
            state = state.copy(isRolling = false)
            touchStart = null
        }
        
        private suspend fun animateFloatTo(
            startValue: Float,
            targetValue: Float,
            duration: Int,
            onUpdate: (Float) -> Unit
        ) {
            val steps = 20
            val stepDuration = duration / steps.toLong()
            val stepSize = (targetValue - startValue) / steps
            
            repeat(steps) {
                onUpdate(startValue + (stepSize * (it + 1)))
                delay(stepDuration)
            }
            onUpdate(targetValue)
        }
        
        private suspend fun animateOffsetTo(
            startValue: Offset,
            targetValue: Offset,
            duration: Int,
            onUpdate: (Offset) -> Unit
        ) {
            val steps = 20
            val stepDuration = duration / steps.toLong()
            val xStep = (targetValue.x - startValue.x) / steps
            val yStep = (targetValue.y - startValue.y) / steps
            
            repeat(steps) {
                onUpdate(Offset(
                    startValue.x + (xStep * (it + 1)),
                    startValue.y + (yStep * (it + 1))
                ))
                delay(stepDuration)
            }
            onUpdate(targetValue)
        }
    }
    
    // === Modifier للتدحرج الديناميكي ===
    fun Modifier.dynamicRollable(
        config: RollConfig = RollConfig(),
        onRollStart: () -> Unit = {},
        onRollEnd: () -> Unit = {},
        content: @Composable (RollState) -> Unit
    ): Modifier = composed {
        val rollAnimation = rememberRollAnimation(config)
        val context = LocalContext.current
        
        Box(
            modifier = this
                .graphicsLayer {
                    rotationZ = rollAnimation.state.rotation
                    scaleX = rollAnimation.state.scale
                    scaleY = rollAnimation.state.scale
                    translationX = rollAnimation.state.offset.x
                    translationY = rollAnimation.state.offset.y
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = { offset ->
                            rollAnimation.onTouchStart(offset)
                            onRollStart()
                            
                            // تشغيل المؤثرات (SBDP Link)
                            if (config.enableBlurEffect) {
                                BlurManager.createClickBlurEffect(this@pointerInput)
                            }
                            
                            val soundPlayer = SoundPlayer.getInstance(context)
                            val vibrationController = VibrationController.getInstance(context)
                            
                            soundPlayer.playSound(SoundPlayer.SoundType.HOVER)
                            vibrationController.vibrate(VibrationController.VibrationPattern.TICK)
                            
                            tryAwaitRelease()
                            rollAnimation.onTouchEnd()
                            onRollEnd()
                        },
                        onTap = { /* تم التعامل في onPress */ }
                    )
                }
        ) {
            content(rollAnimation.state)
        }
    }
    
    // === أنيميشن التدحرج للبطاقات ===
    @Composable
    fun DynamicCardRoll(
        config: RollConfig = RollConfig(),
        onCardRolled: (Float) -> Unit = {},
        content: @Composable (isRolling: Boolean, rotation: Float) -> Unit
    ) {
        var isRolling by remember { mutableStateOf(false) }
        var rotation by remember { mutableStateOf(0f) }
        
        Box(
            modifier = Modifier
                .dynamicRollable(config,
                    onRollStart = {
                        isRolling = true
                    },
                    onRollEnd = {
                        isRolling = false
                        onCardRolled(rotation)
                    }
                ) { state ->
                    rotation = state.rotation
                    content(isRolling, rotation)
                }
        )
    }
    
    // === أنيميشن التدحرج مع الاهتزاز ===
    @Composable
    fun HapticRollAnimation(
        intensity: Float = 0.5f,
        content: @Composable (rollProgress: Float) -> Unit
    ) {
        var rollProgress by remember { mutableStateOf(0f) }
        val context = LocalContext.current
        
        LaunchedEffect(rollProgress) {
            if (rollProgress > 0.7f) {
                // اهتزاز قوي عندما يكون التدحرج كبير
                val vibrationController = VibrationController.getInstance(context)
                vibrationController.vibrate(VibrationController.VibrationPattern.HEAVY_CLICK)
            }
        }
        
        DynamicCardRoll(
            config = RollConfig(sensitivity = intensity),
            onCardRolled = { progress ->
                rollProgress = progress
            }
        ) { isRolling, rotation ->
            rollProgress = rotation / 15f // تحويل لدائرة 0-1
            content(rollProgress)
        }
    }
}