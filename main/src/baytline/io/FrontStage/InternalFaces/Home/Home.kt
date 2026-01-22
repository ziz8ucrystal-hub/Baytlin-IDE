package baytline.io.FrontStage.InternalFaces.Home

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import baytline.io.FrontStage.Designs.Colors
import baytline.io.FrontStage.Effects.BlurEffect.BlurManager
import baytline.io.FrontStage.Effects.SoundEffect.SoundPlayer
import baytline.io.FrontStage.Effects.VibringEffect.VibrationController
import baytline.io.FrontStage.InternalFaces.LibStore.LibStoreScreen
import baytline.io.FrontStage.InternalFaces.PreView.PreViewScreen
import baytline.io.FrontStage.InternalFaces.Settings.SettingsScreen
import baytline.io.FrontStage.InternalFaces.StepCode.StepCodeScreen
import java.io.File

// ===== الدالة الرئيسية للتطبيق =====
@Composable
fun BaytlineApp() {
    val navController = rememberNavController()
    val context = LocalContext.current
    
    // تهيئة الأنظمة
    val soundPlayer = remember { SoundPlayer.getInstance(context) }
    val vibrationController = remember { VibrationController.getInstance(context) }
    
    // نظام التصميم
    val theme = remember { baytline.io.FrontStage.Designs.Themes(context) }
    val currentTheme = theme.getCurrentTheme()
    
    // إعدادات النظام
    val systemInfo = rememberSystemInfo(context)
    
    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        // الشاشة الرئيسية
        composable("home") {
            HomeScreen(
                navController = navController,
                systemInfo = systemInfo,
                soundPlayer = soundPlayer,
                vibrationController = vibrationController,
                theme = theme
            )
        }
        
        // باقي الشاشات
        composable("libstore") {
            LibStoreScreen(navController)
        }
        
        composable("preview") {
            PreViewScreen(navController)
        }
        
        composable("settings") {
            SettingsScreen(navController)
        }
        
        composable("stepcode") {
            StepCodeScreen(navController)
        }
    }
}

// ===== الشاشة الرئيسية (HomeScreen) =====
@Composable
fun HomeScreen(
    navController: NavController,
    systemInfo: SystemInfo,
    soundPlayer: SoundPlayer,
    vibrationController: VibrationController,
    theme: baytline.io.FrontStage.Designs.Themes
) {
    val context = LocalContext.current
    var showBlur by remember { mutableStateOf(false) }
    
    // تطبيق الضبابية الديناميكية
    BlurManager.DynamicBlur(
        intensity = if (showBlur) 0.5f else 0f,
        config = BlurManager.BlurConfig(radius = 20f)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { 
                        Text("Baytline IDE", color = Color.White) 
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                // مؤثرات عند النقر على الإعدادات
                                soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                                vibrationController.vibrate(VibrationController.VibrationPattern.CLICK)
                                navController.navigate("settings")
                            }
                        ) {
                            Text("⚙️", style = MaterialTheme.typography.titleLarge)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Colors.PRIMARY_BLACK,
                        titleContentColor = Color.White
                    )
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
            ) {
                // معلومات النظام الحية
                LiveSystemInfo(systemInfo = systemInfo)
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // البطاقات المتصلة مع كل شيء
                FeatureGrid(
                    navController = navController,
                    soundPlayer = soundPlayer,
                    vibrationController = vibrationController,
                    onFeatureClick = { showBlur = true }
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // حالة الاتصال بالمكتبات
                LibraryConnectionStatus()
                
                // حالة البناء
                BuildStatusIndicator()
            }
        }
    }
    
    // إعادة الضبابية بعد 300ms
    LaunchedEffect(showBlur) {
        if (showBlur) {
            kotlinx.coroutines.delay(300)
            showBlur = false
        }
    }
}

// ===== المكونات المرتبطة =====

@Composable
fun LiveSystemInfo(systemInfo: SystemInfo) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2D2D2D)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                InfoItem(
                    title = "المكتبات",
                    value = systemInfo.libraryCount.toString(),
                    color = if (systemInfo.libraryCount > 0) Color.Green else Color.Red
                )
                
                InfoItem(
                    title = "المشاريع",
                    value = systemInfo.projectCount.toString(),
                    color = Color(0xFFFFC107)
                )
                
                InfoItem(
                    title = "المساحة",
                    value = "${systemInfo.freeSpaceMB}MB",
                    color = Color(0xFF2196F3)
                )
            }
            
            Divider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = Color.Gray.copy(alpha = 0.3f)
            )
            
            // حالة BackStage
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                BackStageStatus(
                    component = "LibStore",
                    isActive = systemInfo.libStoreActive,
                    onClick = { /* افتح إدارة المكتبات */ }
                )
                
                BackStageStatus(
                    component = "BuildSystem",
                    isActive = systemInfo.buildSystemActive,
                    onClick = { /* افتح نظام البناء */ }
                )
                
                BackStageStatus(
                    component = "Runners",
                    isActive = systemInfo.runnersActive,
                    onClick = { /* افتح المشغلات */ }
                )
            }
        }
    }
}

@Composable
fun FeatureGrid(
    navController: NavController,
    soundPlayer: SoundPlayer,
    vibrationController: VibrationController,
    onFeatureClick: () -> Unit
) {
    val features = listOf(
        Feature(
            id = "editor",
            title = "👨‍💻 محرر الأكواد",
            description = "اكتب وادمج المكتبات",
            destination = "editor",
            backgroundColor = Color(0xFFFF6B6B),
            // اتصال مباشر مع BackStage Building
            backStageConnection = { context ->
                baytline.io.BackStage.Building.InternalOff.BuildOff()
                    .canBuildProject(context)
            }
        ),
        Feature(
            id = "libstore",
            title = "📦 متجر المكتبات",
            description = "حمل Flutter, Node.js, Python",
            destination = "libstore",
            backgroundColor = Color(0xFF4ECDC4),
            // اتصال مباشر مع LibStoreSystem
            backStageConnection = { context ->
                baytline.io.BackStage.Libraries.LibStore.LibStoreSystem()
                    .hasInternetConnection(context)
            }
        ),
        Feature(
            id = "preview",
            title = "👁️ معاينة مباشرة",
            description = "شاهد النتيجة فوراً",
            destination = "preview",
            backgroundColor = Color(0xFF45B7D1),
            // اتصال مباشر مع PreViewRunner
            backStageConnection = { context ->
                baytline.io.BackStage.Runners.PreViewRunner()
                    .isAvailable(context)
            }
        ),
        Feature(
            id = "stepcode",
            title = "🎨 تنسيق الكود",
            description = "كود بصيغة جميلة",
            destination = "stepcode",
            backgroundColor = Color(0xFF96CEB4),
            // اتصال مباشر مع StepCodeRunner
            backStageConnection = { context ->
                baytline.io.BackStage.Runners.StepCodeRunner()
                    .canFormatCode(context)
            }
        ),
        Feature(
            id = "build",
            title = "⚡ بناء المشروع",
            description = "بناء المشروع الحالي",
            destination = "build",
            backgroundColor = Color(0xFFFFE66D),
            // اتصال مباشر مع BuildOff
            backStageConnection = { context ->
                val buildOff = baytline.io.BackStage.Building.InternalOff.BuildOff()
                buildOff.hasCurrentProject(context)
            }
        ),
        Feature(
            id = "debug",
            title = "🐞 تصحيح الأخطاء",
            description = "فحص وعلاج الأخطاء",
            destination = "debug",
            backgroundColor = Color(0xFF6A0572),
            // اتصال مباشر مع Debugger
            backStageConnection = { context ->
                baytline.io.BackStage.Runners.Debugger()
                    .canDebugCurrentCode(context)
            }
        )
    )
    
    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items(features.chunked(2)) { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { feature ->
                    FeatureCard(
                        feature = feature,
                        onClick = {
                            // تشغيل المؤثرات
                            soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                            vibrationController.vibrate(VibrationController.VibrationPattern.CLICK)
                            onFeatureClick()
                            
                            // الانتقال للشاشة
                            navController.navigate(feature.destination)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun FeatureCard(feature: Feature, onClick: () -> Unit) {
    val context = LocalContext.current
    val isAvailable by remember(feature.id) {
        derivedStateOf {
            feature.backStageConnection?.invoke(context) ?: true
        }
    }
    
    Card(
        modifier = Modifier
            .weight(1f)
            .height(120.dp)
            .clickable(
                enabled = isAvailable,
                onClick = onClick
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isAvailable) 
                feature.backgroundColor.copy(alpha = 0.8f) 
            else 
                Color.Gray.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = feature.title,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = feature.description,
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 12.sp
            )
            
            if (!isAvailable) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "(يتطلب إعداد)",
                    color = Color.Red,
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
fun LibraryConnectionStatus() {
    val context = LocalContext.current
    val libStoreSystem = remember { 
        baytline.io.BackStage.Libraries.LibStore.LibStoreSystem() 
    }
    
    val connectionStatus by produceState<ConnectionStatus>(
        initialValue = ConnectionStatus.CHECKING,
        key1 = libStoreSystem
    ) {
        value = try {
            if (libStoreSystem.hasInternetConnection(context)) {
                ConnectionStatus.CONNECTED
            } else {
                ConnectionStatus.DISCONNECTED
            }
        } catch (e: Exception) {
            ConnectionStatus.ERROR
        }
    }
    
    Card(
        colors = CardDefaults.cardColors(
            containerColor = when (connectionStatus) {
                ConnectionStatus.CONNECTED -> Color(0xFF4CAF50)
                ConnectionStatus.DISCONNECTED -> Color(0xFFF44336)
                ConnectionStatus.CHECKING -> Color(0xFFFF9800)
                ConnectionStatus.ERROR -> Color(0xFF9C27B0)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (connectionStatus) {
                    ConnectionStatus.CONNECTED -> "✓ متصل بمتجر المكتبات"
                    ConnectionStatus.DISCONNECTED -> "✗ غير متصل بالإنترنت"
                    ConnectionStatus.CHECKING -> "↻ جاري التحقق..."
                    ConnectionStatus.ERROR -> "⚠️ خطأ في الاتصال"
                },
                color = Color.White
            )
            
            if (connectionStatus == ConnectionStatus.CHECKING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun BuildStatusIndicator() {
    val context = LocalContext.current
    val buildOff = remember { 
        baytline.io.BackStage.Building.InternalOff.BuildOff() 
    }
    
    val buildStatus by produceState<BuildStatus>(
        initialValue = BuildStatus.IDLE,
        key1 = buildOff
    ) {
        value = try {
            if (buildOff.isBuilding()) {
                BuildStatus.BUILDING
            } else if (buildOff.hasBuildError()) {
                BuildStatus.ERROR
            } else if (buildOff.hasSuccessfulBuild()) {
                BuildStatus.SUCCESS
            } else {
                BuildStatus.IDLE
            }
        } catch (e: Exception) {
            BuildStatus.ERROR
        }
    }
    
    if (buildStatus != BuildStatus.IDLE) {
        Spacer(modifier = Modifier.height(12.dp))
        Card(
            colors = CardDefaults.cardColors(
                containerColor = when (buildStatus) {
                    BuildStatus.BUILDING -> Color(0xFFFF9800)
                    BuildStatus.SUCCESS -> Color(0xFF4CAF50)
                    BuildStatus.ERROR -> Color(0xFFF44336)
                    BuildStatus.IDLE -> Color.Transparent
                }
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (buildStatus) {
                        BuildStatus.BUILDING -> "⚡ جاري بناء المشروع..."
                        BuildStatus.SUCCESS -> "✓ اكتمل البناء بنجاح"
                        BuildStatus.ERROR -> "✗ خطأ في البناء"
                        BuildStatus.IDLE -> ""
                    },
                    color = Color.White
                )
                
                if (buildStatus == BuildStatus.BUILDING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

// ===== الدوال المساعدة =====

@Composable
fun rememberSystemInfo(context: Context): SystemInfo {
    return remember {
        SystemInfo(
            libraryCount = countLibraries(context),
            projectCount = countProjects(context),
            freeSpaceMB = getFreeSpaceMB(context),
            libStoreActive = true, // سيتم تحديثها من LibStoreSystem
            buildSystemActive = true, // سيتم تحديثها من BuildOff
            runnersActive = true // سيتم تحديثها من Runners
        )
    }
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

private fun getFreeSpaceMB(context: Context): Long {
    return try {
        val externalDir = context.getExternalFilesDir(null)
        (externalDir?.freeSpace ?: 0) / (1024 * 1024)
    } catch (e: Exception) {
        0
    }
}

// ===== نماذج البيانات =====

data class SystemInfo(
    val libraryCount: Int,
    val projectCount: Int,
    val freeSpaceMB: Long,
    val libStoreActive: Boolean,
    val buildSystemActive: Boolean,
    val runnersActive: Boolean
)

data class Feature(
    val id: String,
    val title: String,
    val description: String,
    val destination: String,
    val backgroundColor: Color,
    val backStageConnection: ((Context) -> Boolean)? = null
)

enum class ConnectionStatus {
    CONNECTED, DISCONNECTED, CHECKING, ERROR
}

enum class BuildStatus {
    IDLE, BUILDING, SUCCESS, ERROR
}

@Composable
fun InfoItem(title: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = title, color = Color.LightGray, fontSize = 12.sp)
        Text(text = value, color = color, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun BackStageStatus(component: String, isActive: Boolean, onClick: () -> Unit) {
    Card(
        modifier = Modifier.clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) Color(0xFF4CAF50) else Color(0xFFF44336)
        )
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isActive) "✓" else "✗",
                color = Color.White,
                fontSize = 12.sp
            )
            Text(
                text = component,
                color = Color.White,
                fontSize = 10.sp
            )
        }
    }
}