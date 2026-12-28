package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.math.FinanceAndHealthEngine
import com.example.core.math.NumberFormatter
import com.example.core.math.TipRounding
import com.example.core.model.UserPreferences
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.math.BigDecimal

@Composable
fun FinanceScreen(
    prefs: UserPreferences,
    onExportCsv: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Tip", "Tax / Disc", "Loan / EMI", "Interest / SIP", "Unit Price", "BMI / BMR")
    val cs = MaterialTheme.colorScheme

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Explicit offline estimate disclaimer
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = cs.secondaryContainer.copy(alpha = 0.6f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = cs.onSecondaryContainer)
                Text(
                    text = stringResource(R.string.label_local_estimate),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSecondaryContainer
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, title ->
                FilterChip(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    label = { Text(title, maxLines = 1) },
                    modifier = Modifier.testTag("fin_tab_$idx")
                )
            }
        }

        when (selectedTab) {
            0 -> TipSplitterSection(prefs)
            1 -> TaxDiscountMarginSection(prefs)
            2 -> LoanEmiSection(prefs, onExportCsv)
            3 -> InterestSipSection(prefs)
            4 -> UnitPriceSection(prefs)
            5 -> BmiBmrSection()
        }
    }
}

@Composable
private fun TipSplitterSection(prefs: UserPreferences) {
    var billText by remember { mutableStateOf("120.00") }
    var tipText by remember { mutableStateOf("15") }
    var peopleText by remember { mutableStateOf("4") }
    var rounding by remember { mutableStateOf(TipRounding.NONE) }

    val result = FinanceAndHealthEngine.calculateTip(
        billAmount = billText.toBd(),
        tipPercent = tipText.toBd(),
        people = peopleText.toIntOrNull() ?: 1,
        rounding = rounding
    )

    NumericInput("Bill Amount", billText, { billText = it }, Modifier.fillMaxWidth(), allowDecimal = true)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumericInput("Tip %", tipText, { tipText = it }, Modifier.weight(1f), allowDecimal = true)
        NumericInput("People", peopleText, { peopleText = it }, Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TipRounding.entries.forEach { r ->
            FilterChip(selected = rounding == r, onClick = { rounding = r }, label = { Text(r.label) })
        }
    }
    ResultCard(title = "Split Bill") {
        BigHeadline(NumberFormatter.formatCurrency(result.perPersonTotal, prefs.numberFormatStyle), "per person")
        ResultMetricRow("Base per person", NumberFormatter.formatCurrency(result.perPersonBase, prefs.numberFormatStyle))
        ResultMetricRow("Total Tip", NumberFormatter.formatCurrency(result.tipAmount, prefs.numberFormatStyle))
        ResultMetricRow("Grand Total", NumberFormatter.formatCurrency(result.totalAmount, prefs.numberFormatStyle))
    }
}

@Composable
private fun TaxDiscountMarginSection(prefs: UserPreferences) {
    var amount by remember { mutableStateOf("1000") }
    var discount by remember { mutableStateOf("10") }
    var tax by remember { mutableStateOf("18") }
    var taxInclusive by remember { mutableStateOf(false) }

    var costPrice by remember { mutableStateOf("600") }
    var sellingPrice by remember { mutableStateOf("850") }

    val taxRes = FinanceAndHealthEngine.calculateDiscountAndTax(amount.toBd(), discount.toBd(), tax.toBd(), taxInclusive)
    val marginRes = FinanceAndHealthEngine.calculateMargin(costPrice.toBd(), sellingPrice.toBd())

    NumericInput("Amount", amount, { amount = it }, Modifier.fillMaxWidth(), allowDecimal = true)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumericInput("Discount %", discount, { discount = it }, Modifier.weight(1f), allowDecimal = true)
        NumericInput("GST / VAT %", tax, { tax = it }, Modifier.weight(1f), allowDecimal = true)
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Price already includes tax", style = MaterialTheme.typography.bodyMedium)
        Switch(checked = taxInclusive, onCheckedChange = { taxInclusive = it })
    }
    ResultCard(title = "Discount & GST/VAT") {
        BigHeadline(NumberFormatter.formatCurrency(taxRes.finalTotal, prefs.numberFormatStyle), "final payable")
        ResultMetricRow("Discount Saved", NumberFormatter.formatCurrency(taxRes.discountAmount, prefs.numberFormatStyle))
        ResultMetricRow("Base (Ex-Tax)", NumberFormatter.formatCurrency(taxRes.baseExTax, prefs.numberFormatStyle))
        ResultMetricRow("Tax Amount", NumberFormatter.formatCurrency(taxRes.taxAmount, prefs.numberFormatStyle))
    }

    HorizontalDivider()
    Text("Markup & Margin", style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumericInput("Cost", costPrice, { costPrice = it }, Modifier.weight(1f), allowDecimal = true)
        NumericInput("Sell Price", sellingPrice, { sellingPrice = it }, Modifier.weight(1f), allowDecimal = true)
    }
    ResultCard(title = "Profitability") {
        ResultMetricRow("Gross Profit", NumberFormatter.formatCurrency(marginRes.profit, prefs.numberFormatStyle))
        ResultMetricRow("Markup %", "${NumberFormatter.formatCurrency(marginRes.markupPercent, prefs.numberFormatStyle)}%")
        ResultMetricRow("Margin %", "${NumberFormatter.formatCurrency(marginRes.marginPercent, prefs.numberFormatStyle)}%")
    }
}

@Composable
private fun LoanEmiSection(
    prefs: UserPreferences,
    onExportCsv: (String, String) -> Unit
) {
    val context = LocalContext.current
    var principalText by remember { mutableStateOf("500000") }
    var rateText by remember { mutableStateOf("8.5") }
    var monthsText by remember { mutableStateOf("60") }
    var showSchedule by remember { mutableStateOf(false) }

    val loan = remember(principalText, rateText, monthsText) {
        FinanceAndHealthEngine.calculateLoan(
            principal = principalText.toBd(),
            annualRatePercent = rateText.toBd(),
            months = monthsText.toIntOrNull() ?: 0
        )
    }

    NumericInput("Loan Principal", principalText, { principalText = it }, Modifier.fillMaxWidth(), allowDecimal = true)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumericInput("Annual Rate %", rateText, { rateText = it }, Modifier.weight(1f), allowDecimal = true)
        NumericInput("Tenure (Months)", monthsText, { monthsText = it }, Modifier.weight(1f))
    }

    if (loan != null) {
        ResultCard(title = "EMI Breakdown (Local Estimate)") {
            BigHeadline(NumberFormatter.formatCurrency(loan.monthlyEmi, prefs.numberFormatStyle), "monthly EMI")
            ResultMetricRow("Total Interest", NumberFormatter.formatCurrency(loan.totalInterest, prefs.numberFormatStyle))
            ResultMetricRow("Total Payable", NumberFormatter.formatCurrency(loan.totalPayable, prefs.numberFormatStyle))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onExportCsv("slatecalc_amortization.csv", loan.toCsv()) },
                    modifier = Modifier.weight(1f).testTag("export_loan_csv")
                ) {
                    Text("Save CSV", maxLines = 1)
                }
                Button(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, loan.toTextSummary())
                        }
                        context.startActivity(Intent.createChooser(send, "Share Loan Summary"))
                    },
                    modifier = Modifier.weight(1f).testTag("share_loan_summary")
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Share", maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = { showSchedule = !showSchedule },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (showSchedule) "Hide Schedule" else "Preview Schedule (${loan.schedule.size} mos)")
            }
            if (showSchedule) {
                loan.schedule.take(24).forEach { row ->
                    ResultMetricRow(
                        "Mo ${row.month}",
                        "P:${NumberFormatter.formatCurrency(row.principalPaid, prefs.numberFormatStyle, 0)}  I:${NumberFormatter.formatCurrency(row.interestPaid, prefs.numberFormatStyle, 0)}  Bal:${NumberFormatter.formatCurrency(row.remainingBalance, prefs.numberFormatStyle, 0)}"
                    )
                }
                if (loan.schedule.size > 24) {
                    Text(
                        "Showing first 24 of ${loan.schedule.size} months. Export CSV for full schedule.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun InterestSipSection(prefs: UserPreferences) {
    var mode by remember { mutableIntStateOf(0) } // 0=Compound/FD, 1=Simple, 2=SIP
    var amount by remember { mutableStateOf("10000") }
    var rate by remember { mutableStateOf("10") }
    var years by remember { mutableStateOf("5") }
    var compoundsPerYear by remember { mutableIntStateOf(4) }

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("Compound/FD") })
        FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("Simple") })
        FilterChip(selected = mode == 2, onClick = { mode = 2 }, label = { Text("SIP Monthly") })
    }

    NumericInput(
        if (mode == 2) "Monthly Contribution" else "Principal Amount",
        amount, { amount = it }, Modifier.fillMaxWidth(), allowDecimal = true
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumericInput("Annual Rate %", rate, { rate = it }, Modifier.weight(1f), allowDecimal = true)
        NumericInput("Years", years, { years = it }, Modifier.weight(1f), allowDecimal = mode != 2)
    }
    if (mode == 0) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(1 to "Yearly", 2 to "Half-Yr", 4 to "Quarterly", 12 to "Monthly").forEach { (n, label) ->
                FilterChip(selected = compoundsPerYear == n, onClick = { compoundsPerYear = n }, label = { Text(label) })
            }
        }
    }

    val res = when (mode) {
        0 -> FinanceAndHealthEngine.calculateCompoundInterest(amount.toBd(), rate.toBd(), years.toBd(), compoundsPerYear)
        1 -> FinanceAndHealthEngine.calculateSimpleInterest(amount.toBd(), rate.toBd(), years.toBd())
        else -> FinanceAndHealthEngine.calculateSip(amount.toBd(), rate.toBd(), years.toIntOrNull() ?: 1)
    }

    ResultCard(title = "Projection (Local Math Estimate)") {
        BigHeadline(NumberFormatter.formatCurrency(res.maturityValue, prefs.numberFormatStyle), "estimated maturity")
        ResultMetricRow("Total Invested", NumberFormatter.formatCurrency(res.investedAmount, prefs.numberFormatStyle))
        ResultMetricRow("Estimated Returns", NumberFormatter.formatCurrency(res.estimatedReturns, prefs.numberFormatStyle))
    }
}

@Composable
private fun UnitPriceSection(prefs: UserPreferences) {
    var priceA by remember { mutableStateOf("4.50") }
    var qtyA by remember { mutableStateOf("500") }
    var priceB by remember { mutableStateOf("7.20") }
    var qtyB by remember { mutableStateOf("900") }

    val uA = FinanceAndHealthEngine.unitPricePer100(priceA.toBd(), qtyA.toBd())
    val uB = FinanceAndHealthEngine.unitPricePer100(priceB.toBd(), qtyB.toBd())

    Text("Item A", style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumericInput("Price", priceA, { priceA = it }, Modifier.weight(1f), allowDecimal = true)
        NumericInput("Qty (g/mL/u)", qtyA, { qtyA = it }, Modifier.weight(1f), allowDecimal = true)
    }
    Text("Item B", style = MaterialTheme.typography.labelLarge)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumericInput("Price", priceB, { priceB = it }, Modifier.weight(1f), allowDecimal = true)
        NumericInput("Qty (g/mL/u)", qtyB, { qtyB = it }, Modifier.weight(1f), allowDecimal = true)
    }

    ResultCard(title = "Unit-Price Comparison (per 100 units)") {
        ResultMetricRow("Item A", uA?.let { NumberFormatter.formatCurrency(it, prefs.numberFormatStyle, 3) } ?: "—")
        ResultMetricRow("Item B", uB?.let { NumberFormatter.formatCurrency(it, prefs.numberFormatStyle, 3) } ?: "—")
        if (uA != null && uB != null) {
            val winner = when {
                uA < uB -> "Item A is better value"
                uB < uA -> "Item B is better value"
                else -> "Both items cost the same"
            }
            Text(winner, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun BmiBmrSection() {
    var weight by remember { mutableStateOf("70") }
    var height by remember { mutableStateOf("175") }
    var age by remember { mutableStateOf("28") }
    var isMale by remember { mutableStateOf(true) }

    val bmi = FinanceAndHealthEngine.calculateBmi(weight.toBd(), height.toBd())
    val bmr = FinanceAndHealthEngine.calculateBmrMifflin(weight.toBd(), height.toBd(), age.toIntOrNull() ?: 25, isMale)

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumericInput("Weight (kg)", weight, { weight = it }, Modifier.weight(1f), allowDecimal = true)
        NumericInput("Height (cm)", height, { height = it }, Modifier.weight(1f), allowDecimal = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        NumericInput("Age", age, { age = it }, Modifier.weight(1f))
        FilterChip(selected = isMale, onClick = { isMale = true }, label = { Text("Male") })
        FilterChip(selected = !isMale, onClick = { isMale = false }, label = { Text("Female") })
    }

    ResultCard(title = "Health Estimates (Offline Formula)") {
        if (bmi != null) {
            BigHeadline(bmi.bmi.toPlainString(), "BMI • ${bmi.category}")
        }
        if (bmr != null) {
            ResultMetricRow("BMR (Mifflin-St Jeor)", "$bmr kcal / day")
        }
    }
}

@Composable
private fun ResultCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun BigHeadline(value: String, caption: String) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 28.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp)
        )
    }
}

private fun String.toBd(): BigDecimal = trim().replace(',', '.').toBigDecimalOrNull() ?: BigDecimal.ZERO
