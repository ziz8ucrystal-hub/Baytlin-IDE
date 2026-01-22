package baytline.io.FrontStage.InternalFaces.LibStore

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import baytline.io.FrontStage.Effects.SoundEffect.SoundPlayer
import baytline.io.FrontStage.Effects.VibringEffect.VibrationController

@Composable
fun LibStoreScreen(navController: NavController) {
    val context = LocalContext.current
    
    // الاتصال المباشر مع BackStage
    val libStoreSystem = remember { 
        baytline.io.BackStage.Libraries.LibStore.LibStoreSystem() 
    }
    
    // الاتصال مع Effects
    val soundPlayer = remember { SoundPlayer.getInstance(context) }
    val vibrationController = remember { VibrationController.getInstance(context) }
    
    // حالة التطبيق
    var libraries by remember { mutableStateOf<List<LibraryItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    
    // تحميل المكتبات عند فتح الشاشة
    LaunchedEffect(Unit) {
        libraries = libStoreSystem.getAvailableLibraries().map { lib ->
            LibraryItem(
                id = lib.id,
                name = lib.name,
                size = lib.size,
                description = lib.description,
                isDownloaded = lib.isDownloaded,
                // اتصال مباشر مع نظام التحميل
                onDownload = {
                    soundPlayer.playSound(SoundPlayer.SoundType.DOWNLOAD)
                    vibrationController.vibrate(VibrationController.VibrationPattern.CONFIRM)
                    
                    libStoreSystem.downloadLibrary(lib.id, object : 
                        baytline.io.BackStage.Libraries.LibStore.LibStoreSystem.DownloadCallback {
                            override fun onProgress(bytesDownloaded: Int) {
                                // تحديث واجهة التقدم
                            }
                            
                            override fun onSuccess(libId: String, filePath: String) {
                                soundPlayer.playSound(SoundPlayer.SoundType.SUCCESS)
                                vibrationController.vibrate(VibrationController.VibrationPattern.SUCCESS)
                                
                                // تحديث القائمة
                                libraries = libStoreSystem.getAvailableLibraries().map { l ->
                                    LibraryItem(
                                        id = l.id,
                                        name = l.name,
                                        size = l.size,
                                        description = l.description,
                                        isDownloaded = l.isDownloaded,
                                        onDownload = { /* نفس الدالة */ }
                                    )
                                }
                            }
                            
                            override fun onError(error: String) {
                                soundPlayer.playSound(SoundPlayer.SoundType.ERROR)
                                vibrationController.vibrate(VibrationController.VibrationPattern.ERROR)
                            }
                        })
                }
            )
        }
        isLoading = false
    }
    
    // الواجهة
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("📦 متجر المكتبات", color = Color.White) },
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
                    containerColor = Color(0xFF2196F3)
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
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .size(48.dp)
                        .align(Alignment.CenterHorizontally)
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(libraries) { library ->
                        LibraryCard(library = library)
                    }
                }
            }
        }
    }
}

data class LibraryItem(
    val id: String,
    val name: String,
    val size: String,
    val description: String,
    val isDownloaded: Boolean,
    val onDownload: () -> Unit
)

@Composable
fun LibraryCard(library: LibraryItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (library.isDownloaded) 
                Color(0xFF4CAF50) 
            else 
                Color(0xFF3D3D3D)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = library.name,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = library.description,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
                Text(
                    text = library.size,
                    color = Color(0xFFFFC107)
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Button(
                onClick = library.onDownload,
                enabled = !library.isDownloaded,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (library.isDownloaded) 
                        Color.Gray 
                    else 
                        Color(0xFFFFC107)
                )
            ) {
                Text(
                    text = if (library.isDownloaded) "✅ محملة" else "⬇️ تحميل",
                    color = if (library.isDownloaded) Color.LightGray else Color.Black
                )
            }
        }
    }
}