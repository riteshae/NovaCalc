package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.math.DateTimeCalculator
import com.example.core.math.DurationValue
import com.example.core.math.SimpleDate
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Calendar
import java.util.TimeZone

@Composable
fun DateTimeScreen(modifier: Modifier = Modifier) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Diff", "Add/Sub", "Age", "Duration")

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1) },
                    modifier = Modifier.testTag("date_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> DateDiffSection()
            1 -> DateAddSubSection()
            2 -> AgeSection()
            3 -> DurationSection()
        }
    }
}

@Composable
private fun DateDiffSection() {
    val today = remember { SimpleDate.today() }
    var fromDate by remember { mutableStateOf(SimpleDate(today.year, 1, 1)) }
    var toDate by remember { mutableStateOf(today) }
    val diff = remember(fromDate, toDate) { DateTimeCalculator.difference(fromDate, toDate) }
    val cs = MaterialTheme.colorScheme

    DatePickerField("From Date", fromDate, onDateSelected = { fromDate = it })
    DatePickerField("To Date", toDate, onDateSelected = { toDate = it })

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLowest,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = if (diff.isNegative) "Difference (earlier date)" else "Exact Difference",
                style = MaterialTheme.typography.labelLarge,
                color = cs.primary
            )
            Text(
                text = "${diff.years}y  ${diff.months}m  ${diff.days}d",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
            ResultMetricRow("Total Days", "${diff.totalDays} days")
            ResultMetricRow("Weeks + Days", "${diff.totalWeeks} wk, ${diff.remainingDaysAfterWeeks} d")
            ResultMetricRow("Total Hours", "${diff.totalHours} hrs")
        }
    }
}

@Composable
private fun DateAddSubSection() {
    var baseDate by remember { mutableStateOf(SimpleDate.today()) }
    var isAdd by remember { mutableStateOf(true) }
    var yearsText by remember { mutableStateOf("0") }
    var monthsText by remember { mutableStateOf("0") }
    var weeksText by remember { mutableStateOf("0") }
    var daysText by remember { mutableStateOf("30") }

    val sign = if (isAdd) 1 else -1
    val resultDate = remember(baseDate, isAdd, yearsText, monthsText, weeksText, daysText) {
        DateTimeCalculator.add(
            baseDate,
            years = sign * (yearsText.toIntOrNull() ?: 0),
            months = sign * (monthsText.toIntOrNull() ?: 0),
            weeks = sign * (weeksText.toIntOrNull() ?: 0),
            days = sign * (daysText.toIntOrNull() ?: 0)
        )
    }
    val cs = MaterialTheme.colorScheme

    DatePickerField("Start Date", baseDate, onDateSelected = { baseDate = it })

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = isAdd, onClick = { isAdd = true }, label = { Text("+ Add") })
        FilterChip(selected = !isAdd, onClick = { isAdd = false }, label = { Text("− Subtract") })
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumericInput("Years", yearsText, { yearsText = it }, Modifier.weight(1f))
        NumericInput("Months", monthsText, { monthsText = it }, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumericInput("Weeks", weeksText, { weeksText = it }, Modifier.weight(1f))
        NumericInput("Days", daysText, { daysText = it }, Modifier.weight(1f))
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLowest,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Result Date", style = MaterialTheme.typography.labelLarge, color = cs.primary)
            Text(
                text = resultDate.toDisplayString(),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 30.sp,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
            Text(
                text = DateTimeCalculator.dayOfWeekName(resultDate),
                style = MaterialTheme.typography.titleMedium,
                color = cs.secondary
            )
        }
    }
}

@Composable
private fun AgeSection() {
    val today = remember { SimpleDate.today() }
    var birthDate by remember { mutableStateOf(SimpleDate(today.year - 25, 6, 15)) }
    val diff = remember(birthDate, today) { DateTimeCalculator.difference(birthDate, today) }
    val nextBday = remember(birthDate, today) { DateTimeCalculator.nextBirthdayCountdown(birthDate, today) }
    val cs = MaterialTheme.colorScheme

    DatePickerField("Date of Birth", birthDate, onDateSelected = { birthDate = it })

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLowest,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Age Summary", style = MaterialTheme.typography.labelLarge, color = cs.primary)
            Text(
                text = "${diff.years} Years",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 34.sp,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
            Text(
                text = "${diff.months} months, ${diff.days} days",
                style = MaterialTheme.typography.titleMedium,
                color = cs.secondary
            )
            ResultMetricRow("Born on", DateTimeCalculator.dayOfWeekName(birthDate))
            ResultMetricRow("Total Days Lived", "${diff.totalDays} days")
            ResultMetricRow("Next Birthday In", if (nextBday == 0L) "Today!" else "$nextBday days")
        }
    }
}

@Composable
private fun DurationSection() {
    var h1 by remember { mutableStateOf("2") }
    var m1 by remember { mutableStateOf("45") }
    var s1 by remember { mutableStateOf("30") }
    var h2 by remember { mutableStateOf("1") }
    var m2 by remember { mutableStateOf("30") }
    var s2 by remember { mutableStateOf("45") }
    var isAdd by remember { mutableStateOf(true) }

    val d1 = DurationValue(h1.toLongOrNull() ?: 0L, m1.toLongOrNull() ?: 0L, s1.toLongOrNull() ?: 0L)
    val d2 = DurationValue(h2.toLongOrNull() ?: 0L, m2.toLongOrNull() ?: 0L, s2.toLongOrNull() ?: 0L)
    val result = if (isAdd) DateTimeCalculator.addDurations(d1, d2) else DateTimeCalculator.subtractDurations(d1, d2)
    val cs = MaterialTheme.colorScheme

    Text("Duration A", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumericInput("Hrs", h1, { h1 = it }, Modifier.weight(1f))
        NumericInput("Min", m1, { m1 = it }, Modifier.weight(1f))
        NumericInput("Sec", s1, { s1 = it }, Modifier.weight(1f))
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = isAdd, onClick = { isAdd = true }, label = { Text("+ Add") })
        FilterChip(selected = !isAdd, onClick = { isAdd = false }, label = { Text("− Subtract") })
    }

    Text("Duration B", style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumericInput("Hrs", h2, { h2 = it }, Modifier.weight(1f))
        NumericInput("Min", m2, { m2 = it }, Modifier.weight(1f))
        NumericInput("Sec", s2, { s2 = it }, Modifier.weight(1f))
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainerLowest,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Result Duration", style = MaterialTheme.typography.labelLarge, color = cs.primary)
            Text(
                text = result.formatted(),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 34.sp,
                fontWeight = FontWeight.SemiBold,
                color = cs.onSurface
            )
            ResultMetricRow("Total Seconds", "${result.toTotalSeconds()} s")
            ResultMetricRow("Total Minutes", "%.2f min".format(result.toTotalSeconds() / 60.0))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerField(
    label: String,
    date: SimpleDate,
    onDateSelected: (SimpleDate) -> Unit
) {
    var open by remember { mutableStateOf(false) }

    OutlinedButton(
        onClick = { open = true },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "${date.toDisplayString()} (${DateTimeCalculator.dayOfWeekName(date)})",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
        }
    }

    if (open) {
        val initCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(date.year, date.month - 1, date.day, 12, 0, 0)
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = initCal.timeInMillis)
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = millis
                        }
                        onDateSelected(
                            SimpleDate(
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH) + 1,
                                cal.get(Calendar.DAY_OF_MONTH)
                            )
                        )
                    }
                    open = false
                }) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
internal fun NumericInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    allowDecimal: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val filtered = raw.filter { c ->
                c.isDigit() || c == '-' || (allowDecimal && (c == '.' || c == ','))
            }
            onValueChange(filtered)
        },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (allowDecimal) KeyboardType.Decimal else KeyboardType.Number
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    )
}

@Composable
internal fun ResultMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
