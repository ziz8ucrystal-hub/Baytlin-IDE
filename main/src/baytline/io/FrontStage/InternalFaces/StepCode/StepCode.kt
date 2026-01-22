package baytline.io.FrontStage.InternalFaces.StepCode

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import baytline.io.BackStage.Runners.StepCodeRunner
import baytline.io.FrontStage.Effects.SoundEffect.SoundPlayer
import baytline.io.FrontStage.Effects.VibringEffect.VibrationController
import baytline.io.FrontStage.InternalFaces.PreView.loadCurrentCode
import java.io.File

@Composable
fun StepCodeScreen(navController: NavController) {
    val context = LocalContext.current
    
    // === اتصالات BackStage ===
    val stepCodeRunner = remember { StepCodeRunner() }
    
    // === اتصالات Effects ===
    val soundPlayer = remember { SoundPlayer.getInstance(context) }
    val vibrationController = remember { VibrationController.getInstance(context) }
    
    // === حالة الكود ===
    var inputCode by remember { mutableStateOf("") }
    var formattedCode by remember { mutableStateOf<AnnotatedString?>(null) }
    var minifiedCode by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }
    var stats by remember { mutableStateOf<FormatStats?>(null) }
    var activeTab by remember { mutableStateOf(0) } // 0 = تنسيق, 1 = تصغير
    
    // === تحميل الكود الحالي ===
    LaunchedEffect(Unit) {
        inputCode = loadCurrentCodeForFormatting(context)
    }
    
    // === واجهة المستخدم ===
    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text("🎨 تنسيق الكود", color = Color.White) 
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
                    containerColor = Color(0xFF9C27B0)
                ),
                actions = {
                    IconButton(
                        onClick = {
                            soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                            // تحميل الكود الحالي من BackStage
                            inputCode = loadCurrentCodeForFormatting(context)
                        }
                    ) {
                        Text("🔄", style = MaterialTheme.typography.titleMedium)
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // === علامات التبويب ===
            TabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { 
                        activeTab = 0
                        soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                    },
                    text = { Text("📝 تنسيق") }
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { 
                        activeTab = 1
                        soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                    },
                    text = { Text("📦 تصغير") }
                )
            }
            
            // === منطقة الإدخال ===
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.4f)
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF2D2D2D))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "📝 الكود المدخل",
                        color = Color(0xFFFFC107),
                        fontWeight = FontWeight.Bold
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    OutlinedTextField(
                        value = inputCode,
                        onValueChange = { inputCode = it },
                        modifier = Modifier.fillMaxSize(),
                        placeholder = { Text("الصق كودك هنا...") },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFF1E1E1E),
                            unfocusedContainerColor = Color(0xFF1E1E1E),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        )
                    )
                    
                    // === إحصائيات سريعة ===
                    if (inputCode.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            QuickStat("طول", "${inputCode.length} حرف")
                            QuickStat("أسطر", "${inputCode.lines().size} سطر")
                            QuickStat("حجم", "${inputCode.toByteArray().size / 1024} ك.ب")
                        }
                    }
                }
            }
            
            // === أزرار التحكم ===
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // زر التنسيق
                Button(
                    onClick = {
                        if (inputCode.isEmpty()) return
                        
                        soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                        vibrationController.vibrate(VibrationController.VibrationPattern.CLICK)
                        isProcessing = true
                        
                        // === اتصال مباشر مع BackStage ===
                        val result = stepCodeRunner.formatCode(inputCode)
                        
                        formattedCode = highlightSyntax(result.formatted)
                        minifiedCode = ""
                        stats = FormatStats(
                            originalLines = inputCode.lines().size,
                            formattedLines = result.formatted.lines().size,
                            originalSize = inputCode.length,
                            formattedSize = result.formatted.length,
                            timeMs = result.timeMs
                        )
                        isProcessing = false
                        activeTab = 0
                        
                        soundPlayer.playSound(SoundPlayer.SoundType.SUCCESS)
                    },
                    enabled = inputCode.isNotEmpty() && !isProcessing,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50)
                    )
                ) {
                    Text(if (isProcessing) "⚡ جاري التنسيق..." else "✨ تنسيق الكود")
                }
                
                Spacer(modifier = Modifier.width(8.dp))
                
                // زر التصغير
                Button(
                    onClick = {
                        if (inputCode.isEmpty()) return
                        
                        soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                        vibrationController.vibrate(VibrationController.VibrationPattern.CLICK)
                        isProcessing = true
                        
                        // === اتصال مباشر مع BackStage ===
                        val result = stepCodeRunner.minifyCode(inputCode)
                        
                        minifiedCode = result.minified
                        formattedCode = null
                        stats = FormatStats(
                            originalLines = inputCode.lines().size,
                            formattedLines = result.minified.lines().size,
                            originalSize = inputCode.length,
                            formattedSize = result.minified.length,
                            timeMs = result.timeMs
                        )
                        isProcessing = false
                        activeTab = 1
                        
                        soundPlayer.playSound(SoundPlayer.SoundType.SUCCESS)
                    },
                    enabled = inputCode.isNotEmpty() && !isProcessing,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFFF9800)
                    )
                ) {
                    Text(if (isProcessing) "⚡ جاري التصغير..." else "📦 تصغير الكود")
                }
                
                Spacer(modifier = Modifier.width(8.dp))
                
                // زر المسح
                Button(
                    onClick = {
                        soundPlayer.playSound(SoundPlayer.SoundType.DELETE)
                        vibrationController.vibrate(VibrationController.VibrationPattern.CANCEL)
                        
                        inputCode = ""
                        formattedCode = null
                        minifiedCode = ""
                        stats = null
                    },
                    modifier = Modifier.weight(0.5f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF44336)
                    )
                ) {
                    Text("🗑️")
                }
            }
            
            // === منطقة النتيجة ===
            if (formattedCode != null || minifiedCode.isNotEmpty()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.4f)
                        .padding(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (formattedCode != null) 
                            Color(0xFF2E7D32) 
                        else 
                            Color(0xFFFF9800).copy(alpha = 0.2f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (formattedCode != null) "✨ الكود المنسق" else "📦 الكود المصغر",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        SelectionContainer {
                            if (formattedCode != null) {
                                Text(
                                    text = formattedCode!!,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            } else {
                                Text(
                                    text = minifiedCode,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                        
                        // === إحصائيات ===
                        stats?.let {
                            Spacer(modifier = Modifier.height(12.dp))
                            Divider(color = Color.White.copy(alpha = 0.3f))
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "📊 الأسطر: ${it.originalLines} → ${it.formattedLines}",
                                        color = Color.LightGray,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "📏 الحجم: ${it.originalSize} → ${it.formattedSize}",
                                        color = Color.LightGray,
                                        fontSize = 12.sp
                                    )
                                }
                                Text(
                                    text = "⏱️ ${it.timeMs}ms",
                                    color = Color(0xFFFFC107),
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
                
                // === أزرار الحفظ ===
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Button(
                        onClick = {
                            val codeToSave = if (formattedCode != null) 
                                formattedCode!!.text 
                            else 
                                minifiedCode
                            
                            soundPlayer.playSound(SoundPlayer.SoundType.SUCCESS)
                            vibrationController.vibrate(VibrationController.VibrationPattern.SUCCESS)
                            
                            // === حفظ باستخدام BackStage ===
                            saveFormattedCode(context, codeToSave)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2196F3)
                        )
                    ) {
                        Text("💾 حفظ الكود")
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Button(
                        onClick = {
                            val codeToCopy = if (formattedCode != null) 
                                formattedCode!!.text 
                            else 
                                minifiedCode
                            
                            soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                            vibrationController.vibrate(VibrationController.VibrationPattern.TICK)
                            
                            // === نسخ باستخدام نظام Android ===
                            copyToClipboard(context, codeToCopy)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF9C27B0)
                        )
                    ) {
                        Text("📋 نسخ")
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Button(
                        onClick = {
                            soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                            
                            // === تعيين ككود حالي في BackStage ===
                            val codeToSet = if (formattedCode != null) 
                                formattedCode!!.text 
                            else 
                                minifiedCode
                            
                            setAsCurrentCode(context, codeToSet)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFFC107)
                        )
                    ) {
                        Text("⚡ تعيين حالي")
                    }
                }
            }
        }
    }
}

// ===== دوال BackStage للتنسيق =====

private fun loadCurrentCodeForFormatting(context: Context): String {
    return try {
        // محاولة 1: الكود الحالي النشط
        val currentCodeFile = File(context.getExternalFilesDir(null), "Baytline/current_code.js")
        if (currentCodeFile.exists() && currentCodeFile.length() > 0) {
            return currentCodeFile.readText()
        }
        
        // محاولة 2: آخر مشروع
        val projectsDir = File(context.getExternalFilesDir(null), "Baytline/Projects")
        if (projectsDir.exists()) {
            val lastProject = projectsDir.listFiles()
                ?.filter { it.isFile && it.name.endsWith(".bproj") }
                ?.maxByOrNull { it.lastModified() }
            
            lastProject?.readText() ?: ""
        } else {
            ""
        }
    } catch (e: Exception) {
        ""
    }
}

private fun highlightSyntax(code: String): AnnotatedString {
    return buildAnnotatedString {
        val lines = code.lines()
        val keywords = setOf(
            "function", "var", "let", "const", "if", "else", "for", "while",
            "return", "class", "import", "export", "async", "await", "try",
            "catch", "finally", "throw", "new", "this", "super", "typeof",
            "instanceof", "in", "of", "true", "false", "null", "undefined"
        )
        
        lines.forEachIndexed { index, line ->
            var currentLine = line
            val styledParts = mutableListOf<Pair<String, Color?>>()
            
            // البحث عن الكلمات المفتاحية
            keywords.forEach { keyword ->
                val regex = "\\b$keyword\\b".toRegex()
                val matches = regex.findAll(currentLine)
                
                matches.forEach { match ->
                    val before = currentLine.substring(0, match.range.first)
                    val keywordText = match.value
                    val after = currentLine.substring(match.range.last + 1)
                    
                    if (before.isNotEmpty()) {
                        styledParts.add(before to null) // نص عادي
                    }
                    styledParts.add(keywordText to Color(0xFFFF79C6)) // وردي للكلمات المفتاحية
                    currentLine = after
                }
            }
            
            // إضافة ما تبقى من السطر
            if (currentLine.isNotEmpty()) {
                styledParts.add(currentLine to null)
            }
            
            // بناء السطر المنسق
            styledParts.forEach { (text, color) ->
                if (color != null) {
                    withStyle(
                        style = androidx.compose.ui.text.SpanStyle(
                            color = color,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                    ) {
                        append(text)
                    }
                } else {
                    append(text)
                }
            }
            
            if (index < lines.size - 1) {
                append("\n")
            }
        }
    }
}

private fun saveFormattedCode(context: Context, code: String) {
    try {
        val formattedDir = File(context.getExternalFilesDir(null), "Baytline/Formatted")
        if (!formattedDir.exists()) {
            formattedDir.mkdirs()
        }
        
        val timestamp = System.currentTimeMillis()
        val outputFile = File(formattedDir, "formatted_${timestamp}.js")
        outputFile.writeText(code)
        
        // إشعار المستخدم
        android.widget.Toast.makeText(
            context,
            "تم حفظ الكود المنسق",
            android.widget.Toast.LENGTH_LONG
        ).show()
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

private fun copyToClipboard(context: Context, text: String) {
    try {
        val clipboard = android.content.ClipboardManager.getInstance(context)
        val clip = android.content.ClipData.newPlainText("Baytline Code", text)
        clipboard.setPrimaryClip(clip)
        
        android.widget.Toast.makeText(
            context,
            "تم نسخ الكود للحافظة",
            android.widget.Toast.LENGTH_SHORT
        ).show()
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

private fun setAsCurrentCode(context: Context, code: String) {
    try {
        val currentCodeFile = File(context.getExternalFilesDir(null), "Baytline/current_code.js")
        currentCodeFile.writeText(code)
        
        android.widget.Toast.makeText(
            context,
            "تم تعيين الكود ككود حالي",
            android.widget.Toast.LENGTH_LONG
        ).show()
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

// ===== مكونات مساعدة =====

@Composable
fun QuickStat(title: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = title, color = Color.LightGray, fontSize = 12.sp)
        Text(text = value, color = Color(0xFFFFC107), fontSize = 12.sp)
    }
}

// ===== نماذج البيانات =====

data class FormatStats(
    val originalLines: Int,
    val formattedLines: Int,
    val originalSize: Int,
    val formattedSize: Int,
    val timeMs: Long
)