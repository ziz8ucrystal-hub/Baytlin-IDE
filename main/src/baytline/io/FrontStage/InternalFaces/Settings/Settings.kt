package baytline.io.FrontStage.InternalFaces.Settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import baytline.io.BackStage.Libraries.LibStore.LibStoreSystem
import baytline.io.FrontStage.Designs.Themes
import baytline.io.FrontStage.Effects.BlurEffect.BlurManager
import baytline.io.FrontStage.Effects.SoundEffect.SoundPlayer
import baytline.io.FrontStage.Effects.VibringEffect.VibrationController
import java.io.File

@Composable
fun SettingsScreen(navController: NavController) {
    val context = LocalContext.current
    
    // === اتصالات BackStage ===
    val libStoreSystem = remember { LibStoreSystem() }
    val themes = remember { Themes(context) }
    
    // === اتصالات Effects ===
    val soundPlayer = remember { SoundPlayer.getInstance(context) }
    val vibrationController = remember { VibrationController.getInstance(context) }
    
    // === إعدادات النظام ===
    var currentTheme by remember { mutableStateOf(themes.getCurrentTheme()) }
    var soundEnabled by remember { mutableStateOf(getSoundEnabled(context)) }
    var vibrationEnabled by remember { mutableStateOf(getVibrationEnabled(context)) }
    var blurEffects by remember { mutableStateOf(getBlurEffectsEnabled(context)) }
    var fontSize by remember { mutableStateOf(getFontSize(context)) }
    var autoSave by remember { mutableStateOf(getAutoSave(context)) }
    
    // === معلومات النظام الحيوية ===
    val systemInfo by produceState(
        initialValue = SystemInfoData(),
        key1 = libStoreSystem
    ) {
        value = SystemInfoData(
            appVersion = getAppVersion(context),
            totalLibraries = countLibraries(context),
            totalProjects = countProjects(context),
            storageUsed = getStorageUsed(context),
            storageTotal = getStorageTotal(context),
            lastBackup = getLastBackupTime(context),
            cacheSize = getCacheSize(context)
        )
    }
    
    // === واجهة المستخدم ===
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text("⚙️ الإعدادات", color = Color.White) 
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                            vibrationController.vibrate(VibrationController.VibrationPattern.CLICK)
                            navController.navigateUp()
                        }
                    ) {
                        Text("←", style = MaterialTheme.typography.titleLarge)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF673AB7)
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            // === معلومات النظام ===
            SettingsSection(title = "📊 معلومات النظام") {
                SettingsItem(
                    icon = "📱",
                    title = "إصدار التطبيق",
                    value = systemInfo.appVersion,
                    onClick = {
                        soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                        // التحقق من التحديثات
                        checkForUpdates(context)
                    }
                )
                
                SettingsItem(
                    icon = "📦",
                    title = "المكتبات المحملة",
                    value = "${systemInfo.totalLibraries} مكتبة",
                    onClick = {
                        soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                        // الانتقال لمتجر المكتبات
                        navController.navigate("libstore")
                    }
                )
                
                SettingsItem(
                    icon = "📁",
                    title = "المشاريع المحفوظة",
                    value = "${systemInfo.totalProjects} مشروع",
                    onClick = {
                        soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                        // عرض قائمة المشاريع
                        showProjectsList(context)
                    }
                )
                
                SettingsItem(
                    icon = "💾",
                    title = "مساحة التخزين",
                    value = "${systemInfo.storageUsed}MB / ${systemInfo.storageTotal}MB",
                    onClick = {
                        soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                        // تنظيف التخزين
                        clearStorage(context)
                    }
                )
            }
            
            // === المظهر والواجهة ===
            SettingsSection(title = "🎨 المظهر والواجهة") {
                SettingsChoiceItem(
                    icon = "🌓",
                    title = "الوضع",
                    currentValue = when (currentTheme) {
                        Themes.ThemeMode.DARK -> "داكن"
                        Themes.ThemeMode.LIGHT -> "فاتح"
                        Themes.ThemeMode.AUTO -> "تلقائي"
                    },
                    options = listOf("داكن", "فاتح", "تلقائي"),
                    onSelectionChanged = { newValue ->
                        soundPlayer.playSound(SoundPlayer.SoundType.SWITCH)
                        vibrationController.vibrate(VibrationController.VibrationPattern.TICK)
                        
                        val newTheme = when (newValue) {
                            "داكن" -> Themes.ThemeMode.DARK
                            "فاتح" -> Themes.ThemeMode.LIGHT
                            else -> Themes.ThemeMode.AUTO
                        }
                        
                        currentTheme = newTheme
                        themes.setTheme(newTheme)
                        saveThemeSetting(context, newTheme.name)
                    }
                )
                
                SettingsChoiceItem(
                    icon = "🔤",
                    title = "حجم الخط",
                    currentValue = "${fontSize}sp",
                    options = listOf("12sp", "14sp", "16sp", "18sp"),
                    onSelectionChanged = { newValue ->
                        soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                        fontSize = newValue.replace("sp", "").toIntOrNull() ?: 14
                        saveFontSize(context, fontSize)
                    }
                )
                
                SettingsSwitchItem(
                    icon = "✨",
                    title = "مؤثرات الضبابية",
                    description = "تأثيرات الضبابية مثل iOS",
                    checked = blurEffects,
                    onCheckedChange = { checked ->
                        soundPlayer.playSound(if (checked) SoundPlayer.SoundType.SWITCH else SoundPlayer.SoundType.CLICK)
                        blurEffects = checked
                        saveBlurEffects(context, checked)
                        
                        // تجربة المؤثر
                        if (checked) {
                            BlurManager.createClickBlurEffect(LocalView.current)
                        }
                    }
                )
            }
            
            // === الصوت والاهتزاز ===
            SettingsSection(title = "🔊 الصوت والاهتزاز") {
                SettingsSwitchItem(
                    icon = "🔔",
                    title = "الأصوات",
                    description = "مؤثرات صوتية عند التفاعل",
                    checked = soundEnabled,
                    onCheckedChange = { checked ->
                        soundEnabled = checked
                        saveSoundEnabled(context, checked)
                        
                        // تشغيل صوت تجريبي
                        if (checked) {
                            soundPlayer.setMuted(false)
                            soundPlayer.playSound(SoundPlayer.SoundType.NOTIFICATION)
                        } else {
                            soundPlayer.setMuted(true)
                        }
                    }
                )
                
                SettingsSwitchItem(
                    icon = "📳",
                    title = "الاهتزاز",
                    description = "اهتزاز عند التفاعل",
                    checked = vibrationEnabled,
                    onCheckedChange = { checked ->
                        vibrationEnabled = checked
                        saveVibrationEnabled(context, checked)
                        
                        // تجربة الاهتزاز
                        if (checked) {
                            vibrationController.setEnabled(true)
                            vibrationController.vibrate(VibrationController.VibrationPattern.CONFIRM)
                        } else {
                            vibrationController.setEnabled(false)
                        }
                    }
                )
                
                SettingsSliderItem(
                    icon = "🔉",
                    title = "مستوى الصوت",
                    value = soundPlayer.getVolume(),
                    onValueChange = { newVolume ->
                        soundPlayer.setVolume(newVolume)
                        saveSoundVolume(context, newVolume)
                    }
                )
                
                SettingsSliderItem(
                    icon = "⚡",
                    title = "شدة الاهتزاز",
                    value = vibrationController.getIntensity(),
                    onValueChange = { newIntensity ->
                        vibrationController.setIntensity(newIntensity)
                        saveVibrationIntensity(context, newIntensity)
                    }
                )
            }
            
            // === النظام والأداء ===
            SettingsSection(title = "⚡ النظام والأداء") {
                SettingsSwitchItem(
                    icon = "💾",
                    title = "الحفظ التلقائي",
                    description = "حفظ التغييرات تلقائياً",
                    checked = autoSave,
                    onCheckedChange = { checked ->
                        soundPlayer.playSound(SoundPlayer.SoundType.SWITCH)
                        autoSave = checked
                        saveAutoSave(context, checked)
                    }
                )
                
                SettingsItem(
                    icon = "🧹",
                    title = "مسح الذاكرة المؤقتة",
                    value = "${systemInfo.cacheSize}MB",
                    onClick = {
                        soundPlayer.playSound(SoundPlayer.SoundType.DELETE)
                        vibrationController.vibrate(VibrationController.VibrationPattern.CANCEL)
                        
                        clearCache(context)
                        // تحديث المعلومات
                        systemInfo.copy(cacheSize = getCacheSize(context))
                    }
                )
                
                SettingsItem(
                    icon = "🔄",
                    title = "إعادة تعيين الإعدادات",
                    value = "⚠️",
                    onClick = {
                        soundPlayer.playSound(SoundPlayer.SoundType.WARNING)
                        vibrationController.vibrate(VibrationController.VibrationPattern.WARNING)
                        
                        showResetDialog(context) {
                            resetAllSettings(context)
                            // إعادة تحميل الإعدادات
                            currentTheme = themes.getCurrentTheme()
                            soundEnabled = getSoundEnabled(context)
                            vibrationEnabled = getVibrationEnabled(context)
                            blurEffects = getBlurEffectsEnabled(context)
                            fontSize = getFontSize(context)
                            autoSave = getAutoSave(context)
                        }
                    }
                )
                
                SettingsItem(
                    icon = "📤",
                    title = "نسخ احتياطي",
                    value = systemInfo.lastBackup,
                    onClick = {
                        soundPlayer.playSound(SoundPlayer.SoundType.SUCCESS)
                        vibrationController.vibrate(VibrationController.VibrationPattern.SUCCESS)
                        
                        createBackup(context)
                    }
                )
            }
            
            // === اتصالات BackStage المباشرة ===
            SettingsSection(title = "🔌 اتصالات النظام") {
                BackStageConnectionItem(
                    componentName = "LibStore System",
                    status = libStoreSystem.hasInternetConnection(context),
                    onClick = {
                        soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                        // اختبار اتصال المكتبات
                        testLibraryConnection(context, libStoreSystem)
                    }
                )
                
                BackStageConnectionItem(
                    componentName = "Build System",
                    status = checkBuildSystem(context),
                    onClick = {
                        soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                        // اختبار نظام البناء
                        testBuildSystem(context)
                    }
                )
                
                BackStageConnectionItem(
                    componentName = "Code Runners",
                    status = checkCodeRunners(context),
                    onClick = {
                        soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                        // اختبار المشغلات
                        testCodeRunners(context)
                    }
                )
            }
            
            Spacer(modifier = Modifier.height(40.dp))
            
            // === تذييل ===
            Text(
                text = "Baytline IDE v${systemInfo.appVersion}\n© 2024 - جميع الحقوق محفوظة",
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

// ===== مكونات واجهة الإعدادات =====

@Composable
fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2D2D2D))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                color = Color(0xFFFFC107),
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            content()
        }
    }
}

@Composable
fun SettingsItem(
    icon: String,
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color(0xFF3A3A3A))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = icon, modifier = Modifier.padding(end = 12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, color = Color.White)
                }
            }
            Text(text = value, color = Color(0xFFFFC107))
        }
    }
}

@Composable
fun SettingsSwitchItem(
    icon: String,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF3A3A3A))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = icon, modifier = Modifier.padding(end = 12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, color = Color.White)
                    Text(
                        text = description,
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFFFFC107),
                    checkedTrackColor = Color(0xFFFFC107).copy(alpha = 0.5f)
                )
            )
        }
    }
}

@Composable
fun SettingsChoiceItem(
    icon: String,
    title: String,
    currentValue: String,
    options: List<String>,
    onSelectionChanged: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { showDialog = true },
        colors = CardDefaults.cardColors(containerColor = Color(0xFF3A3A3A))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = icon, modifier = Modifier.padding(end = 12.dp))
                Text(text = title, color = Color.White)
            }
            Text(text = currentValue, color = Color(0xFFFFC107))
        }
    }
    
    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(title) },
            text = {
                Column {
                    options.forEach { option ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    onSelectionChanged(option)
                                    showDialog = false
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (option == currentValue) 
                                    Color(0xFFFFC107) 
                                else 
                                    Color(0xFF3A3A3A)
                            )
                        ) {
                            Text(
                                text = option,
                                modifier = Modifier.padding(12.dp),
                                color = if (option == currentValue) Color.Black else Color.White
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }
}

@Composable
fun SettingsSliderItem(
    icon: String,
    title: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF3A3A3A))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = icon, modifier = Modifier.padding(end = 12.dp))
                Text(text = title, color = Color.White)
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = 0f..1f,
                steps = 10,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFFFC107),
                    activeTrackColor = Color(0xFFFFC107)
                )
            )
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("0%", color = Color.LightGray, fontSize = 12.sp)
                Text("${(value * 100).toInt()}%", color = Color(0xFFFFC107))
                Text("100%", color = Color.LightGray, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun BackStageConnectionItem(
    componentName: String,
    status: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (status) 
                Color(0xFF4CAF50).copy(alpha = 0.2f) 
            else 
                Color(0xFFF44336).copy(alpha = 0.2f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = componentName,
                color = if (status) Color.Green else Color.Red
            )
            
            Text(
                text = if (status) "✓ متصل" else "✗ غير متصل",
                color = if (status) Color.Green else Color.Red
            )
        }
    }
}

// ===== دوال BackStage للإعدادات =====

private fun getSoundEnabled(context: Context): Boolean {
    val prefs = getSettingsPrefs(context)
    return prefs.getBoolean("sound_enabled", true)
}

private fun saveSoundEnabled(context: Context, enabled: Boolean) {
    val prefs = getSettingsPrefs(context)
    prefs.edit().putBoolean("sound_enabled", enabled).apply()
}

private fun getVibrationEnabled(context: Context): Boolean {
    val prefs = getSettingsPrefs(context)
    return prefs.getBoolean("vibration_enabled", true)
}

private fun saveVibrationEnabled(context: Context, enabled: Boolean) {
    val prefs = getSettingsPrefs(context)
    prefs.edit().putBoolean("vibration_enabled", enabled).apply()
}

private fun getBlurEffectsEnabled(context: Context): Boolean {
    val prefs = getSettingsPrefs(context)
    return prefs.getBoolean("blur_effects", true)
}

private fun saveBlurEffects(context: Context, enabled: Boolean) {
    val prefs = getSettingsPrefs(context)
    prefs.edit().putBoolean("blur_effects", enabled).apply()
}

private fun getFontSize(context: Context): Int {
    val prefs = getSettingsPrefs(context)
    return prefs.getInt("font_size", 14)
}

private fun saveFontSize(context: Context, size: Int) {
    val prefs = getSettingsPrefs(context)
    prefs.edit().putInt("font_size", size).apply()
}

private fun getAutoSave(context: Context): Boolean {
    val prefs = getSettingsPrefs(context)
    return prefs.getBoolean("auto_save", true)
}

private fun saveAutoSave(context: Context, enabled: Boolean) {
    val prefs = getSettingsPrefs(context)
    prefs.edit().putBoolean("auto_save", enabled).apply()
}

private fun saveSoundVolume(context: Context, volume: Float) {
    val prefs = getSettingsPrefs(context)
    prefs.edit().putFloat("sound_volume", volume).apply()
}

private fun saveVibrationIntensity(context: Context, intensity: Float) {
    val prefs = getSettingsPrefs(context)
    prefs.edit().putFloat("vibration_intensity", intensity).apply()
}

private fun saveThemeSetting(context: Context, theme: String) {
    val prefs = getSettingsPrefs(context)
    prefs.edit().putString("theme", theme).apply()
}

private fun getSettingsPrefs(context: Context): SharedPreferences {
    return context.getSharedPreferences("baytline_settings", Context.MODE_PRIVATE)
}

private fun countLibraries(context: Context): Int {
    return try {
        val libsDir = File(context.getExternalFilesDir(null), "Baytline/Downloaded_Lib")
        if (libsDir.exists()) libsDir.listFiles()?.size ?: 0 else 0
    } catch (e: Exception) {
        0
    }
}

private fun countProjects(context: Context): Int {
    return try {
        val projectsDir = File(context.getExternalFilesDir(null), "Baytline/Projects")
        if (projectsDir.exists()) {
            projectsDir.listFiles { file -> 
                file.isFile && file.name.endsWith(".bproj") 
            }?.size ?: 0
        } else {
            0
        }
    } catch (e: Exception) {
        0
    }
}

private fun getStorageUsed(context: Context): Long {
    return try {
        val baytlineDir = File(context.getExternalFilesDir(null), "Baytline")
        if (baytlineDir.exists()) {
            baytlineDir.walkTopDown()
                .filter { it.isFile }
                .map { it.length() }
                .sum()
        } else {
            0
        } / (1024 * 1024) // تحويل لـ MB
    } catch (e: Exception) {
        0
    }
}

private fun getStorageTotal(context: Context): Long {
    return try {
        val externalDir = context.getExternalFilesDir(null)
        (externalDir?.totalSpace ?: 0) / (1024 * 1024)
    } catch (e: Exception) {
        1024 // 1GB كقيمة افتراضية
    }
}

private fun getCacheSize(context: Context): Long {
    return try {
        val cacheDir = context.cacheDir
        cacheDir.walkTopDown()
            .filter { it.isFile }
            .map { it.length() }
            .sum() / (1024 * 1024)
    } catch (e: Exception) {
        0
    }
}

private fun getAppVersion(context: Context): String {
    return try {
        val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
        packageInfo.versionName
    } catch (e: Exception) {
        "1.0.0"
    }
}

private fun getLastBackupTime(context: Context): String {
    val prefs = getSettingsPrefs(context)
    val lastBackup = prefs.getLong("last_backup", 0)
    return if (lastBackup > 0) {
        android.text.format.DateFormat.format("yyyy/MM/dd", lastBackup).toString()
    } else {
        "لم يتم"
    }
}

private fun clearCache(context: Context) {
    try {
        context.cacheDir.deleteRecursively()
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

private fun clearStorage(context: Context) {
    // تنفيذ فعلي لتنظيف التخزين
}

private fun createBackup(context: Context) {
    // تنفيذ فعلي للنسخ الاحتياطي
}

private fun resetAllSettings(context: Context) {
    val prefs = getSettingsPrefs(context)
    prefs.edit().clear().apply()
    
    // إعادة التعيين الافتراضي
    saveSoundEnabled(context, true)
    saveVibrationEnabled(context, true)
    saveBlurEffects(context, true)
    saveFontSize(context, 14)
    saveAutoSave(context, true)
    saveThemeSetting(context, "DARK")
}

private fun checkBuildSystem(context: Context): Boolean {
    return try {
        val buildOff = baytline.io.BackStage.Building.InternalOff.BuildOff()
        buildOff.isAvailable(context)
    } catch (e: Exception) {
        false
    }
}

private fun checkCodeRunners(context: Context): Boolean {
    return try {
        val previewRunner = baytline.io.BackStage.Runners.PreViewRunner()
        val stepCodeRunner = baytline.io.BackStage.Runners.StepCodeRunner()
        previewRunner.isAvailable(context) && stepCodeRunner.isAvailable(context)
    } catch (e: Exception) {
        false
    }
}

// === دوال مساعدة للواجهة ===

private fun checkForUpdates(context: Context) {
    // التحقق من التحديثات
}

private fun showProjectsList(context: Context) {
    // عرض قائمة المشاريع
}

private fun showResetDialog(context: Context, onConfirm: () -> Unit) {
    // عرض حوار تأكيد إعادة التعيين
}

private fun testLibraryConnection(context: Context, libStoreSystem: LibStoreSystem) {
    // اختبار اتصال المكتبات
}

private fun testBuildSystem(context: Context) {
    // اختبار نظام البناء
}

private fun testCodeRunners(context: Context) {
    // اختبار المشغلات
}

// === نموذج بيانات ===

data class SystemInfoData(
    val appVersion: String = "1.0.0",
    val totalLibraries: Int = 0,
    val totalProjects: Int = 0,
    val storageUsed: Long = 0,
    val storageTotal: Long = 1024,
    val lastBackup: String = "لم يتم",
    val cacheSize: Long = 0
)