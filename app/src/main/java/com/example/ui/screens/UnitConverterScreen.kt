package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.math.NumberFormatter
import com.example.core.math.UnitCategory
import com.example.core.math.UnitConverterData
import com.example.core.math.UnitDef
import com.example.core.model.UserPreferences
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.math.BigDecimal

@Composable
fun UnitConverterScreen(
    prefs: UserPreferences,
    modifier: Modifier = Modifier
) {
    var category by remember { mutableStateOf(UnitCategory.LENGTH) }
    val units = remember(category) { UnitConverterData.unitsFor(category) }
    var fromUnit by remember(category) { mutableStateOf(units.firstOrNull { it.id == "m" } ?: units.first()) }
    var toUnit by remember(category) { mutableStateOf(units.firstOrNull { it.id == "ft" } ?: units.getOrElse(1) { units.first() }) }
    var inputText by remember { mutableStateOf("10") }

    val inputBd = inputText.replace(',', '.').toBigDecimalOrNull() ?: BigDecimal.ZERO
    val converted = remember(category, inputBd, fromUnit, toUnit) {
        UnitConverterData.convert(category, inputBd, fromUnit, toUnit)
    }
    val cs = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 12 Static Offline Category chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            UnitCategory.entries.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat.label, maxLines = 1) },
                    modifier = Modifier.testTag("unit_cat_${cat.name.lowercase()}")
                )
            }
        }

        // Input card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cs.surfaceContainerLowest,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NumericInput(
                        label = "Value (${fromUnit.symbol})",
                        value = inputText,
                        onValueChange = { inputText = it },
                        allowDecimal = true,
                        modifier = Modifier.weight(1f).testTag("unit_input")
                    )
                    UnitSelectorButton(
                        selected = fromUnit,
                        options = units,
                        onSelect = { fromUnit = it }
                    )
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    FilledTonalIconButton(
                        onClick = {
                            val tmp = fromUnit
                            fromUnit = toUnit
                            toUnit = tmp
                        },
                        modifier = Modifier.testTag("swap_units_button")
                    ) {
                        Icon(
                            Icons.Outlined.SwapVert,
                            contentDescription = stringResource(R.string.cd_swap_units),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Converted Result",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            text = if (converted != null) {
                                "${NumberFormatter.format(converted, prefs.numberFormatStyle, prefs.decimalPrecision)} ${toUnit.symbol}"
                            } else "—",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("unit_result")
                        )
                    }
                    UnitSelectorButton(
                        selected = toUnit,
                        options = units,
                        onSelect = { toUnit = it }
                    )
                }
            }
        }

        // All-unit live reference table
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = cs.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "All ${category.label} Equivalents (Offline Table)",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant
                )
                units.forEachIndexed { idx, target ->
                    val valRes = UnitConverterData.convert(category, inputBd, fromUnit, target)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = target.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (target.id == toUnit.id) cs.primary else cs.onSurface
                        )
                        Text(
                            text = if (valRes != null) {
                                "${NumberFormatter.format(valRes, prefs.numberFormatStyle, 6)} ${target.symbol}"
                            } else "—",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                            fontWeight = if (target.id == toUnit.id) FontWeight.Bold else FontWeight.Normal,
                            color = if (target.id == toUnit.id) cs.primary else cs.onSurfaceVariant
                        )
                    }
                    if (idx < units.lastIndex) {
                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitSelectorButton(
    selected: UnitDef,
    options: List<UnitDef>,
    onSelect: (UnitDef) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(
            onClick = { expanded = true },
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(selected.symbol, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.SemiBold)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { u ->
                DropdownMenuItem(
                    text = { Text("${u.name} (${u.symbol})") },
                    onClick = {
                        onSelect(u)
                        expanded = false
                    }
                )
            }
        }
    }
}
