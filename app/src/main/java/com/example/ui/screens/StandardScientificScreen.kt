package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalTextInputService
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.math.NumberFormatter
import com.example.core.model.AngleMode
import com.example.core.model.CalcMode
import com.example.core.model.UserPreferences
import com.example.data.FeedbackHelper
import com.example.data.local.UserConstant
import com.example.ui.components.CalcKey
import com.example.ui.components.CalcKeyVariant
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.CalculatorUiState

@Composable
fun StandardScientificScreen(
    uiState: CalculatorUiState,
    prefs: UserPreferences,
    constants: List<UserConstant>,
    feedbackHelper: FeedbackHelper,
    onExpressionChange: (TextFieldValue) -> Unit,
    onInsertToken: (String, Boolean) -> Unit,
    onSmartParen: () -> Unit,
    onToggleSign: () -> Unit,
    onBackspace: () -> Unit,
    onClearAll: () -> Unit,
    onEvaluate: () -> Unit,
    onPaste: (String) -> Unit,
    onCopyFeedback: (String) -> Unit,
    onAngleModeChange: (AngleMode) -> Unit,
    onToggleSecond: () -> Unit,
    onMemoryClear: () -> Unit,
    onMemoryRecall: () -> Unit,
    onMemoryAdd: () -> Unit,
    onMemorySub: () -> Unit,
    onMemoryStore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val haptic: (Boolean) -> Unit = { heavy ->
        feedbackHelper.performKeyFeedback(view, prefs.hapticsEnabled, prefs.soundEnabled, heavy)
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 600.dp
        val showSciPanel = uiState.activeMode == CalcMode.SCIENTIFIC || isWide

        if (isWide) {
            // Landscape / Tablet side-by-side layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CalculatorDisplayCard(
                    uiState = uiState,
                    prefs = prefs,
                    showAngleMode = true,
                    onExpressionChange = onExpressionChange,
                    onAngleModeChange = {
                        haptic(false)
                        onAngleModeChange(it)
                    },
                    onCopy = onCopyFeedback,
                    onPaste = onPaste,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.32f)
                )
                MemoryAndConstantsRow(
                    memoryActive = uiState.memoryValue != null,
                    constants = constants,
                    onMemoryClear = { haptic(false); onMemoryClear() },
                    onMemoryRecall = { haptic(false); onMemoryRecall() },
                    onMemoryAdd = { haptic(false); onMemoryAdd() },
                    onMemorySub = { haptic(false); onMemorySub() },
                    onMemoryStore = { haptic(false); onMemoryStore() },
                    onInsertConstant = { name -> haptic(false); onInsertToken(name, false) }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.68f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ScientificKeypadGrid(
                        isSecond = uiState.isSecondShift,
                        onToggleSecond = { haptic(false); onToggleSecond() },
                        onInsert = { tok -> haptic(false); onInsertToken(tok, false) },
                        modifier = Modifier
                            .weight(0.48f)
                            .fillMaxHeight()
                    )
                    StandardKeypadGrid(
                        decimalChar = NumberFormatter.decimalSeparator(prefs.numberFormatStyle),
                        onInsert = { tok, fresh -> haptic(false); onInsertToken(tok, fresh) },
                        onSmartParen = { haptic(false); onSmartParen() },
                        onToggleSign = { haptic(false); onToggleSign() },
                        onBackspace = { haptic(false); onBackspace() },
                        onClear = { haptic(true); onClearAll() },
                        onEvaluate = { haptic(true); onEvaluate() },
                        modifier = Modifier
                            .weight(0.52f)
                            .fillMaxHeight()
                    )
                }
            }
        } else {
            // Compact portrait layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CalculatorDisplayCard(
                    uiState = uiState,
                    prefs = prefs,
                    showAngleMode = showSciPanel,
                    onExpressionChange = onExpressionChange,
                    onAngleModeChange = {
                        haptic(false)
                        onAngleModeChange(it)
                    },
                    onCopy = onCopyFeedback,
                    onPaste = onPaste,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(if (showSciPanel) 0.24f else 0.30f)
                )

                MemoryAndConstantsRow(
                    memoryActive = uiState.memoryValue != null,
                    constants = constants,
                    onMemoryClear = { haptic(false); onMemoryClear() },
                    onMemoryRecall = { haptic(false); onMemoryRecall() },
                    onMemoryAdd = { haptic(false); onMemoryAdd() },
                    onMemorySub = { haptic(false); onMemorySub() },
                    onMemoryStore = { haptic(false); onMemoryStore() },
                    onInsertConstant = { name -> haptic(false); onInsertToken(name, false) }
                )

                if (showSciPanel) {
                    ScientificKeypadGrid(
                        isSecond = uiState.isSecondShift,
                        onToggleSecond = { haptic(false); onToggleSecond() },
                        onInsert = { tok -> haptic(false); onInsertToken(tok, false) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.30f)
                    )
                }

                StandardKeypadGrid(
                    decimalChar = NumberFormatter.decimalSeparator(prefs.numberFormatStyle),
                    onInsert = { tok, fresh -> haptic(false); onInsertToken(tok, fresh) },
                    onSmartParen = { haptic(false); onSmartParen() },
                    onToggleSign = { haptic(false); onToggleSign() },
                    onBackspace = { haptic(false); onBackspace() },
                    onClear = { haptic(true); onClearAll() },
                    onEvaluate = { haptic(true); onEvaluate() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(if (showSciPanel) 0.46f else 0.70f)
                )
            }
        }
    }
}

@Suppress("DEPRECATION")
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalculatorDisplayCard(
    uiState: CalculatorUiState,
    prefs: UserPreferences,
    showAngleMode: Boolean,
    onExpressionChange: (TextFieldValue) -> Unit,
    onAngleModeChange: (AngleMode) -> Unit,
    onCopy: (String) -> Unit,
    onPaste: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val cs = MaterialTheme.colorScheme
    val exprLen = uiState.expressionField.text.length
    val dynamicFontSize = when {
        exprLen <= 10 -> 42.sp
        exprLen <= 15 -> 34.sp
        exprLen <= 22 -> 26.sp
        else -> 21.sp
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLowest,
        tonalElevation = 2.dp,
        modifier = modifier
            .combinedClickable(
                onClick = {
                    val toCopy = uiState.previewResult.ifEmpty { uiState.expressionField.text }
                    if (toCopy.isNotEmpty()) {
                        clipboard.setText(AnnotatedString(toCopy))
                        onCopy("Copied $toCopy")
                    }
                },
                onLongClick = {
                    val clip = clipboard.getText()?.text
                    if (!clip.isNullOrBlank()) onPaste(clip)
                }
            )
            .testTag("calculator_display")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top micro-header: Angle mode, memory badge, copy/paste icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (showAngleMode) {
                        AngleMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.angleMode == mode,
                                onClick = { onAngleModeChange(mode) },
                                label = {
                                    Text(
                                        mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = cs.secondaryContainer,
                                    selectedLabelColor = cs.onSecondaryContainer
                                ),
                                modifier = Modifier.testTag("angle_${mode.label.lowercase()}")
                            )
                        }
                    }
                    if (uiState.memoryValue != null) {
                        Surface(
                            shape = CircleShape,
                            color = cs.secondaryContainer
                        ) {
                            Text(
                                text = "M",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row {
                    IconButton(
                        onClick = {
                            val clip = clipboard.getText()?.text
                            if (!clip.isNullOrBlank()) onPaste(clip)
                        },
                        modifier = Modifier.testTag("paste_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentPaste,
                            contentDescription = stringResource(R.string.action_paste),
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            val toCopy = uiState.previewResult.ifEmpty { uiState.expressionField.text }
                            if (toCopy.isNotEmpty()) {
                                clipboard.setText(AnnotatedString(toCopy))
                                onCopy("Copied $toCopy")
                            }
                        },
                        modifier = Modifier.testTag("copy_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.cd_copy_result),
                            tint = cs.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Previous expression breadcrumb
            if (uiState.lastEvaluatedExpression.isNotEmpty()) {
                Text(
                    text = "${uiState.lastEvaluatedExpression} =",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Spacer(modifier = Modifier.height(4.dp))
            }

            // Main cursor-editable expression input (soft keyboard suppressed)
            CompositionLocalProvider(LocalTextInputService provides null) {
                BasicTextField(
                    value = uiState.expressionField,
                    onValueChange = onExpressionChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = dynamicFontSize,
                        fontWeight = FontWeight.Medium,
                        color = if (uiState.errorMessage != null) cs.error else cs.onSurface,
                        textAlign = TextAlign.End,
                        fontFeatureSettings = "tnum"
                    ),
                    cursorBrush = SolidColor(cs.primary),
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            if (uiState.expressionField.text.isEmpty()) {
                                Text(
                                    text = "0",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 42.sp,
                                    color = cs.onSurfaceVariant.copy(alpha = 0.4f),
                                    textAlign = TextAlign.End
                                )
                            }
                            inner()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expression_input")
                )
            }

            // Live preview or error feedback
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 24.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.errorMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Text(
                        text = uiState.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.error,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("error_text")
                    )
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.errorMessage == null && uiState.previewResult.isNotEmpty(),
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Text(
                        text = "= ${uiState.previewResult}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                        color = cs.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("preview_result")
                    )
                }
            }
        }
    }
}

@Composable
private fun MemoryAndConstantsRow(
    memoryActive: Boolean,
    constants: List<UserConstant>,
    onMemoryClear: () -> Unit,
    onMemoryRecall: () -> Unit,
    onMemoryAdd: () -> Unit,
    onMemorySub: () -> Unit,
    onMemoryStore: () -> Unit,
    onInsertConstant: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val memItems = listOf(
            Triple("MC", memoryActive, onMemoryClear),
            Triple("MR", memoryActive, onMemoryRecall),
            Triple("M+", true, onMemoryAdd),
            Triple("M−", true, onMemorySub),
            Triple("MS", true, onMemoryStore)
        )
        memItems.forEach { (label, enabled, action) ->
            Surface(
                onClick = action,
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                color = if (label == "MR" && memoryActive) cs.secondaryContainer else cs.surfaceContainer,
                contentColor = if (enabled) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("mem_${label.lowercase()}")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (constants.isNotEmpty()) {
            Spacer(modifier = Modifier.width(4.dp))
            constants.forEach { c ->
                AssistChip(
                    onClick = { onInsertConstant(c.name) },
                    label = {
                        Text(
                            text = c.name,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = cs.primaryContainer.copy(alpha = 0.55f),
                        labelColor = cs.onPrimaryContainer
                    ),
                    modifier = Modifier.testTag("const_chip_${c.name}")
                )
            }
        }
    }
}

@Composable
private fun ScientificKeypadGrid(
    isSecond: Boolean,
    onToggleSecond: () -> Unit,
    onInsert: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CalcKey(
                label = "2nd",
                onClick = onToggleSecond,
                variant = if (isSecond) CalcKeyVariant.ACTIVE_TOGGLE else CalcKeyVariant.UTILITY,
                fontSize = 14.sp,
                cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                tag = "sci_2nd"
            )
            CalcKey(
                label = if (isSecond) "asin" else "sin",
                onClick = { onInsert(if (isSecond) "asin(" else "sin(") },
                variant = CalcKeyVariant.FUNCTION, fontSize = 14.sp, cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CalcKey(
                label = if (isSecond) "acos" else "cos",
                onClick = { onInsert(if (isSecond) "acos(" else "cos(") },
                variant = CalcKeyVariant.FUNCTION, fontSize = 14.sp, cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CalcKey(
                label = if (isSecond) "atan" else "tan",
                onClick = { onInsert(if (isSecond) "atan(" else "tan(") },
                variant = CalcKeyVariant.FUNCTION, fontSize = 14.sp, cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CalcKey(
                label = if (isSecond) "sinh" else "ln",
                onClick = { onInsert(if (isSecond) "sinh(" else "ln(") },
                variant = CalcKeyVariant.FUNCTION, fontSize = 14.sp, cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CalcKey(
                label = if (isSecond) "cosh" else "log₁₀",
                onClick = { onInsert(if (isSecond) "cosh(" else "log10(") },
                variant = CalcKeyVariant.FUNCTION, fontSize = 13.sp, cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CalcKey(
                label = if (isSecond) "tanh" else "log₂",
                onClick = { onInsert(if (isSecond) "tanh(" else "log2(") },
                variant = CalcKeyVariant.FUNCTION, fontSize = 13.sp, cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CalcKey(
                label = if (isSecond) "x³" else "x²",
                onClick = { onInsert(if (isSecond) "³" else "²") },
                variant = CalcKeyVariant.FUNCTION, fontSize = 15.sp, cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CalcKey(
                label = if (isSecond) "ⁿ√x" else "xʸ",
                onClick = { onInsert(if (isSecond) "nrt(" else "^(") },
                variant = CalcKeyVariant.FUNCTION, fontSize = 14.sp, cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CalcKey(
                label = if (isSecond) "∛" else "√",
                onClick = { onInsert(if (isSecond) "∛(" else "√(") },
                variant = CalcKeyVariant.FUNCTION, fontSize = 17.sp, cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CalcKey(
                label = if (isSecond) "10ˣ" else "eˣ",
                onClick = { onInsert(if (isSecond) "10^(" else "exp(") },
                variant = CalcKeyVariant.FUNCTION, fontSize = 14.sp, cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CalcKey(
                label = "|x|",
                onClick = { onInsert("abs(") },
                variant = CalcKeyVariant.FUNCTION, fontSize = 14.sp, cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CalcKey(
                label = "n!",
                onClick = { onInsert("!") },
                variant = CalcKeyVariant.FUNCTION, fontSize = 14.sp, cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CalcKey(
                label = "π",
                onClick = { onInsert("π") },
                variant = CalcKeyVariant.FUNCTION, fontSize = 17.sp, cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            CalcKey(
                label = "e",
                onClick = { onInsert("e") },
                variant = CalcKeyVariant.FUNCTION, fontSize = 16.sp, cornerRadius = 14.dp,
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun StandardKeypadGrid(
    decimalChar: Char,
    onInsert: (String, Boolean) -> Unit,
    onSmartParen: () -> Unit,
    onToggleSign: () -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEvaluate: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalcKey("AC", onClick = onClear, variant = CalcKeyVariant.UTILITY, fontSize = 19.sp, modifier = Modifier.weight(1f).fillMaxHeight(), tag = "key_ac")
            CalcKey("( )", onClick = onSmartParen, variant = CalcKeyVariant.FUNCTION, fontSize = 19.sp, modifier = Modifier.weight(1f).fillMaxHeight(), tag = "key_paren")
            CalcKey("%", onClick = { onInsert("%", false) }, variant = CalcKeyVariant.FUNCTION, fontSize = 21.sp, modifier = Modifier.weight(1f).fillMaxHeight(), tag = "key_percent")
            CalcKey("÷", onClick = { onInsert("÷", false) }, variant = CalcKeyVariant.OPERATOR, fontSize = 28.sp, modifier = Modifier.weight(1f).fillMaxHeight(), tag = "key_div")
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalcKey("7", onClick = { onInsert("7", true) }, useMono = true, modifier = Modifier.weight(1f).fillMaxHeight())
            CalcKey("8", onClick = { onInsert("8", true) }, useMono = true, modifier = Modifier.weight(1f).fillMaxHeight())
            CalcKey("9", onClick = { onInsert("9", true) }, useMono = true, modifier = Modifier.weight(1f).fillMaxHeight())
            CalcKey("×", onClick = { onInsert("×", false) }, variant = CalcKeyVariant.OPERATOR, fontSize = 26.sp, modifier = Modifier.weight(1f).fillMaxHeight(), tag = "key_mul")
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalcKey("4", onClick = { onInsert("4", true) }, useMono = true, modifier = Modifier.weight(1f).fillMaxHeight())
            CalcKey("5", onClick = { onInsert("5", true) }, useMono = true, modifier = Modifier.weight(1f).fillMaxHeight())
            CalcKey("6", onClick = { onInsert("6", true) }, useMono = true, modifier = Modifier.weight(1f).fillMaxHeight())
            CalcKey("−", onClick = { onInsert("−", false) }, variant = CalcKeyVariant.OPERATOR, fontSize = 28.sp, modifier = Modifier.weight(1f).fillMaxHeight(), tag = "key_sub")
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalcKey("1", onClick = { onInsert("1", true) }, useMono = true, modifier = Modifier.weight(1f).fillMaxHeight())
            CalcKey("2", onClick = { onInsert("2", true) }, useMono = true, modifier = Modifier.weight(1f).fillMaxHeight())
            CalcKey("3", onClick = { onInsert("3", true) }, useMono = true, modifier = Modifier.weight(1f).fillMaxHeight())
            CalcKey("+", onClick = { onInsert("+", false) }, variant = CalcKeyVariant.OPERATOR, fontSize = 26.sp, modifier = Modifier.weight(1f).fillMaxHeight(), tag = "key_add")
        }
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalcKey("+/−", onClick = onToggleSign, variant = CalcKeyVariant.FUNCTION, fontSize = 18.sp, modifier = Modifier.weight(1f).fillMaxHeight(), tag = "key_sign")
            CalcKey("0", onClick = { onInsert("0", true) }, useMono = true, modifier = Modifier.weight(1f).fillMaxHeight())
            CalcKey(
                label = decimalChar.toString(),
                onClick = { onInsert(".", true) },
                useMono = true,
                modifier = Modifier.weight(1f).fillMaxHeight(),
                tag = "key_decimal"
            )
            // Combined compact backspace/equals split or dedicated top? Let's put backspace nicely with equals!
            Row(modifier = Modifier.weight(1f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = onBackspace,
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainer,
                    contentColor = cs.onSurfaceVariant,
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                        .testTag("key_backspace")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Backspace,
                            contentDescription = stringResource(R.string.cd_backspace),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                CalcKey(
                    label = "=",
                    onClick = onEvaluate,
                    variant = CalcKeyVariant.EQUALS,
                    fontSize = 26.sp,
                    cornerRadius = 16.dp,
                    modifier = Modifier.weight(0.55f).fillMaxHeight(),
                    tag = "key_equals"
                )
            }
        }
    }
}
