package baytline.io.FrontStage.Animations.ClickAnimation

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import baytline.io.FrontStage.Effects.SoundEffect.SoundPlayer
import baytline.io.FrontStage.Effects.VibringEffect.VibrationController
import kotlinx.coroutines.delay

/**
 * أنيميشن الضغط على الأزرار (SBDP Style)
 * مرتبط بـ Effects و BackStage
 */
object ButtonAnim {
    
    // === تكوينات الأنيميشن ===
    data class ButtonAnimationConfig(
        val scale: Float = 0.95f,
        val duration: Int = 150,
        val soundType: SoundPlayer.SoundType = SoundPlayer.SoundType.CLICK,
        val vibrationPattern: VibrationController.VibrationPattern = VibrationController.VibrationPattern.CLICK
    )
    
    // === أنيميشن الضغط الأساسي ===
    @Composable
    fun rememberButtonAnimationState(
        config: ButtonAnimationConfig = ButtonAnimationConfig()
    ): ButtonAnimationState {
        return remember {
            ButtonAnimationState(config)
        }
    }
    
    class ButtonAnimationState(
        private val config: ButtonAnimationConfig
    ) {
        var scale by mutableStateOf(1f)
        var isAnimating by mutableStateOf(false)
        
        suspend fun animatePress() {
            if (isAnimating) return
            
            isAnimating = true
            
            // أنيميشن التصغير
            animateFloatTo(
                targetValue = config.scale,
                duration = config.duration / 2
            ) { value ->
                scale = value
            }
            
            // أنيميشن العودة
            animateFloatTo(
                targetValue = 1f,
                duration = config.duration / 2
            ) { value ->
                scale = value
            }
            
            isAnimating = false
        }
        
        private suspend fun animateFloatTo(
            targetValue: Float,
            duration: Int,
            onUpdate: (Float) -> Unit
        ) {
            val start = scale
            val steps = 10
            val stepDuration = duration / steps.toLong()
            val stepSize = (targetValue - start) / steps
            
            repeat(steps) {
                onUpdate(start + (stepSize * (it + 1)))
                delay(stepDuration)
            }
            onUpdate(targetValue)
        }
    }
    
    // === Modifier للأنيميشن ===
    fun Modifier.animateOnClick(
        config: ButtonAnimationConfig = ButtonAnimationConfig(),
        onClick: () -> Unit
    ): Modifier = composed {
        val interactionSource = remember { MutableInteractionSource() }
        val animationState = rememberButtonAnimationState(config)
        
        this
            .graphicsLayer {
                scaleX = animationState.scale
                scaleY = animationState.scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                // تشغيل الأنيميشن
                LaunchedEffect(Unit) {
                    animationState.animatePress()
                }
                
                // تشغيل المؤثرات (SBDP Link)
                val soundPlayer = SoundPlayer.getInstance(LocalContext.current)
                val vibrationController = VibrationController.getInstance(LocalContext.current)
                
                soundPlayer.playSound(config.soundType)
                vibrationController.vibrate(config.vibrationPattern)
                
                // تنفيذ الحدث
                onClick()
            }
    }
    
    // === أنيميشن متقدم للبطاقات ===
    @Composable
    fun CardPressAnimation(
        isPressed: Boolean,
        content: @Composable (scale: Float) -> Unit
    ) {
        val scale by animateFloatAsState(
            targetValue = if (isPressed) 0.97f else 1f,
            animationSpec = tween(durationMillis = 200)
        )
        
        content(scale)
    }
    
    // === أنيميشن التسلسل (لأزرار متعددة) ===
    suspend fun animateButtonSequence(
        vararg buttons: Pair<ButtonAnimationState, () -> Unit>,
        delayBetween: Long = 100
    ) {
        buttons.forEachIndexed { index, (animationState, action) ->
            animationState.animatePress()
            action()
            
            if (index < buttons.size - 1) {
                delay(delayBetween)
            }
        }
    }
    
    // === أنيميشن خاص لـ Baytline IDE ===
    @Composable
    fun BaytlineButtonAnimation(
        buttonType: ButtonType = ButtonType.PRIMARY,
        onClick: () -> Unit,
        content: @Composable (isPressed: Boolean) -> Unit
    ) {
        var isPressed by remember { mutableStateOf(false) }
        
        val config = when (buttonType) {
            ButtonType.PRIMARY -> ButtonAnimationConfig(
                scale = 0.95f,
                soundType = SoundPlayer.SoundType.CLICK,
                vibrationPattern = VibrationController.VibrationPattern.CLICK
            )
            ButtonType.SECONDARY -> ButtonAnimationConfig(
                scale = 0.97f,
                soundType = SoundPlayer.SoundType.TICK,
                vibrationPattern = VibrationController.VibrationPattern.TICK
            )
            ButtonType.DANGER -> ButtonAnimationConfig(
                scale = 0.93f,
                soundType = SoundPlayer.SoundType.ERROR,
                vibrationPattern = VibrationController.VibrationPattern.ERROR
            )
            ButtonType.SUCCESS -> ButtonAnimationConfig(
                scale = 0.96f,
                soundType = SoundPlayer.SoundType.SUCCESS,
                vibrationPattern = VibrationController.VibrationPattern.SUCCESS
            )
        }
        
        Box(
            modifier = Modifier
                .animateOnClick(config) {
                    isPressed = true
                    onClick()
                    // إعادة الضغط بعد 200ms
                    LaunchedEffect(Unit) {
                        delay(200)
                        isPressed = false
                    }
                }
        ) {
            content(isPressed)
        }
    }
    
    enum class ButtonType {
        PRIMARY, SECONDARY, DANGER, SUCCESS
    }
}