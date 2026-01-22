package baytline.io.FrontStage.Designs.Components

import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import baytline.io.FrontStage.Designs.BaytlineColors
import baytline.io.FrontStage.Effects.SoundEffect.SoundPlayer
import baytline.io.FrontStage.Effects.VibringEffect.VibrationController

/**
 * شريط التقدم Baytline (SBDP Style)
 * مرتبط بـ Effects, BackStage, Animations
 */
@Composable
fun BaytlineProgress(
    progress: Float, // 0.0 إلى 1.0
    modifier: Modifier = Modifier,
    type: ProgressType = ProgressType.LINEAR,
    size: ProgressSize = ProgressSize.MEDIUM,
    showPercentage: Boolean = true,
    animated: Boolean = true,
    indeterminate: Boolean = false,
    // اتصال SBDP مع BackStage
    backStageTask: BackStageTask? = null,
    onCompletion: () -> Unit = {}
) {
    val context = LocalContext.current
    val soundPlayer = remember { SoundPlayer.getInstance(context) }
    val vibrationController = remember { VibrationController.getInstance(context) }
    
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (animated) tween(500) else snap()
    )
    
    // تشغيل المؤثرات عند الاكتمال
    LaunchedEffect(animatedProgress) {
        if (animatedProgress >= 1f && !indeterminate) {
            soundPlayer.playSound(SoundPlayer.SoundType.SUCCESS)
            vibrationController.vibrate(VibrationController.VibrationPattern.SUCCESS)
            onCompletion()
        }
    }
    
    // تحديث BackStage إذا كان هناك مهمة
    backStageTask?.let { task ->
        LaunchedEffect(animatedProgress) {
            task.onProgressUpdate(animatedProgress)
        }
    }
    
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        when (type) {
            ProgressType.LINEAR -> LinearProgress(
                progress = if (indeterminate) null else animatedProgress,
                size = size,
                backStageTask = backStageTask
            )
            
            ProgressType.CIRCULAR -> CircularProgress(
                progress = if (indeterminate) null else animatedProgress,
                size = size,
                backStageTask = backStageTask
            )
            
            ProgressType.WAVE -> WaveProgress(
                progress = if (indeterminate) null else animatedProgress,
                size = size
            )
            
            ProgressType.GLOW -> GlowProgress(
                progress = if (indeterminate) null else animatedProgress,
                size = size
            )
        }
        
        if (showPercentage && !indeterminate) {
            Text(
                text = "${(animatedProgress * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = BaytlineColors.dynamicColor(
                    light = BaytlineColors.PrimaryBlack,
                    dark = BaytlineColors.PrimaryWhite
                )
            )
        }
        
        // حالة BackStage
        backStageTask?.let { task ->
            BackStageTaskStatus(
                task = task,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun LinearProgress(
    progress: Float?,
    size: ProgressSize,
    backStageTask: BackStageTask?,
    modifier: Modifier = Modifier
) {
    val height = when (size) {
        ProgressSize.SMALL -> 4.dp
        ProgressSize.MEDIUM -> 8.dp
        ProgressSize.LARGE -> 12.dp
    }
    
    val colors = backStageTask?.let { task ->
        when (task.type) {
            BackStageTaskType.DOWNLOAD -> listOf(
                BaytlineColors.Gradients.Ocean[0],
                BaytlineColors.Gradients.Ocean[1]
            )
            BackStageTaskType.BUILD -> listOf(
                BaytlineColors.Gradients.Sunset[0],
                BaytlineColors.Gradients.Sunset[1]
            )
            BackStageTaskType.COMPILE -> listOf(
                BaytlineColors.Gradients.Forest[0],
                BaytlineColors.Gradients.Forest[1]
            )
            else -> listOf(BaytlineColors.PrimaryYellow)
        }
    } ?: listOf(BaytlineColors.PrimaryYellow)
    
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(BaytlineColors.Dark.SurfaceVariant)
    ) {
        if (progress != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(height / 2))
                    .background(
                        brush = Brush.horizontalGradient(colors),
                        shape = RoundedCornerShape(height / 2)
                    )
            )
        } else {
            // Indeterminate mode
            InfiniteLinearAnimation(
                colors = colors,
                height = height
            )
        }
        
        // تأثير التوهج
        if (progress != null && progress > 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .fillMaxHeight()
                    .drawWithCache {
                        onDrawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.3f),
                                        Color.Transparent
                                    )
                                ),
                                blendMode = BlendMode.Overlay
                            )
                        }
                    }
            )
        }
    }
}

@Composable
private fun InfiniteLinearAnimation(
    colors: List<Color>,
    height: Dp,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition()
    val translateX by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = LinearEasing)
        )
    )
    
    Canvas(modifier = modifier.fillMaxSize()) {
        val gradientWidth = size.width * 0.3f
        val offsetX = translateX * (size.width + gradientWidth)
        
        drawRect(
            brush = Brush.horizontalGradient(
                colors = colors,
                startX = offsetX,
                endX = offsetX + gradientWidth
            ),
            topLeft = Offset(offsetX, 0f),
            size = androidx.compose.ui.geometry.Size(gradientWidth, size.height)
        )
    }
}

@Composable
private fun CircularProgress(
    progress: Float?,
    size: ProgressSize,
    backStageTask: BackStageTask?,
    modifier: Modifier = Modifier
) {
    val dimension = when (size) {
        ProgressSize.SMALL -> 40.dp
        ProgressSize.MEDIUM -> 60.dp
        ProgressSize.LARGE -> 80.dp
    }
    
    val strokeWidth = when (size) {
        ProgressSize.SMALL -> 3.dp
        ProgressSize.MEDIUM -> 4.dp
        ProgressSize.LARGE -> 6.dp
    }
    
    val colors = backStageTask?.let { task ->
        when (task.type) {
            BackStageTaskType.DOWNLOAD -> BaytlineColors.Gradients.Ocean
            BackStageTaskType.BUILD -> BaytlineColors.Gradients.Sunset
            BackStageTaskType.COMPILE -> BaytlineColors.Gradients.Forest
            else -> listOf(BaytlineColors.PrimaryYellow)
        }
    } ?: listOf(BaytlineColors.PrimaryYellow)
    
    val sweepAngle = if (progress != null) progress * 360f else 0f
    
    Canvas(
        modifier = modifier.size(dimension)
    ) {
        // الخلفية
        drawArc(
            color = BaytlineColors.Dark.SurfaceVariant,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = strokeWidth.toPx())
        )
        
        // التقدم
        if (progress != null) {
            drawArc(
                brush = Brush.sweepGradient(colors),
                startAngle = -90f,
                sweepAngle = sweepAngle,
                useCenter = false,
                style = Stroke(
                    width = strokeWidth.toPx(),
                    cap = StrokeCap.Round
                )
            )
        } else {
            // Indeterminate mode
            val rotation = rememberInfiniteTransition().animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1000, easing = LinearEasing)
                )
            ).value
            
            drawArc(
                brush = Brush.sweepGradient(colors),
                startAngle = rotation - 90f,
                sweepAngle = 90f,
                useCenter = false,
                style = Stroke(
                    width = strokeWidth.toPx(),
                    cap = StrokeCap.Round
                )
            )
        }
    }
}

// === أنواع التقدم ===
enum class ProgressType {
    LINEAR,     # خطي
    CIRCULAR,   # دائري
    WAVE,       # موجي
    GLOW        # متوهج
}

enum class ProgressSize {
    SMALL, MEDIUM, LARGE
}

// === مهام BackStage ===
data class BackStageTask(
    val type: BackStageTaskType,
    val name: String,
    val onProgressUpdate: (Float) -> Unit = {}
)

enum class BackStageTaskType {
    DOWNLOAD,   # تحميل
    BUILD,      # بناء
    COMPILE     # ترجمة
}

@Composable
private fun BackStageTaskStatus(
    task: BackStageTask,
    modifier: Modifier = Modifier
) {
    Text(
        text = task.name,
        style = MaterialTheme.typography.labelSmall,
        color = BaytlineColors.Dark.OnSurfaceVariant,
        modifier = modifier.padding(top = 4.dp)
    )
}

// === أشرطة تقدم BackStage المخصصة ===
@Composable
fun DownloadProgress(
    progress: Float,
    fileName: String,
    speed: String = "",
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        BaytlineProgress(
            progress = progress,
            type = ProgressType.LINEAR,
            size = ProgressSize.MEDIUM,
            showPercentage = true,
            backStageTask = BackStageTask(
                type = BackStageTaskType.DOWNLOAD,
                name = fileName
            )
        )
        
        if (speed.isNotEmpty()) {
            Text(
                text = "السرعة: $speed",
                style = MaterialTheme.typography.labelSmall,
                color = BaytlineColors.Dark.OnSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
fun BuildProgress(
    progress: Float,
    currentStep: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        BaytlineProgress(
            progress = progress,
            type = ProgressType.CIRCULAR,
            size = ProgressSize.MEDIUM,
            showPercentage = true,
            backStageTask = BackStageTask(
                type = BackStageTaskType.BUILD,
                name = currentStep
            )
        )
        
        Text(
            text = currentStep,
            style = MaterialTheme.typography.labelSmall,
            color = BaytlineColors.Dark.OnSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}