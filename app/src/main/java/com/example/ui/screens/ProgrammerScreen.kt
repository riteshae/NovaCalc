package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.math.BitwiseOp
import com.example.core.math.ProgrammerEngine
import com.example.core.model.ProgrammerBase
import com.example.core.model.UserPreferences
import com.example.core.model.WordSize
import com.example.data.FeedbackHelper
import com.example.ui.components.CalcKey
import com.example.ui.components.CalcKeyVariant
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.CalculatorUiState

@Composable
fun ProgrammerScreen(
    uiState: CalculatorUiState,
    prefs: UserPreferences,
    feedbackHelper: FeedbackHelper,
    onBaseChange: (ProgrammerBase) -> Unit,
    onWordSizeChange: (WordSize) -> Unit,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onBinaryOp: (BitwiseOp) -> Unit,
    onNot: () -> Unit,
    onEquals: () -> Unit,
    onToggleBit: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val cs = MaterialTheme.colorScheme
    val haptic: (Boolean) -> Unit = { heavy ->
        feedbackHelper.performKeyFeedback(view, prefs.hapticsEnabled, prefs.soundEnabled, heavy)
    }

    var showBitGrid by remember { mutableStateOf(false) }
    val value = uiState.programmerValue
    val wordSize = prefs.wordSize
    val base = prefs.programmerBase

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Word size & bit-grid toggle bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                WordSize.entries.forEach { ws ->
                    FilterChip(
                        selected = wordSize == ws,
                        onClick = { haptic(false); onWordSizeChange(ws) },
                        label = {
                            Text(ws.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cs.secondaryContainer,
                            selectedLabelColor = cs.onSecondaryContainer
                        ),
                        modifier = Modifier.testTag("wordsize_${ws.label.lowercase()}")
                    )
                }
            }
            FilterChip(
                selected = showBitGrid,
                onClick = { haptic(false); showBitGrid = !showBitGrid },
                leadingIcon = { Icon(Icons.Outlined.GridView, contentDescription = null, modifier = Modifier.size(16.dp)) },
                label = { Text("Bits", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.testTag("toggle_bit_grid")
            )
        }

        // Base readout card (HEX / DEC / OCT / BIN) + ASCII inspector
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cs.surfaceContainerLowest,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (uiState.programmerPendingOp != null && uiState.programmerAccumulator != null) {
                    Text(
                        text = "${ProgrammerEngine.formatCompact(uiState.programmerAccumulator, base, wordSize)} ${uiState.programmerPendingOp.label}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        color = cs.primary
                    )
                }
                if (uiState.programmerError != null) {
                    Text(
                        text = uiState.programmerError,
                        style = MaterialTheme.typography.labelMedium,
                        color = cs.error
                    )
                }
                ProgrammerBase.entries.forEach { b ->
                    val selected = b == base
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) cs.primaryContainer.copy(alpha = 0.45f) else cs.surfaceContainerLowest)
                            .clickable { haptic(false); onBaseChange(b) }
                            .heightIn(min = 40.dp)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("base_${b.label.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = b.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) cs.primary else cs.onSurfaceVariant,
                            modifier = Modifier.width(34.dp)
                        )
                        Text(
                            text = ProgrammerEngine.formatValue(value, b, wordSize),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = if (selected) 18.sp else 13.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) cs.onSurface else cs.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 10.dp, end = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "ASCII",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                    Text(
                        text = "\"${ProgrammerEngine.asciiInspector(value, wordSize)}\"",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 13.sp,
                        color = cs.secondary
                    )
                }
            }
        }

        // Optional interactive bit-grid inspector
        if (showBitGrid) {
            BitGridInspector(
                value = value,
                wordSize = wordSize,
                onToggleBit = { bit -> haptic(false); onToggleBit(bit) }
            )
        }

        // Bitwise operator strip
        val bitwiseOps = listOf(
            BitwiseOp.AND, BitwiseOp.OR, BitwiseOp.XOR, BitwiseOp.NAND,
            BitwiseOp.NOR, BitwiseOp.SHL, BitwiseOp.SHR, BitwiseOp.USHR
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CalcKey(
                label = "NOT",
                onClick = { haptic(false); onNot() },
                variant = CalcKeyVariant.UTILITY,
                fontSize = 13.sp,
                cornerRadius = 12.dp,
                modifier = Modifier.width(64.dp).heightIn(min = 48.dp)
            )
            bitwiseOps.forEach { op ->
                CalcKey(
                    label = op.label,
                    onClick = { haptic(false); onBinaryOp(op) },
                    variant = if (uiState.programmerPendingOp == op) CalcKeyVariant.ACTIVE_TOGGLE else CalcKeyVariant.FUNCTION,
                    fontSize = 13.sp,
                    cornerRadius = 12.dp,
                    modifier = Modifier.width(64.dp).heightIn(min = 48.dp),
                    tag = "bitop_${op.name.lowercase()}"
                )
            }
        }

        // Programmer keypad
        val hexEnabled = base == ProgrammerBase.HEX
        val decEnabled = base.radix >= 10
        val octEnabled = base.radix >= 8

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf('A', 'B', 'C', 'D', 'E', 'F').forEach { ch ->
                    CalcKey(
                        label = ch.toString(),
                        onClick = { haptic(false); onDigit(ch) },
                        enabled = hexEnabled,
                        variant = CalcKeyVariant.FUNCTION,
                        fontSize = 17.sp,
                        cornerRadius = 14.dp,
                        useMono = true,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CalcKey("7", onClick = { haptic(false); onDigit('7') }, enabled = octEnabled, useMono = true, modifier = Modifier.weight(1f).heightIn(min = 52.dp))
                CalcKey("8", onClick = { haptic(false); onDigit('8') }, enabled = decEnabled, useMono = true, modifier = Modifier.weight(1f).heightIn(min = 52.dp))
                CalcKey("9", onClick = { haptic(false); onDigit('9') }, enabled = decEnabled, useMono = true, modifier = Modifier.weight(1f).heightIn(min = 52.dp))
                CalcKey("÷", onClick = { haptic(false); onBinaryOp(BitwiseOp.DIV) }, variant = CalcKeyVariant.OPERATOR, fontSize = 22.sp, modifier = Modifier.weight(1f).heightIn(min = 52.dp))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CalcKey("4", onClick = { haptic(false); onDigit('4') }, enabled = octEnabled, useMono = true, modifier = Modifier.weight(1f).heightIn(min = 52.dp))
                CalcKey("5", onClick = { haptic(false); onDigit('5') }, enabled = octEnabled, useMono = true, modifier = Modifier.weight(1f).heightIn(min = 52.dp))
                CalcKey("6", onClick = { haptic(false); onDigit('6') }, enabled = octEnabled, useMono = true, modifier = Modifier.weight(1f).heightIn(min = 52.dp))
                CalcKey("×", onClick = { haptic(false); onBinaryOp(BitwiseOp.MUL) }, variant = CalcKeyVariant.OPERATOR, fontSize = 22.sp, modifier = Modifier.weight(1f).heightIn(min = 52.dp))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CalcKey("1", onClick = { haptic(false); onDigit('1') }, useMono = true, modifier = Modifier.weight(1f).heightIn(min = 52.dp))
                CalcKey("2", onClick = { haptic(false); onDigit('2') }, enabled = octEnabled, useMono = true, modifier = Modifier.weight(1f).heightIn(min = 52.dp))
                CalcKey("3", onClick = { haptic(false); onDigit('3') }, enabled = octEnabled, useMono = true, modifier = Modifier.weight(1f).heightIn(min = 52.dp))
                CalcKey("−", onClick = { haptic(false); onBinaryOp(BitwiseOp.SUB) }, variant = CalcKeyVariant.OPERATOR, fontSize = 22.sp, modifier = Modifier.weight(1f).heightIn(min = 52.dp))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CalcKey("AC", onClick = { haptic(true); onClear() }, variant = CalcKeyVariant.UTILITY, fontSize = 17.sp, modifier = Modifier.weight(1f).heightIn(min = 52.dp))
                CalcKey("0", onClick = { haptic(false); onDigit('0') }, useMono = true, modifier = Modifier.weight(1f).heightIn(min = 52.dp))
                Surface(
                    onClick = { haptic(false); onBackspace() },
                    shape = RoundedCornerShape(18.dp),
                    color = cs.surfaceContainer,
                    contentColor = cs.onSurfaceVariant,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = stringResource(R.string.cd_backspace), modifier = Modifier.size(20.dp))
                    }
                }
                CalcKey("+", onClick = { haptic(false); onBinaryOp(BitwiseOp.ADD) }, variant = CalcKeyVariant.OPERATOR, fontSize = 22.sp, modifier = Modifier.weight(1f).heightIn(min = 52.dp))
            }
            CalcKey(
                label = "= Evaluate",
                onClick = { haptic(true); onEquals() },
                variant = CalcKeyVariant.EQUALS,
                fontSize = 18.sp,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                tag = "prog_equals"
            )
        }
    }
}

@Composable
private fun BitGridInspector(
    value: Long,
    wordSize: WordSize,
    onToggleBit: (Int) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val nibblesCount = wordSize.bits / 4
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cs.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Tap any bit to toggle (${wordSize.bits}-bit)",
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant
            )
            // Group into rows of 4 nibbles (16 bits per row)
            val rows = (nibblesCount + 3) / 4
            for (r in 0 until rows) {
                val startNibble = nibblesCount - 1 - r * 4
                val endNibble = (startNibble - 3).coerceAtLeast(0)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (nib in startNibble downTo endNibble) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                for (bOffset in 3 downTo 0) {
                                    val bitIdx = nib * 4 + bOffset
                                    val isSet = ProgrammerEngine.isBitSet(value, bitIdx, wordSize)
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(width = 18.dp, height = 28.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(if (isSet) cs.primary else cs.surfaceContainerHigh)
                                            .clickable { onToggleBit(bitIdx) }
                                    ) {
                                        Text(
                                            text = if (isSet) "1" else "0",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSet) cs.onPrimary else cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${nib * 4}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
