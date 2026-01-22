package baytline.io.FrontStage.Designs.Components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import baytline.io.FrontStage.Animations.ClickAnimation.DynamicRollAnim
import baytline.io.FrontStage.Designs.BaytlineColors
import baytline.io.FrontStage.Designs.Icons.IconManager
import baytline.io.FrontStage.Effects.BlurEffect.BlurManager

/**
 * بطاقة Baytline مخصصة (SBDP Style)
 * مرتبطة بـ Animations, Effects, BackStage
 */
@Composable
fun BaytlineCard(
    modifier: Modifier = Modifier,
    type: CardType = CardType.ELEVATED,
    elevation: Dp = 4.dp,
    shape: RoundedCornerShape = RoundedCornerShape(16.dp),
    backgroundColor: Color = Color.Transparent,
    borderColor: Color = Color.Transparent,
    borderWidth: Dp = 1.dp,
    clickable: Boolean = false,
    onClick: () -> Unit = {},
    enableRollAnimation: Boolean = true,
    enableBlurEffect: Boolean = false,
    // اتصال SBDP مع BackStage
    backStageData: BackStageCardData? = null,
    content: @Composable () -> Unit
) {
    var isHovered by remember { mutableStateOf(false) }
    val elevationAnim by animateFloatAsState(
        targetValue = if (isHovered && clickable) elevation.value * 1.5f else elevation.value,
        animationSpec = androidx.compose.animation.core.tween(200)
    )
    
    val cardBackground = when (type) {
        CardType.ELEVATED -> BaytlineColors.dynamicColor(
            light = BaytlineColors.Light.Surface,
            dark = BaytlineColors.Dark.Surface
        )
        CardType.OUTLINED -> Color.Transparent
        CardType.FILLED -> BaytlineColors.dynamicColor(
            light = BaytlineColors.Light.SurfaceVariant,
            dark = BaytlineColors.Dark.SurfaceVariant
        )
        CardType.GLASS -> BaytlineColors.Effects.BlurOverlay.copy(alpha = 0.1f)
    }
    
    val finalBackground = if (backgroundColor != Color.Transparent) backgroundColor else cardBackground
    
    // تطبيق تأثير التدحرج إذا مفعل
    if (enableRollAnimation && clickable) {
        DynamicRollAnim.DynamicCardRoll(
            onCardRolled = { rotation ->
                // SBDP Link: يمكن استخدام الدوران لتفعيل BackStage actions
                if (rotation.absoluteValue > 20f) {
                    backStageData?.onQuickAction?.invoke()
                }
            }
        ) { isRolling, rotation ->
            CardContent(
                modifier = modifier,
                shape = shape,
                backgroundColor = finalBackground,
                borderColor = borderColor,
                borderWidth = borderWidth,
                elevation = elevationAnim.dp,
                isHovered = isHovered,
                isRolling = isRolling,
                rotation = rotation,
                clickable = clickable,
                onClick = onClick,
                enableBlurEffect = enableBlurEffect,
                backStageData = backStageData,
                onHoverChange = { hovered -> isHovered = hovered },
                content = content
            )
        }
    } else {
        CardContent(
            modifier = modifier,
            shape = shape,
            backgroundColor = finalBackground,
            borderColor = borderColor,
            borderWidth = borderWidth,
            elevation = elevationAnim.dp,
            isHovered = isHovered,
            isRolling = false,
            rotation = 0f,
            clickable = clickable,
            onClick = onClick,
            enableBlurEffect = enableBlurEffect,
            backStageData = backStageData,
            onHoverChange = { hovered -> isHovered = hovered },
            content = content
        )
    }
}

@Composable
private fun CardContent(
    modifier: Modifier,
    shape: RoundedCornerShape,
    backgroundColor: Color,
    borderColor: Color,
    borderWidth: Dp,
    elevation: Dp,
    isHovered: Boolean,
    isRolling: Boolean,
    rotation: Float,
    clickable: Boolean,
    onClick: () -> Unit,
    enableBlurEffect: Boolean,
    backStageData: BackStageCardData?,
    onHoverChange: (Boolean) -> Unit,
    content: @Composable () -> Unit
) {
    val border = if (borderColor != Color.Transparent) {
        BorderStroke(borderWidth, borderColor)
    } else null
    
    // تطبيق تأثير الضبابية إذا مفعل
    val blurModifier = if (enableBlurEffect && isHovered) {
        Modifier.graphicsLayer {
            // SBDP Link: استخدام BlurManager للتأثيرات
            BlurManager.applyiOSBlur(this@graphicsLayer, 5f)
        }
    } else {
        Modifier
    }
    
    Surface(
        modifier = modifier
            .shadow(elevation = elevation, shape = shape)
            .clip(shape)
            .then(blurModifier)
            .graphicsLayer {
                rotationZ = rotation
                if (isHovered) {
                    translationY = (-2).dp.toPx()
                }
            }
            .hoverable(
                enabled = clickable,
                onEnter = { onHoverChange(true) },
                onExit = { onHoverChange(false) }
            )
            .clickable(
                enabled = clickable,
                onClick = onClick
            ),
        shape = shape,
        color = backgroundColor,
        border = border
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            content()
            
            // عرض حالة BackStage إذا كانت موجودة
            backStageData?.let { data ->
                BackStageIndicator(
                    data = data,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                )
            }
            
            // تأثير التدحرج المرئي
            if (isRolling) {
                RollingEffectOverlay(rotation = rotation)
            }
        }
    }
}

@Composable
private fun BackStageIndicator(
    data: BackStageCardData,
    modifier: Modifier = Modifier
) {
    val statusColor = when (data.status) {
        BackStageStatus.ACTIVE -> BaytlineColors.Status.Success
        BackStageStatus.INACTIVE -> BaytlineColors.Status.Disabled
        BackStageStatus.ERROR -> BaytlineColors.Status.Error
        BackStageStatus.LOADING -> BaytlineColors.PrimaryYellow
    }
    
    Box(
        modifier = modifier
            .size(8.dp)
            .background(
                color = statusColor,
                shape = androidx.compose.foundation.shape.CircleShape
            )
    )
}

@Composable
private fun RollingEffectOverlay(rotation: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val brush = Brush.sweepGradient(
            colors = listOf(
                BaytlineColors.PrimaryYellow.copy(alpha = 0.3f),
                Color.Transparent
            ),
            center = center
        )
        
        drawArc(
            brush = brush,
            startAngle = rotation,
            sweepAngle = 60f,
            useCenter = true,
            size = size
        )
    }
}

// === أنماط البطاقات ===
enum class CardType {
    ELEVATED,   // مرتفعة (ظل)
    OUTLINED,   // محددة (حدود)
    FILLED,     // مملوءة
    GLASS       // زجاجية (شفافة)
}

// === بيانات BackStage للبطاقة ===
data class BackStageCardData(
    val component: BackStageComponent,
    val status: BackStageStatus,
    val onQuickAction: () -> Unit = {}
)

enum class BackStageStatus {
    ACTIVE, INACTIVE, ERROR, LOADING
}

enum class BackStageComponent {
    BUILD_SYSTEM, LIBRARY_MANAGER, CODE_RUNNER, DEBUGGER
}

// === بطاقات BackStage المخصصة ===
@Composable
fun LibraryCard(
    libraryName: String,
    description: String,
    version: String,
    isDownloaded: Boolean,
    onDownload: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    BaytlineCard(
        modifier = modifier,
        type = if (isDownloaded) CardType.ELEVATED else CardType.OUTLINED,
        clickable = true,
        onClick = if (isDownloaded) onOpen else onDownload,
        backStageData = BackStageCardData(
            component = BackStageComponent.LIBRARY_MANAGER,
            status = if (isDownloaded) BackStageStatus.ACTIVE else BackStageStatus.INACTIVE
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = libraryName,
                        style = MaterialTheme.typography.titleMedium,
                        color = BaytlineColors.dynamicColor(
                            light = BaytlineColors.PrimaryBlack,
                            dark = BaytlineColors.PrimaryWhite
                        )
                    )
                    
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = BaytlineColors.Dark.OnSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                
                IconManager.BaytlineIcon(
                    type = IconManager.IconType.LIBRARY,
                    config = IconManager.IconConfig(
                        size = 32.dp,
                        tint = if (isDownloaded) BaytlineColors.Status.Success 
                               else BaytlineColors.Status.Disabled
                    )
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الإصدار: $version",
                    style = MaterialTheme.typography.labelSmall,
                    color = BaytlineColors.Dark.OnSurfaceVariant
                )
                
                Text(
                    text = if (isDownloaded) "✅ محملة" else "⬇️ تحميل",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isDownloaded) BaytlineColors.Status.Success 
                           else BaytlineColors.PrimaryYellow
                )
            }
        }
    }
}