package baytline.io.FrontStage.Effects.VibringEffect

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/**
 * نظام الاهتزاز المتقدم
 * يدعم أنماط اهتزاز مختلفة مع إدارة الطاقة
 */
class VibrationController private constructor(context: Context) {
    
    companion object {
        @Volatile
        private var INSTANCE: VibrationController? = null
        
        fun getInstance(context: Context): VibrationController {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: VibrationController(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
    
    // أنماط الاهتزاز المتاحة
    enum class VibrationPattern {
        CLICK,          // نقر خفيف
        HEAVY_CLICK,    // نقر قوي
        DOUBLE_CLICK,   // نقر مزدوج
        SUCCESS,        // نجاح
        ERROR,          // خطأ
        NOTIFICATION,   // إشعار
        WARNING,        // تحذير
        TICK,           // تكتكة
        CONFIRM,        // تأكيد
        CANCEL          // إلغاء
    }
    
    private var vibrator: Vibrator? = null
    private var isEnabled = true
    private var intensity = 1.0f // 0.0 إلى 1.0
    
    init {
        initializeVibrator(context)
    }
    
    private fun initializeVibrator(context: Context) {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vibratorManager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }
    
    /**
     * تفعيل/تعطيل الاهتزاز
     */
    fun setEnabled(enabled: Boolean) {
        isEnabled = enabled
    }
    
    /**
     * تعيين شدة الاهتزاز (0.0 إلى 1.0)
     */
    fun setIntensity(newIntensity: Float) {
        intensity = newIntensity.coerceIn(0f, 1f)
    }
    
    /**
     * تشغيل نمط اهتزاز
     */
    fun vibrate(pattern: VibrationPattern) {
        if (!isEnabled || intensity <= 0.01f) return
        
        when (pattern) {
            VibrationPattern.CLICK -> playClickVibration()
            VibrationPattern.HEAVY_CLICK -> playHeavyClickVibration()
            VibrationPattern.DOUBLE_CLICK -> playDoubleClickVibration()
            VibrationPattern.SUCCESS -> playSuccessVibration()
            VibrationPattern.ERROR -> playErrorVibration()
            VibrationPattern.NOTIFICATION -> playNotificationVibration()
            VibrationPattern.WARNING -> playWarningVibration()
            VibrationPattern.TICK -> playTickVibration()
            VibrationPattern.CONFIRM -> playConfirmVibration()
            VibrationPattern.CANCEL -> playCancelVibration()
        }
    }
    
    /**
     * اهتزاز مخصص
     */
    fun customVibrate(duration: Long, amplitude: Int = -1) {
        if (!isEnabled) return
        
        val adjustedAmplitude = if (amplitude == -1) {
            (255 * intensity).toInt()
        } else {
            (amplitude * intensity).toInt()
        }
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = VibrationEffect.createOneShot(
                duration,
                adjustedAmplitude.coerceIn(1, 255)
            )
            vibrator?.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(duration)
        }
    }
    
    /**
     * نمط اهتزاز مخصص
     */
    fun customPattern(pattern: LongArray, repeat: Int = -1) {
        if (!isEnabled) return
        
        val adjustedPattern = pattern.mapIndexed { index, value ->
            if (index % 2 == 0) {
                // فترات التشغيل
                (value * intensity).toLong()
            } else {
                // فترات التوقف
                value
            }
        }.toLongArray()
        
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val amplitudes = IntArray(adjustedPattern.size) { index ->
                if (index % 2 == 0) {
                    (255 * intensity).toInt().coerceIn(1, 255)
                } else {
                    0
                }
            }
            
            val effect = VibrationEffect.createWaveform(adjustedPattern, amplitudes, repeat)
            vibrator?.vibrate(effect)
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(adjustedPattern, repeat)
        }
    }
    
    /**
     * إيقاف الاهتزاز فوراً
     */
    fun cancel() {
        vibrator?.cancel()
    }
    
    /**
     * Composable للاهتزاز عند حدث
     */
    @Composable
    fun VibrationEffect(
        pattern: VibrationPattern,
        trigger: Boolean,
        enabled: Boolean = true
    ) {
        val context = LocalContext.current
        val controller = remember { getInstance(context) }
        
        LaunchedEffect(trigger) {
            if (trigger && enabled) {
                controller.vibrate(pattern)
            }
        }
    }
    
    /**
     * اهتزاز متزامن مع أنيميشن
     */
    suspend fun vibrateWithAnimation(
        pattern: VibrationPattern,
        animationDuration: Long
    ) {
        if (!isEnabled) return
        
        val vibrationThread = Thread {
            vibrate(pattern)
        }
        
        vibrationThread.start()
        delay(animationDuration)
    }
    
    // ===== أنماط الاهتزاز الداخلية =====
    
    private fun playClickVibration() {
        customVibrate(20, (100 * intensity).toInt())
    }
    
    private fun playHeavyClickVibration() {
        customVibrate(50, (200 * intensity).toInt())
    }
    
    private fun playDoubleClickVibration() {
        Thread {
            customVibrate(20, (100 * intensity).toInt())
            Thread.sleep(30)
            customVibrate(20, (100 * intensity).toInt())
        }.start()
    }
    
    private fun playSuccessVibration() {
        customPattern(longArrayOf(0, 50, 100, 50, 100, 50))
    }
    
    private fun playErrorVibration() {
        customPattern(longArrayOf(0, 200, 100, 200))
    }
    
    private fun playNotificationVibration() {
        customPattern(longArrayOf(0, 300, 200, 300))
    }
    
    private fun playWarningVibration() {
        customPattern(longArrayOf(0, 150, 80, 150, 80, 150))
    }
    
    private fun playTickVibration() {
        customVibrate(10, (50 * intensity).toInt())
    }
    
    private fun playConfirmVibration() {
        customPattern(longArrayOf(0, 100, 50, 100))
    }
    
    private fun playCancelVibration() {
        customPattern(longArrayOf(0, 200))
    }
    
    /**
     * تنظيف الموارد
     */
    fun release() {
        cancel()
        INSTANCE = null
    }
    
    /**
     * التحقق من دعم الاهتزاز
     */
    fun hasVibrator(): Boolean {
        return vibrator?.hasVibrator() ?: false
    }
    
    /**
     * الحصول على معلومات الاهتزاز
     */
    fun getVibrationInfo(): VibrationInfo {
        return VibrationInfo(
            hasVibrator = hasVibrator(),
            isEnabled = isEnabled,
            intensity = intensity,
            maxAmplitude = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.getMaxAmplitude() ?: 255
            } else {
                255
            }
        )
    }
    
    data class VibrationInfo(
        val hasVibrator: Boolean,
        val isEnabled: Boolean,
        val intensity: Float,
        val maxAmplitude: Int
    )
}

// ===== Composable Extensions =====

/**
 * Composable لتطبيق الاهتزاز عند النقر
 */
@Composable
fun VibrateOnClick(
    pattern: VibrationController.VibrationPattern = VibrationController.VibrationPattern.CLICK,
    enabled: Boolean = true,
    onClick: () -> Unit
): () -> Unit {
    val context = LocalContext.current
    val controller = remember { VibrationController.getInstance(context) }
    
    return {
        onClick()
        if (enabled) {
            controller.vibrate(pattern)
        }
    }
}

/**
 * Composable لتطبيق المؤثرات المركبة (صوت + اهتزاز)
 */
@Composable
fun HapticFeedback(
    soundType: SoundPlayer.SoundType = SoundPlayer.SoundType.CLICK,
    vibrationPattern: VibrationController.VibrationPattern = VibrationController.VibrationPattern.CLICK,
    trigger: Boolean,
    enabled: Boolean = true
) {
    val context = LocalContext.current
    
    LaunchedEffect(trigger) {
        if (trigger && enabled) {
            // تشغيل الصوت والاهتزاز معاً
            val soundPlayer = SoundPlayer.getInstance(context)
            val vibrationController = VibrationController.getInstance(context)
            
            soundPlayer.playSound(soundType)
            vibrationController.vibrate(vibrationPattern)
        }
    }
}