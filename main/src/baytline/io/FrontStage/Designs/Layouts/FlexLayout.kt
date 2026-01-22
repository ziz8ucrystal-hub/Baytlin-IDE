package baytline.io.FrontStage.Designs.layouts

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import baytline.io.FrontStage.Designs.BaytlineColors

/**
 * تخطيط مرن (Flexbox-like) لـ Baytline IDE (SBDP Style)
 * مرتبط بـ Components و Animations
 */
object FlexLayout {
    
    // === اتجاهات التخطيط ===
    enum class Direction {
        ROW,        // أفقي
        COLUMN,     // عمودي
        ROW_REVERSE,// أفقي معكوس
        COLUMN_REVERSE // عمودي معكوس
    }
    
    // === محاذاة المحتوى ===
    enum class ContentAlignment {
        START,      // البداية
        CENTER,     // المنتصف
        END,        // النهاية
        SPACE_BETWEEN, // فراغ بين
        SPACE_AROUND,  // فراغ حول
        SPACE_EVENLY   // فراغ متساوي
    }
    
    // === تكوين التخطيط ===
    data class FlexConfig(
        val direction: Direction = Direction.ROW,
        val alignment: ContentAlignment = ContentAlignment.START,
        val spacing: Dp = 8.dp,
        val wrap: Boolean = false,
        val maxLines: Int = Int.MAX_VALUE,
        val fillParent: Boolean = false,
        val animated: Boolean = true
    )
    
    // === Composable للـ FlexLayout ===
    @Composable
    fun FlexContainer(
        modifier: Modifier = Modifier,
        config: FlexConfig = FlexConfig(),
        content: @Composable () -> Unit
    ) {
        var containerSize by remember { mutableStateOf(IntSize.Zero) }
        
        Layout(
            content = content,
            modifier = modifier
                .fillMaxSize(if (config.fillParent) 1f else 0f)
                .onGloballyPositioned { coordinates ->
                    containerSize = coordinates.size
                }
        ) { measurables, constraints ->
            when (config.direction) {
                Direction.ROW, Direction.ROW_REVERSE -> 
                    layoutRow(measurables, constraints, config, containerSize)
                Direction.COLUMN, Direction.COLUMN_REVERSE -> 
                    layoutColumn(measurables, constraints, config, containerSize)
            }
        }
    }
    
    // === تخطيط أفقي ===
    private fun layoutRow(
        measurables: List<Measurable>,
        constraints: Constraints,
        config: FlexConfig,
        containerSize: IntSize
    ): MeasureResult {
        val spacing = config.spacing.roundToPx()
        val placeables = measurables.map { it.measure(constraints) }
        
        val totalWidth = placeables.sumOf { it.width } + spacing * (placeables.size - 1)
        val maxHeight = placeables.maxOfOrNull { it.height } ?: 0
        
        val layoutWidth = if (config.fillParent) constraints.maxWidth else totalWidth
        val layoutHeight = if (config.fillParent) constraints.maxHeight else maxHeight
        
        return object : MeasureResult {
            override val width = layoutWidth
            override val height = layoutHeight
            override val alignmentLines = emptyMap<AlignmentLine, Int>()
            
            override fun placeChildren() {
                var x = when (config.alignment) {
                    ContentAlignment.START -> 0
                    ContentAlignment.CENTER -> (layoutWidth - totalWidth) / 2
                    ContentAlignment.END -> layoutWidth - totalWidth
                    ContentAlignment.SPACE_BETWEEN -> 0
                    ContentAlignment.SPACE_AROUND -> spacing / 2
                    ContentAlignment.SPACE_EVENLY -> spacing
                    else -> 0
                }
                
                val direction = if (config.direction == Direction.ROW_REVERSE) -1 else 1
                
                placeables.forEachIndexed { index, placeable ->
                    val y = when (config.alignment) {
                        ContentAlignment.START, ContentAlignment.SPACE_BETWEEN,
                        ContentAlignment.SPACE_AROUND, ContentAlignment.SPACE_EVENLY -> 0
                        ContentAlignment.CENTER -> (layoutHeight - placeable.height) / 2
                        ContentAlignment.END -> layoutHeight - placeable.height
                        else -> 0
                    }
                    
                    placeable.placeRelative(
                        x = if (direction == 1) x else layoutWidth - x - placeable.width,
                        y = y
                    )
                    
                    x += placeable.width + spacing
                }
            }
        }
    }
    
    // === تخطيط عمودي ===
    private fun layoutColumn(
        measurables: List<Measurable>,
        constraints: Constraints,
        config: FlexConfig,
        containerSize: IntSize
    ): MeasureResult {
        val spacing = config.spacing.roundToPx()
        val placeables = measurables.map { it.measure(constraints) }
        
        val totalHeight = placeables.sumOf { it.height } + spacing * (placeables.size - 1)
        val maxWidth = placeables.maxOfOrNull { it.width } ?: 0
        
        val layoutWidth = if (config.fillParent) constraints.maxWidth else maxWidth
        val layoutHeight = if (config.fillParent) constraints.maxHeight else totalHeight
        
        return object : MeasureResult {
            override val width = layoutWidth
            override val height = layoutHeight
            override val alignmentLines = emptyMap<AlignmentLine, Int>()
            
            override fun placeChildren() {
                var y = when (config.alignment) {
                    ContentAlignment.START -> 0
                    ContentAlignment.CENTER -> (layoutHeight - totalHeight) / 2
                    ContentAlignment.END -> layoutHeight - totalHeight
                    ContentAlignment.SPACE_BETWEEN -> 0
                    ContentAlignment.SPACE_AROUND -> spacing / 2
                    ContentAlignment.SPACE_EVENLY -> spacing
                    else -> 0
                }
                
                val direction = if (config.direction == Direction.COLUMN_REVERSE) -1 else 1
                
                placeables.forEachIndexed { index, placeable ->
                    val x = when (config.alignment) {
                        ContentAlignment.START, ContentAlignment.SPACE_BETWEEN,
                        ContentAlignment.SPACE_AROUND, ContentAlignment.SPACE_EVENLY -> 0
                        ContentAlignment.CENTER -> (layoutWidth - placeable.width) / 2
                        ContentAlignment.END -> layoutWidth - placeable.width
                        else -> 0
                    }
                    
                    placeable.placeRelative(
                        x = x,
                        y = if (direction == 1) y else layoutHeight - y - placeable.height
                    )
                    
                    y += placeable.height + spacing
                }
            }
        }
    }
    
    // === تخطيطات خاصة بـ Baytline ===
    
    @Composable
    fun BaytlineToolbar(
        modifier: Modifier = Modifier,
        startContent: @Composable () -> Unit = {},
        centerContent: @Composable () -> Unit = {},
        endContent: @Composable () -> Unit = {}
    ) {
        FlexContainer(
            modifier = modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(BaytlineColors.Dark.Surface),
            config = FlexConfig(
                direction = Direction.ROW,
                alignment = ContentAlignment.SPACE_BETWEEN,
                fillParent = true
            )
        ) {
            // المحتوى اليساري
            Box(modifier = Modifier.weight(1f)) {
                startContent()
            }
            
            // المحتوى المركزي
            Box(modifier = Modifier.weight(2f), contentAlignment = Alignment.Center) {
                centerContent()
            }
            
            // المحتوى الأيمن
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                endContent()
            }
        }
    }
    
    @Composable
    fun CodeEditorLayout(
        modifier: Modifier = Modifier,
        lineNumbers: @Composable () -> Unit,
        editor: @Composable () -> Unit,
        sidebar: @Composable () -> Unit = {}
    ) {
        FlexContainer(
            modifier = modifier.fillMaxSize(),
            config = FlexConfig(
                direction = Direction.ROW,
                spacing = 0.dp,
                fillParent = true
            )
        ) {
            // أرقام الأسطر
            Box(
                modifier = Modifier
                    .width(60.dp)
                    .fillMaxHeight()
                    .background(BaytlineColors.Dark.SurfaceVariant)
            ) {
                lineNumbers()
            }
            
            // المحرر
            Box(
                modifier = Modifier
                    .weight(3f)
                    .fillMaxHeight()
            ) {
                editor()
            }
            
            // الشريط الجانبي (إذا موجود)
            if (sidebar != {}) {
                Box(
                    modifier = Modifier
                        .width(200.dp)
                        .fillMaxHeight()
                        .background(BaytlineColors.Dark.Surface)
                ) {
                    sidebar()
                }
            }
        }
    }
    
    @Composable
    fun PreviewSplitLayout(
        modifier: Modifier = Modifier,
        codeSection: @Composable () -> Unit,
        previewSection: @Composable () -> Unit,
        splitRatio: Float = 0.5f
    ) {
        FlexContainer(
            modifier = modifier.fillMaxSize(),
            config = FlexConfig(
                direction = Direction.ROW,
                spacing = 0.dp,
                fillParent = true
            )
        ) {
            // قسم الكود
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(splitRatio)
            ) {
                codeSection()
            }
            
            // قسم المعاينة
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(1f - splitRatio)
            ) {
                previewSection()
            }
        }
    }
    
    // === تخطيط متجاوب ===
    @Composable
    fun ResponsiveLayout(
        modifier: Modifier = Modifier,
        breakpoint: Dp = 600.dp,
        compactContent: @Composable () -> Unit,
        expandedContent: @Composable () -> Unit
    ) {
        val configuration = LocalConfiguration.current
        val screenWidth = configuration.screenWidthDp.dp
        
        Box(modifier = modifier.fillMaxSize()) {
            if (screenWidth < breakpoint) {
                compactContent()
            } else {
                expandedContent()
            }
        }
    }
}