package baytline.io.FrontStage.Designs.Components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import baytline.io.FrontStage.Animations.ClickAnimation.ButtonAnim
import baytline.io.FrontStage.Designs.BaytlineColors
import baytline.io.FrontStage.Designs.Icons.IconManager
import baytline.io.FrontStage.Effects.SoundEffect.SoundPlayer
import baytline.io.FrontStage.Effects.VibringEffect.VibrationController

/**
 * زر Baytline مخصص (SBDP Style)
 * مرتبط بـ Animations, Effects, Icons, BackStage
 */
@Composable
fun BaytlineButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: ButtonType = ButtonType.PRIMARY,
    size: ButtonSize = ButtonSize.MEDIUM,
    state: ButtonState = ButtonState.ENABLED,
    icon: IconManager.IconType? = null,
    text: String? = null,
    isLoading: Boolean = false,
    // اتصال SBDP مع BackStage
    backStageAction: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val soundPlayer = remember { SoundPlayer.getInstance(context) }
    val vibrationController = remember { VibrationController.getInstance(context) }
    
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = androidx.compose.animation.core.tween(150)
    )
    
    // الحصول على التكوين بناء على النوع
    val config = when (type) {
        ButtonType.PRIMARY -> ButtonConfig(
            containerColor = BaytlineColors.PrimaryYellow,
            contentColor = BaytlineColors.PrimaryBlack,
            borderColor = Color.Transparent,
            elevation = 4.dp
        )
        ButtonType.SECONDARY -> ButtonConfig(
            containerColor = Color.Transparent,
            contentColor = BaytlineColors.PrimaryYellow,
            borderColor = BaytlineColors.PrimaryYellow,
            elevation = 0.dp
        )
        ButtonType.OUTLINED -> ButtonConfig(
            containerColor = Color.Transparent,
            contentColor = BaytlineColors.dynamicColor(
                light = BaytlineColors.PrimaryBlack,
                dark = BaytlineColors.PrimaryWhite
            ),
            borderColor = BaytlineColors.Dark.Outline,
            elevation = 0.dp
        )
        ButtonType.TEXT -> ButtonConfig(
            containerColor = Color.Transparent,
            contentColor = BaytlineColors.PrimaryYellow,
            borderColor = Color.Transparent,
            elevation = 0.dp
        )
        ButtonType.DANGER -> ButtonConfig(
            containerColor = BaytlineColors.Status.Error,
            contentColor = BaytlineColors.PrimaryWhite,
            borderColor = Color.Transparent,
            elevation = 4.dp
        )
        ButtonType.SUCCESS -> ButtonConfig(
            containerColor = BaytlineColors.Status.Success,
            contentColor = BaytlineColors.PrimaryWhite,
            borderColor = Color.Transparent,
            elevation = 4.dp
        )
    }
    
    // الحصول على الحجم
    val (height, padding, iconSize) = when (size) {
        ButtonSize.SMALL -> Triple(36.dp, 8.dp, 16.dp)
        ButtonSize.MEDIUM -> Triple(48.dp, 12.dp, 20.dp)
        ButtonSize.LARGE -> Triple(56.dp, 16.dp, 24.dp)
    }
    
    // حالة الزر
    val isEnabled = state == ButtonState.ENABLED && !isLoading
    val alpha = if (isEnabled) 1f else 0.5f
    
    Surface(
        modifier = modifier
            .height(height)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .alpha(alpha),
        shape = RoundedCornerShape(12.dp),
        color = config.containerColor,
        border = if (config.borderColor != Color.Transparent) {
            BorderStroke(1.dp, config.borderColor)
        } else null,
        shadowElevation = config.elevation,
        onClick = {
            if (!isEnabled) return@Surface
            
            // أنيميشن الضغط
            isPressed = true
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(150)
                isPressed = false
            }
            
            // تشغيل المؤثرات (SBDP Link)
            soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
            vibrationController.vibrate(VibrationController.VibrationPattern.CLICK)
            
            // تنفيذ BackStage Action إذا موجود (SBDP Link)
            backStageAction?.invoke()
            
            // تنفيذ الحدث الرئيسي
            onClick()
        }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = padding)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(iconSize),
                    strokeWidth = 2.dp,
                    color = config.contentColor
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    icon?.let {
                        IconManager.BaytlineIcon(
                            type = it,
                            config = IconManager.IconConfig(
                                size = iconSize,
                                tint = config.contentColor
                            )
                        )
                    }
                    
                    text?.let {
                        Text(
                            text = it,
                            color = config.contentColor,
                            style = when (size) {
                                ButtonSize.SMALL -> MaterialTheme.typography.labelMedium
                                ButtonSize.MEDIUM -> MaterialTheme.typography.labelLarge
                                ButtonSize.LARGE -> MaterialTheme.typography.titleSmall
                            }
                        )
                    }
                }
            }
        }
    }
}

// === أنماط الأزرار ===
enum class ButtonType {
    PRIMARY,      // رئيسي (أصفر)
    SECONDARY,    // ثانوي (حدود صفراء)
    OUTLINED,     // مخطط
    TEXT,         // نصي
    DANGER,       // خطر (أحمر)
    SUCCESS       // نجاح (أخضر)
}

enum class ButtonSize {
    SMALL, MEDIUM, LARGE
}

enum class ButtonState {
    ENABLED, DISABLED, LOADING
}

data class ButtonConfig(
    val containerColor: Color,
    val contentColor: Color,
    val borderColor: Color,
    val elevation: Dp
)

// === أزرار BackStage المخصصة ===
@Composable
fun BuildButton(
    onClick: () -> Unit,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier
) {
    BaytlineButton(
        onClick = onClick,
        modifier = modifier,
        type = ButtonType.PRIMARY,
        icon = IconManager.IconType.BUILD,
        text = "بناء المشروع",
        isLoading = isLoading,
        // SBDP Link: اتصال مباشر مع BackStage Building
        backStageAction = {
            // يمكن إضافة منطق BackStage هنا
            // مثل: BuildOff().buildCurrentProject(context)
        }
    )
}

@Composable
fun RunButton(
    onClick: () -> Unit,
    isRunning: Boolean = false,
    modifier: Modifier = Modifier
) {
    BaytlineButton(
        onClick = onClick,
        modifier = modifier,
        type = ButtonType.SUCCESS,
        icon = IconManager.IconType.PLAY,
        text = if (isRunning) "جاري التشغيل..." else "تشغيل",
        isLoading = isRunning,
        // SBDP Link: اتصال مباشر مع BackStage Runners
        backStageAction = {
            // يمكن إضافة منطق BackStage هنا
            // مثل: PreViewRunner().runCode(currentCode, context)
        }
    )
}

@Composable
fun DownloadLibraryButton(
    libraryName: String,
    onDownload: () -> Unit,
    isDownloading: Boolean = false,
    modifier: Modifier = Modifier
) {
    BaytlineButton(
        onClick = onDownload,
        modifier = modifier,
        type = ButtonType.SECONDARY,
        icon = IconManager.IconType.DOWNLOAD,
        text = if (isDownloading) "جاري التحميل..." else "تحميل $libraryName",
        isLoading = isDownloading,
        // SBDP Link: اتصال مباشر مع LibStoreSystem
        backStageAction = {
            // يمكن إضافة منطق BackStage هنا
            // مثل: LibStoreSystem().downloadLibrary(libraryName, callback)
        }
    )
}