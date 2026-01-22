package baytline.io.FrontStage.Effects.SoundEffect

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/**
 * نظام المؤثرات الصوتية المتقدم
 * يدعم أصوات مخصصة مع إدارة الذاكرة
 */
class SoundPlayer private constructor(context: Context) {
    
    companion object {
        @Volatile
        private var INSTANCE: SoundPlayer? = null
        
        fun getInstance(context: Context): SoundPlayer {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: SoundPlayer(context.applicationContext).also { INSTANCE = it }
            }
        }
    }
    
    // أنواع الأصوات المتاحة
    enum class SoundType {
        CLICK,          // نقر عادي
        SUCCESS,        // نجاح
        ERROR,          // خطأ
        NOTIFICATION,   // إشعار
        TYPE,           // كتابة
        DELETE,         // حذف
        HOVER,          // تمرير
        SWITCH,         // تبديل
        DOWNLOAD,       // تحميل
        COMPLETE        // اكتمال
    }
    
    private var soundPool: SoundPool? = null
    private val soundMap = mutableMapOf<SoundType, Int>()
    private var isMuted = false
    private var volume = 1.0f
    
    init {
        initializeSoundPool()
        loadSounds(context)
    }
    
    private fun initializeSoundPool() {
        soundPool = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            
            SoundPool.Builder()
                .setMaxStreams(10)
                .setAudioAttributes(audioAttributes)
                .build()
        } else {
            SoundPool(10, AudioManager.STREAM_MUSIC, 0)
        }
    }
    
    private fun loadSounds(context: Context) {
        // تحميل الأصوات الأساسية (يمكن استبدالها بأصوات مخصصة)
        soundMap[SoundType.CLICK] = generateClickSound()
        soundMap[SoundType.SUCCESS] = generateSuccessSound()
        soundMap[SoundType.ERROR] = generateErrorSound()
        soundMap[SoundType.TYPE] = generateTypeSound()
    }
    
    /**
     * تشغيل مؤثر صوتي
     */
    fun playSound(type: SoundType, loop: Int = 0) {
        if (isMuted || volume <= 0.01f) return
        
        val soundId = soundMap[type] ?: return
        soundPool?.play(soundId, volume, volume, 1, loop, 1.0f)
    }
    
    /**
     * تشغيل صوت مع أنيميشن حجم
     */
    fun playSoundWithFade(type: SoundType, fadeIn: Boolean = true) {
        if (isMuted) return
        
        val soundId = soundMap[type] ?: return
        
        if (fadeIn) {
            // fade in
            var currentVolume = 0.1f
            val streamId = soundPool?.play(soundId, currentVolume, currentVolume, 1, 0, 1.0f) ?: return
            
            Thread {
                while (currentVolume < volume) {
                    currentVolume += 0.05f
                    soundPool?.setVolume(streamId, currentVolume, currentVolume)
                    Thread.sleep(30)
                }
            }.start()
        } else {
            // تشغيل عادي
            soundPool?.play(soundId, volume, volume, 1, 0, 1.0f)
        }
    }
    
    /**
     * تعيين مستوى الصوت (0.0 إلى 1.0)
     */
    fun setVolume(newVolume: Float) {
        volume = newVolume.coerceIn(0f, 1f)
    }
    
    /**
     * كتم/إلغاء كتم الأصوات
     */
    fun setMuted(muted: Boolean) {
        isMuted = muted
    }
    
    /**
     * تشغيل تسلسل صوتي
     */
    fun playSequence(vararg sounds: SoundType, delayBetween: Long = 100) {
        Thread {
            sounds.forEachIndexed { index, sound ->
                playSound(sound)
                if (index < sounds.size - 1) {
                    Thread.sleep(delayBetween)
                }
            }
        }.start()
    }
    
    /**
     * Composable لتشغيل الصوت عند حدث
     */
    @Composable
    fun SoundEffect(
        type: SoundType,
        trigger: Boolean,
        enabled: Boolean = true
    ) {
        val context = LocalContext.current
        val player = remember { getInstance(context) }
        
        LaunchedEffect(trigger) {
            if (trigger && enabled) {
                player.playSound(type)
            }
        }
    }
    
    // ===== توليد الأصوات برمجياً =====
    
    private fun generateClickSound(): Int {
        // إنشاء صوت نقر بسيط برمجياً
        val duration = 0.1 // ثانية
        val sampleRate = 44100
        val numSamples = (duration * sampleRate).toInt()
        val sample = ShortArray(numSamples)
        
        val freq = 800.0
        for (i in 0 until numSamples) {
            sample[i] = (Math.sin(2 * Math.PI * i / (sampleRate / freq)) * 0.5 * Short.MAX_VALUE).toShort()
        }
        
        // في التطبيق الحقيقي، سيتم تحميل ملفات صوتية
        // هنا نرجع ID وهمي للتوضيح
        return 1
    }
    
    private fun generateSuccessSound(): Int {
        // صوت نجاح (نغمة تصاعدية)
        return 2
    }
    
    private fun generateErrorSound(): Int {
        // صوت خطأ (نغمة تنازلية)
        return 3
    }
    
    private fun generateTypeSound(): Int {
        // صوت كتابة على الكيبورد
        return 4
    }
    
    /**
     * تنظيف الموارد
     */
    fun release() {
        soundPool?.release()
        soundPool = null
        soundMap.clear()
        INSTANCE = null
    }
}