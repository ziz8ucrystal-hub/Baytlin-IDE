package baytline.io.FrontStage.InternalFaces.PreView

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import baytline.io.FrontStage.Effects.SoundEffect.SoundPlayer
import baytline.io.FrontStage.Effects.VibringEffect.VibrationController

@Composable
fun PreViewScreen(navController: NavController) {
    val context = LocalContext.current
    
    // الاتصال المباشر مع BackStage Runners
    val previewRunner = remember { 
        baytline.io.BackStage.Runners.PreViewRunner() 
    }
    
    // الاتصال مع Effects
    val soundPlayer = remember { SoundPlayer.getInstance(context) }
    val vibrationController = remember { VibrationController.getInstance(context) }
    
    // حالة الكود
    var currentCode by remember { mutableStateOf("") }
    var previewResult by remember { mutableStateOf("") }
    var isRunning by remember { mutableStateOf(false) }
    
    // تحميل الكود عند فتح الشاشة
    LaunchedEffect(Unit) {
        currentCode = loadCurrentCode(context)
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("👁️ معاينة مباشرة", color = Color.White) },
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
                    containerColor = Color(0xFF4CAF50)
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
            // منطقة الكود
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2D2D2D))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("📝 الكود الحالي", color = Color(0xFFFFC107))
                    OutlinedTextField(
                        value = currentCode,
                        onValueChange = { currentCode = it },
                        modifier = Modifier.fillMaxSize(),
                        placeholder = { Text("اكتب كودك هنا...") }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // أزرار التحكم
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Button(
                    onClick = {
                        soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                        vibrationController.vibrate(VibrationController.VibrationPattern.CLICK)
                        isRunning = true
                        
                        // تشغيل الكود باستخدام BackStage Runner
                        previewResult = previewRunner.runCode(currentCode, context)
                        isRunning = false
                    },
                    enabled = currentCode.isNotEmpty() && !isRunning,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (isRunning) "⚡ جاري التشغيل..." else "▶️ تشغيل")
                }
                
                Spacer(modifier = Modifier.width(8.dp))
                
                Button(
                    onClick = {
                        soundPlayer.playSound(SoundPlayer.SoundType.DELETE)
                        currentCode = ""
                        previewResult = ""
                    },
                    modifier = Modifier.weight(0.5f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF44336)
                    )
                ) {
                    Text("🗑️ مسح")
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // نتيجة التشغيل
            if (previewResult.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2E7D32))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("📊 النتيجة", color = Color.White)
                        Text(previewResult, color = Color.White)
                    }
                }
            }
        }
    }
}

private fun loadCurrentCode(context: android.content.Context): String {
    return try {
        // اتصال مباشر مع نظام الملفات
        val codeFile = java.io.File(
            context.getExternalFilesDir(null),
            "Baytline/current_code.js"
        )
        if (codeFile.exists()) codeFile.readText() else ""
    } catch (e: Exception) {
        ""
    }
}