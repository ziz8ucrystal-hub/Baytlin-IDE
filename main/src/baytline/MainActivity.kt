package baytline.io

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import baytline.io.FrontStage.Designs.Themes
import baytline.io.FrontStage.InternalFaces.Home.BaytlineApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // تهيئة الأنظمة
        initializeBackStageSystems()
        
        setContent {
            val themeManager = Themes(this)
            val currentTheme = themeManager.getCurrentTheme()
            
            MaterialTheme(
                colorScheme = if (currentTheme == Themes.ThemeMode.DARK) {
                    android.compose.material3.darkColorScheme(
                        primary = android.compose.ui.graphics.Color(0xFFFFC107),
                        background = android.compose.ui.graphics.Color(0xFF121212),
                        surface = android.compose.ui.graphics.Color(0xFF1E1E1E)
                    )
                } else {
                    android.compose.material3.lightColorScheme(
                        primary = android.compose.ui.graphics.Color(0xFFFFC107),
                        background = android.compose.ui.graphics.Color(0xFFFFFFFF),
                        surface = android.compose.ui.graphics.Color(0xFFF5F5F5)
                    )
                }
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            if (currentTheme == Themes.ThemeMode.DARK) 
                                Color(0xFF121212) 
                            else 
                                Color.White
                        )
                ) {
                    // تشغيل التطبيق
                    BaytlineApp()
                }
            }
        }
    }
    
    private fun initializeBackStageSystems() {
        // تهيئة أنظمة BackStage عند بدء التطبيق
        
        // 1. نظام المكتبات
        baytline.io.BackStage.Libraries.LibStore.LibStoreSystem()
        
        // 2. نظام البناء
        baytline.io.BackStage.Building.InternalOff.BuildOff()
        baytline.io.BackStage.Building.ExternalOn.BuildOn()
        
        // 3. المشغلات
        baytline.io.BackStage.Runners.Debugger()
        baytline.io.BackStage.Runners.PreViewRunner()
        baytline.io.BackStage.Runners.StepCodeRunner()
        
        // 4. التأكد من وجود المجلدات الأساسية
        createEssentialDirectories()
    }
    
    private fun createEssentialDirectories() {
        val baseDir = getExternalFilesDir(null)
        
        // مجلدات Baytline الأساسية
        arrayOf(
            "Baytline",
            "Baytline/Downloaded_Lib",
            "Baytline/Projects",
            "Baytline/Formatted",
            "Baytline/Cache"
        ).forEach { dirName ->
            val dir = android.os.Environment.getExternalStoragePublicDirectory(dirName)
            if (!dir.exists()) {
                dir.mkdirs()
            }
        }
    }
}