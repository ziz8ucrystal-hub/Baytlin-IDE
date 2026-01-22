package baytline.io.FrontStage.Designs.Components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import baytline.io.FrontStage.Designs.BaytlineColors
import baytline.io.FrontStage.Designs.Icons.IconManager
import baytline.io.FrontStage.Effects.SoundEffect.SoundPlayer

/**
 * حقل إدخال Baytline مخصص (SBDP Style)
 * مرتبط بـ Effects, BackStage, Icons
 */
@Composable
fun BaytlineInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    type: InputType = InputType.TEXT,
    label: String? = null,
    placeholder: String = "",
    leadingIcon: IconManager.IconType? = null,
    trailingIcon: IconManager.IconType? = null,
    onTrailingIconClick: () -> Unit = {},
    isError: Boolean = false,
    errorMessage: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    // اتصال SBDP مع BackStage
    backStageValidator: ((String) -> Boolean)? = null,
    onBackStageValidation: (Boolean) -> Unit = {},
    autoCompleteSource: List<String> = emptyList()
) {
    val context = LocalContext.current
    val soundPlayer = remember { SoundPlayer.getInstance(context) }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    
    var showAutoComplete by remember { mutableStateOf(false) }
    var filteredSuggestions by remember { mutableStateOf(emptyList<String>()) }
    
    // التحقق من BackStage إذا وجد validator
    LaunchedEffect(value) {
        backStageValidator?.let { validator ->
            val isValid = validator(value)
            onBackStageValidation(isValid)
        }
    }
    
    // تصفية الاقتراحات التلقائية
    LaunchedEffect(value, autoCompleteSource) {
        if (value.isNotEmpty() && autoCompleteSource.isNotEmpty()) {
            filteredSuggestions = autoCompleteSource.filter {
                it.contains(value, ignoreCase = true)
            }.take(5)
            showAutoComplete = filteredSuggestions.isNotEmpty()
        } else {
            showAutoComplete = false
        }
    }
    
    Column(modifier = modifier) {
        // حاوية الحقل
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    color = BaytlineColors.dynamicColor(
                        light = BaytlineColors.Light.Surface,
                        dark = BaytlineColors.Dark.SurfaceVariant
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
                .border(
                    width = 2.dp,
                    color = when {
                        isError -> BaytlineColors.Status.Error
                        isFocused -> BaytlineColors.PrimaryYellow
                        else -> Color.Transparent
                    },
                    shape = RoundedCornerShape(12.dp)
                )
                .drawWithCache {
                    if (isFocused) {
                        onDrawWithContent {
                            drawContent()
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        BaytlineColors.PrimaryYellow.copy(alpha = 0.3f),
                                        Color.Transparent
                                    )
                                ),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(12f),
                                style = Stroke(width = 2f)
                            )
                        }
                    } else {
                        onDrawWithContent {
                            drawContent()
                        }
                    }
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // أيقونة البداية
                leadingIcon?.let { icon ->
                    IconManager.BaytlineIcon(
                        type = icon,
                        config = IconManager.IconConfig(
                            size = 20.dp,
                            tint = if (isFocused) BaytlineColors.PrimaryYellow 
                                  else BaytlineColors.Dark.OnSurfaceVariant
                        ),
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
                
                // محتوى الحقل
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    label?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isFocused) BaytlineColors.PrimaryYellow 
                                  else BaytlineColors.Dark.OnSurfaceVariant
                        )
                    }
                    
                    BasicTextField(
                        value = value,
                        onValueChange = { newValue ->
                            // تشغيل صوت الكتابة (SBDP Link)
                            if (newValue.length > value.length) {
                                soundPlayer.playSound(SoundPlayer.SoundType.TYPE)
                            }
                            
                            onValueChange(newValue)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged {
                                if (it.isFocused) {
                                    soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                                }
                            },
                        enabled = enabled,
                        readOnly = readOnly,
                        singleLine = singleLine,
                        maxLines = maxLines,
                        textStyle = TextStyle(
                            color = BaytlineColors.dynamicColor(
                                light = BaytlineColors.PrimaryBlack,
                                dark = BaytlineColors.PrimaryWhite
                            ),
                            fontSize = MaterialTheme.typography.bodyMedium.fontSize
                        ),
                        visualTransformation = visualTransformation,
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        interactionSource = interactionSource,
                        cursorBrush = SolidColor(BaytlineColors.PrimaryYellow),
                        decorationBox = { innerTextField ->
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = BaytlineColors.Dark.OnSurfaceVariant
                                )
                            }
                            innerTextField()
                        }
                    )
                }
                
                // أيقونة النهاية
                trailingIcon?.let { icon ->
                    IconButton(
                        onClick = {
                            soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                            onTrailingIconClick()
                        },
                        modifier = Modifier.size(24.dp)
                    ) {
                        IconManager.BaytlineIcon(
                            type = icon,
                            config = IconManager.IconConfig(
                                size = 20.dp,
                                tint = if (isFocused) BaytlineColors.PrimaryYellow 
                                      else BaytlineColors.Dark.OnSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
        
        // رسالة الخطأ
        errorMessage?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.labelSmall,
                color = BaytlineColors.Status.Error,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
        
        // الاقتراحات التلقائية
        if (showAutoComplete) {
            AutoCompleteSuggestions(
                suggestions = filteredSuggestions,
                onSuggestionClick = { suggestion ->
                    soundPlayer.playSound(SoundPlayer.SoundType.CLICK)
                    onValueChange(suggestion)
                    showAutoComplete = false
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AutoCompleteSuggestions(
    suggestions: List<String>,
    onSuggestionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.padding(top = 4.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = BaytlineColors.dynamicColor(
                light = BaytlineColors.Light.Surface,
                dark = BaytlineColors.Dark.Surface
            )
        ),
        elevation = 4.dp
    ) {
        Column {
            suggestions.forEachIndexed { index, suggestion ->
                Text(
                    text = suggestion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = BaytlineColors.dynamicColor(
                        light = BaytlineColors.PrimaryBlack,
                        dark = BaytlineColors.PrimaryWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSuggestionClick(suggestion) }
                        .padding(vertical = 8.dp, horizontal = 16.dp)
                )
                
                if (index < suggestions.size - 1) {
                    Divider(
                        thickness = 0.5.dp,
                        color = BaytlineColors.Dark.Outline,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

// === أنماط الإدخال ===
enum class InputType {
    TEXT,           // نص عادي
    EMAIL,          # بريد إلكتروني
    PASSWORD,       # كلمة مرور
    NUMBER,         # أرقام
    PHONE,          # هاتف
    URL,            # رابط
    CODE            # كود برمجي
}

// === حقول BackStage المخصصة ===
@Composable
fun CodeEditorInput(
    value: String,
    onValueChange: (String) -> Unit,
    language: CodeLanguage = CodeLanguage.JAVASCRIPT,
    showLineNumbers: Boolean = true,
    modifier: Modifier = Modifier
) {
    var lineCount by remember { mutableStateOf(1) }
    
    LaunchedEffect(value) {
        lineCount = value.lines().size
    }
    
    Box(modifier = modifier) {
        if (showLineNumbers) {
            LineNumbersColumn(
                lineCount = lineCount,
                modifier = Modifier
                    .fillMaxHeight()
                    .width(40.dp)
            )
        }
        
        BaytlineInput(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxSize()
                .padding(start = if (showLineNumbers) 40.dp else 0.dp),
            type = InputType.CODE,
            placeholder = "اكتب كودك هنا...",
            singleLine = false,
            maxLines = 20,
            keyboardOptions = KeyboardOptions(
                autoCorrect = false,
                keyboardType = KeyboardType.Ascii
            ),
            visualTransformation = CodeTransformation(language)
        )
    }
}

@Composable
private fun LineNumbersColumn(
    lineCount: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(BaytlineColors.Dark.SurfaceVariant)
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.Top
    ) {
        repeat(lineCount) { index ->
            Text(
                text = "${index + 1}",
                style = MaterialTheme.typography.codeSmall,
                color = BaytlineColors.Dark.OnSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp, horizontal = 8.dp)
            )
        }
    }
}

enum class CodeLanguage {
    JAVASCRIPT, PYTHON, JAVA, KOTLIN, HTML, CSS
}

class CodeTransformation(private val language: CodeLanguage) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        // يمكن إضافة تمييز الصيغة هنا
        return TransformedText(text, OffsetMapping.Identity)
    }
}