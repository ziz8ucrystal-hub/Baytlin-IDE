package baytline.io.FrontStage.Designs.layouts

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Divider
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import baytline.io.FrontStage.Designs.BaytlineColors
import baytline.io.FrontStage.Effects.SoundEffect.SoundPlayer
import baytline.io.FrontStage.Effects.VibringEffect.VibrationController
import kotlinx.coroutines.delay

/**
 * تخطيط منقسم (Split Panel) متقدم لـ Baytline IDE (SBDP Style)
 * مرتبط بـ Animations و Effects و BackStage
 */
object SplitLayout {
    
    // === اتجاهات الانقسام ===
    enum class SplitDirection {
        HORIZONTAL,  // أفقي
        VERTICAL,    // عمودي
        QUAD         // رباعي
    }
    
    // === تكوين الانقسام ===
    data class SplitConfig(
        val direction: SplitDirection = SplitDirection.HORIZONTAL,
        val initialSplit: Float = 0.5f, // 0.0 إلى 1.0
        val minSize: Dp = 100.dp,
        val dividerSize: Dp = 4.dp,
        val enableResize: Boolean = true,
        val snapPoints: List<Float> = emptyList(), // نقاط التثبيت
        val animated: Boolean = true,
        val hapticFeedback: Boolean = true
    )
    
    // === حالة الانقسام ===
    class SplitState(
        private val config: SplitConfig
    ) {
        var splitRatio by mutableStateOf(config.initialSplit)
        var isDragging by mutableStateOf(false)
        var dragOffset by mutableStateOf(0f)
        
        fun updateSplit(newRatio: Float) {
            splitRatio = newRatio.coerceIn(0.1f, 0.9f)
        }
        
        fun startDrag() {
            isDragging = true
            dragOffset = 0f
        }
        
        fun updateDrag(delta: Float, totalSize: Int) {
            dragOffset = delta
            val newRatio = splitRatio + (delta / totalSize)
            updateSplit(newRatio)
        }
        
        fun endDrag() {
            isDragging = false
            dragOffset = 0f
            
            // التثبيت على أقرب نقطة
            if (config.snapPoints.isNotEmpty()) {
                val closest = config.snapPoints.minByOrNull { 
                    kotlin.math.abs(it - splitRatio) 
                }
                closest?.let { updateSplit(it) }
            }
        }
    }
    
    @Composable
    fun rememberSplitState(
        config: SplitConfig = SplitConfig()
    ): SplitState {
        return remember { SplitState(config) }
    }
    
    // === Composable للانقسام ===
    @Composable
    fun SplitPanel(
        modifier: Modifier = Modifier,
        state: SplitState = rememberSplitState(),
        config: SplitConfig = SplitConfig(),
        firstContent: @Composable () -> Unit,
        secondContent: @Composable () -> Unit,
        dividerContent: @Composable (() -> Unit)? = null
    ) {
        var totalSize by remember { mutableStateOf(0) }
        val context = LocalContext.current
        
        Layout(
            content = {
                firstContent()
                secondContent()
                dividerContent?.invoke() ?: DefaultDivider()
            },
            modifier = modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    if (config.enableResize) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                state.startDrag()
                                if (config.hapticFeedback) {
                                    val vibrationController = VibrationController.getInstance(context)
                                    vibrationController.vibrate(VibrationController.VibrationPattern.TICK)
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val delta = when (config.direction) {
                                    SplitDirection.HORIZONTAL -> dragAmount.x
                                    SplitDirection.VERTICAL -> dragAmount.y
                                    else -> dragAmount.x
                                }
                                state.updateDrag(delta, totalSize)
                            },
                            onDragEnd = {
                                state.endDrag()
                                if (config.hapticFeedback) {
                                    val soundPlayer = SoundPlayer.getInstance(context)
                                    soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                                }
                            }
                        )
                    }
                }
        ) { measurables, constraints ->
            totalSize = when (config.direction) {
                SplitDirection.HORIZONTAL -> constraints.maxWidth
                SplitDirection.VERTICAL -> constraints.maxHeight
                else -> constraints.maxWidth
            }
            
            val minSize = config.minSize.roundToPx()
            val dividerSize = config.dividerSize.roundToPx()
            
            val firstSize = (totalSize * state.splitRatio).toInt() - (dividerSize / 2)
            val secondSize = totalSize - firstSize - dividerSize
            
            val firstConstraints = when (config.direction) {
                SplitDirection.HORIZONTAL -> constraints.copy(
                    maxWidth = firstSize.coerceAtLeast(minSize),
                    minWidth = minSize
                )
                SplitDirection.VERTICAL -> constraints.copy(
                    maxHeight = firstSize.coerceAtLeast(minSize),
                    minHeight = minSize
                )
                else -> constraints
            }
            
            val secondConstraints = when (config.direction) {
                SplitDirection.HORIZONTAL -> constraints.copy(
                    maxWidth = secondSize.coerceAtLeast(minSize),
                    minWidth = minSize
                )
                SplitDirection.VERTICAL -> constraints.copy(
                    maxHeight = secondSize.coerceAtLeast(minSize),
                    minHeight = minSize
                )
                else -> constraints
            }
            
            val dividerConstraints = when (config.direction) {
                SplitDirection.HORIZONTAL -> constraints.copy(
                    maxWidth = dividerSize,
                    minWidth = dividerSize
                )
                SplitDirection.VERTICAL -> constraints.copy(
                    maxHeight = dividerSize,
                    minHeight = dividerSize
                )
                else -> constraints
            }
            
            val firstPlaceable = measurables[0].measure(firstConstraints)
            val secondPlaceable = measurables[1].measure(secondConstraints)
            val dividerPlaceable = measurables[2].measure(dividerConstraints)
            
            val layoutWidth = when (config.direction) {
                SplitDirection.HORIZONTAL -> constraints.maxWidth
                else -> maxOf(firstPlaceable.width, secondPlaceable.width, dividerPlaceable.width)
            }
            
            val layoutHeight = when (config.direction) {
                SplitDirection.VERTICAL -> constraints.maxHeight
                else -> maxOf(firstPlaceable.height, secondPlaceable.height, dividerPlaceable.height)
            }
            
            return@Layout object : MeasureResult {
                override val width = layoutWidth
                override val height = layoutHeight
                override val alignmentLines = emptyMap<AlignmentLine, Int>()
                
                override fun placeChildren() {
                    when (config.direction) {
                        SplitDirection.HORIZONTAL -> {
                            firstPlaceable.placeRelative(0, 0)
                            dividerPlaceable.placeRelative(firstSize, 0)
                            secondPlaceable.placeRelative(firstSize + dividerSize, 0)
                        }
                        SplitDirection.VERTICAL -> {
                            firstPlaceable.placeRelative(0, 0)
                            dividerPlaceable.placeRelative(0, firstSize)
                            secondPlaceable.placeRelative(0, firstSize + dividerSize)
                        }
                        else -> {
                            // رباعي (سيتم تنفيذه لاحقاً)
                        }
                    }
                }
            }
        }
    }
    
    @Composable
    private fun DefaultDivider() {
        when (LocalSplitDirection.current) {
            SplitDirection.HORIZONTAL -> {
                Divider(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(4.dp),
                    color = BaytlineColors.Dark.Outline,
                    thickness = 4.dp
                )
            }
            SplitDirection.VERTICAL -> {
                Divider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = BaytlineColors.Dark.Outline,
                    thickness = 4.dp
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .background(BaytlineColors.PrimaryYellow)
                )
            }
        }
    }
    
    // === Provider للاتجاه ===
    private val LocalSplitDirection = staticCompositionLocalOf { SplitDirection.HORIZONTAL }
    
    // === تقسيمات خاصة بـ Baytline ===
    
    @Composable
    fun EditorPreviewSplit(
        modifier: Modifier = Modifier,
        editorContent: @Composable () -> Unit,
        previewContent: @Composable () -> Unit,
        onSplitChanged: (Float) -> Unit = {}
    ) {
        val splitState = rememberSplitState(
            config = SplitConfig(
                direction = SplitDirection.HORIZONTAL,
                initialSplit = 0.6f,
                minSize = 200.dp,
                snapPoints = listOf(0.3f, 0.5f, 0.7f),
                hapticFeedback = true
            )
        )
        
        LaunchedEffect(splitState.splitRatio) {
            onSplitChanged(splitState.splitRatio)
        }
        
        SplitPanel(
            modifier = modifier,
            state = splitState,
            config = SplitConfig(direction = SplitDirection.HORIZONTAL),
            firstContent = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BaytlineColors.Dark.Surface)
                ) {
                    editorContent()
                }
            },
            secondContent = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BaytlineColors.Dark.Background)
                ) {
                    previewContent()
                }
            },
            dividerContent = {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(4.dp)
                        .background(BaytlineColors.PrimaryYellow.copy(alpha = 0.5f))
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                // معالجة السحب
                            }
                        }
                )
            }
        )
    }
    
    @Composable
    fun CodeStructureSplit(
        modifier: Modifier = Modifier,
        structureContent: @Composable () -> Unit,
        codeContent: @Composable () -> Unit,
        propertiesContent: @Composable () -> Unit = {}
    ) {
        val verticalSplitState = rememberSplitState(
            config = SplitConfig(
                direction = SplitDirection.VERTICAL,
                initialSplit = 0.2f,
                minSize = 50.dp
            )
        )
        
        val horizontalSplitState = rememberSplitState(
            config = SplitConfig(
                direction = SplitDirection.HORIZONTAL,
                initialSplit = 0.7f,
                minSize = 100.dp
            )
        )
        
        CompositionLocalProvider(LocalSplitDirection provides SplitDirection.VERTICAL) {
            SplitPanel(
                modifier = modifier,
                state = verticalSplitState,
                config = SplitConfig(direction = SplitDirection.VERTICAL)
            ) {
                // البانل العلوي (الهيكل)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(BaytlineColors.Dark.SurfaceVariant)
                ) {
                    structureContent()
                }
                
                // البانل السفلي (منقسم أفقي)
                CompositionLocalProvider(LocalSplitDirection provides SplitDirection.HORIZONTAL) {
                    SplitPanel(
                        state = horizontalSplitState,
                        config = SplitConfig(direction = SplitDirection.HORIZONTAL)
                    ) {
                        // الكود
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(BaytlineColors.Dark.Surface)
                        ) {
                            codeContent()
                        }
                        
                        // الخصائص (إذا موجود)
                        if (propertiesContent != {}) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(BaytlineColors.Dark.SurfaceVariant)
                            ) {
                                propertiesContent()
                            }
                        } else {
                            Box(modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
    
    @Composable
    fun QuadSplit(
        modifier: Modifier = Modifier,
        topLeft: @Composable () -> Unit,
        topRight: @Composable () -> Unit,
        bottomLeft: @Composable () -> Unit,
        bottomRight: @Composable () -> Unit
    ) {
        val horizontalSplitState = rememberSplitState(
            config = SplitConfig(direction = SplitDirection.HORIZONTAL)
        )
        
        val verticalSplitState1 = rememberSplitState(
            config = SplitConfig(direction = SplitDirection.VERTICAL)
        )
        
        val verticalSplitState2 = rememberSplitState(
            config = SplitConfig(direction = SplitDirection.VERTICAL)
        )
        
        Column(modifier = modifier.fillMaxSize()) {
            // الصف العلوي
            Row(modifier = Modifier.weight(1f)) {
                CompositionLocalProvider(LocalSplitDirection provides SplitDirection.VERTICAL) {
                    SplitPanel(
                        modifier = Modifier.weight(1f),
                        state = verticalSplitState1,
                        config = SplitConfig(direction = SplitDirection.VERTICAL)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(BaytlineColors.Dark.Surface)
                        ) {
                            topLeft()
                        }
                        
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(BaytlineColors.Dark.SurfaceVariant)
                        ) {
                            topRight()
                        }
                    }
                }
            }
            
            // الصف السفلي
            Row(modifier = Modifier.weight(1f)) {
                CompositionLocalProvider(LocalSplitDirection provides SplitDirection.VERTICAL) {
                    SplitPanel(
                        modifier = Modifier.weight(1f),
                        state = verticalSplitState2,
                        config = SplitConfig(direction = SplitDirection.VERTICAL)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(BaytlineColors.Dark.SurfaceVariant)
                        ) {
                            bottomLeft()
                        }
                        
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(BaytlineColors.Dark.Surface)
                        ) {
                            bottomRight()
                        }
                    }
                }
            }
        }
    }
    
    // === تقسيم ديناميكي ===
    @Composable
    fun DynamicSplit(
        modifier: Modifier = Modifier,
        panels: List<@Composable () -> Unit>,
        initialSplits: List<Float> = emptyList()
    ) {
        if (panels.size < 2) return
        
        val splitStates = remember {
            mutableStateListOf<SplitState>().apply {
                repeat(panels.size - 1) { index ->
                    val initialSplit = if (initialSplits.size > index) 
                        initialSplits[index] 
                    else 
                        1f / panels.size
                    
                    add(SplitState(SplitConfig(initialSplit = initialSplit)))
                }
            }
        }
        
        var currentDirection by remember { 
            mutableStateOf(SplitDirection.HORIZONTAL) 
        }
        
        // بناء التقسيمات بشكل متداخل
        fun buildNestedSplit(
            start: Int,
            end: Int,
            direction: SplitDirection
        ): @Composable () -> Unit {
            return if (end - start == 1) {
                panels[start]
            } else {
                val mid = (start + end) / 2
                val left = buildNestedSplit(start, mid, 
                    if (direction == SplitDirection.HORIZONTAL) 
                        SplitDirection.VERTICAL 
                    else 
                        SplitDirection.HORIZONTAL)
                val right = buildNestedSplit(mid, end, 
                    if (direction == SplitDirection.HORIZONTAL) 
                        SplitDirection.VERTICAL 
                    else 
                        SplitDirection.HORIZONTAL)
                
                {
                    CompositionLocalProvider(
                        LocalSplitDirection provides direction
                    ) {
                        SplitPanel(
                            state = splitStates[mid - 1],
                            config = SplitConfig(direction = direction)
                        ) {
                            left()
                            right()
                        }
                    }
                }
            }
        }
        
        val rootSplit = buildNestedSplit(0, panels.size, currentDirection)
        rootSplit()
    }
}