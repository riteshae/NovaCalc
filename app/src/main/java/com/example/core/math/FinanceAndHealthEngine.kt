package com.example.core.math

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.pow

enum class TipRounding(val label: String) {
    NONE("Exact"),
    NEAREST("Nearest 1"),
    UP("Round Up")
}

data class TipResult(
    val tipAmount: BigDecimal,
    val totalAmount: BigDecimal,
    val perPersonBase: BigDecimal,
    val perPersonTotal: BigDecimal
)

data class TaxDiscountResult(
    val originalAmount: BigDecimal,
    val discountAmount: BigDecimal,
    val discountedAmount: BigDecimal,
    val taxAmount: BigDecimal,
    val finalTotal: BigDecimal,
    val baseExTax: BigDecimal
)

data class AmortizationRow(
    val month: Int,
    val payment: BigDecimal,
    val principalPaid: BigDecimal,
    val interestPaid: BigDecimal,
    val remainingBalance: BigDecimal
)

data class LoanResult(
    val monthlyEmi: BigDecimal,
    val totalInterest: BigDecimal,
    val totalPayable: BigDecimal,
    val schedule: List<AmortizationRow>
) {
    fun toCsv(): String {
        val sb = StringBuilder()
        sb.appendLine("Month,Payment,Principal,Interest,Balance")
        for (row in schedule) {
            sb.appendLine(
                "${row.month},${NumberFormatter.formatPlain(row.payment, 2)}," +
                    "${NumberFormatter.formatPlain(row.principalPaid, 2)}," +
                    "${NumberFormatter.formatPlain(row.interestPaid, 2)}," +
                    NumberFormatter.formatPlain(row.remainingBalance, 2)
            )
        }
        return sb.toString()
    }

    fun toTextSummary(): String = buildString {
        appendLine("Loan / EMI Summary (Local Estimate)")
        appendLine("Monthly EMI: ${NumberFormatter.formatCurrency(monthlyEmi)}")
        appendLine("Total Interest: ${NumberFormatter.formatCurrency(totalInterest)}")
        appendLine("Total Payable: ${NumberFormatter.formatCurrency(totalPayable)}")
        appendLine("Tenure: ${schedule.size} months")
    }
}

data class InvestmentResult(
    val investedAmount: BigDecimal,
    val estimatedReturns: BigDecimal,
    val maturityValue: BigDecimal
)

data class MarginResult(
    val profit: BigDecimal,
    val markupPercent: BigDecimal,
    val marginPercent: BigDecimal
)

data class BmiResult(
    val bmi: BigDecimal,
    val category: String
)

/**
 * Pure BigDecimal local financial and health formula library.
 * Zero network calls, clearly labeled local math estimates.
 */
object FinanceAndHealthEngine {

    private val MC = MathContext.DECIMAL128
    private val HUNDRED = BigDecimal("100")

    fun calculateTip(
        billAmount: BigDecimal,
        tipPercent: BigDecimal,
        people: Int,
        rounding: TipRounding
    ): TipResult {
        val safeBill = billAmount.coerceAtLeast(BigDecimal.ZERO)
        val safeTipPct = tipPercent.coerceAtLeast(BigDecimal.ZERO)
        val safePeople = people.coerceAtLeast(1)

        val tip = safeBill.multiply(safeTipPct, MC).divide(HUNDRED, MC)
        val rawTotal = safeBill.add(tip, MC)
        val finalTotal = when (rounding) {
            TipRounding.NONE -> rawTotal.setScale(2, RoundingMode.HALF_UP)
            TipRounding.NEAREST -> rawTotal.setScale(0, RoundingMode.HALF_UP)
            TipRounding.UP -> rawTotal.setScale(0, RoundingMode.CEILING)
        }
        val adjustedTip = finalTotal.subtract(safeBill, MC).coerceAtLeast(BigDecimal.ZERO)
        val peopleBd = BigDecimal.valueOf(safePeople.toLong())
        val perPersonBase = safeBill.divide(peopleBd, MC).setScale(2, RoundingMode.HALF_UP)
        val perPersonTotal = finalTotal.divide(peopleBd, MC).setScale(2, RoundingMode.HALF_UP)
        return TipResult(adjustedTip, finalTotal, perPersonBase, perPersonTotal)
    }

    fun calculateDiscountAndTax(
        amount: BigDecimal,
        discountPercent: BigDecimal,
        taxPercent: BigDecimal,
        taxInclusive: Boolean
    ): TaxDiscountResult {
        val safeAmt = amount.coerceAtLeast(BigDecimal.ZERO)
        val safeDisc = discountPercent.coerceIn(BigDecimal.ZERO, HUNDRED)
        val safeTax = taxPercent.coerceAtLeast(BigDecimal.ZERO)

        val discountAmt = safeAmt.multiply(safeDisc, MC).divide(HUNDRED, MC)
        val afterDiscount = safeAmt.subtract(discountAmt, MC)

        return if (taxInclusive) {
            val divisor = BigDecimal.ONE.add(safeTax.divide(HUNDRED, MC), MC)
            val baseExTax = afterDiscount.divide(divisor, MC)
            val taxAmt = afterDiscount.subtract(baseExTax, MC)
            TaxDiscountResult(safeAmt, discountAmt, afterDiscount, taxAmt, afterDiscount, baseExTax)
        } else {
            val taxAmt = afterDiscount.multiply(safeTax, MC).divide(HUNDRED, MC)
            val finalTotal = afterDiscount.add(taxAmt, MC)
            TaxDiscountResult(safeAmt, discountAmt, afterDiscount, taxAmt, finalTotal, afterDiscount)
        }
    }

    fun calculateMargin(cost: BigDecimal, sellingPrice: BigDecimal): MarginResult {
        val profit = sellingPrice.subtract(cost, MC)
        val markup = if (cost > BigDecimal.ZERO) {
            profit.divide(cost, MC).multiply(HUNDRED, MC)
        } else BigDecimal.ZERO
        val margin = if (sellingPrice > BigDecimal.ZERO) {
            profit.divide(sellingPrice, MC).multiply(HUNDRED, MC)
        } else BigDecimal.ZERO
        return MarginResult(profit, markup, margin)
    }

    fun calculateLoan(
        principal: BigDecimal,
        annualRatePercent: BigDecimal,
        months: Int
    ): LoanResult? {
        if (principal <= BigDecimal.ZERO || months <= 0 || months > 600) return null
        val monthlyRate = annualRatePercent.coerceAtLeast(BigDecimal.ZERO)
            .divide(BigDecimal("1200"), MC)

        val emi: BigDecimal = if (monthlyRate.compareTo(BigDecimal.ZERO) == 0) {
            principal.divide(BigDecimal.valueOf(months.toLong()), MC)
        } else {
            val factor = BigDecimal.ONE.add(monthlyRate, MC).pow(months, MC)
            principal.multiply(monthlyRate, MC).multiply(factor, MC)
                .divide(factor.subtract(BigDecimal.ONE, MC), MC)
        }

        val schedule = mutableListOf<AmortizationRow>()
        var balance = principal
        var totalInterest = BigDecimal.ZERO

        for (m in 1..months) {
            val interest = balance.multiply(monthlyRate, MC)
            var principalPaid = emi.subtract(interest, MC)
            var payment = emi
            if (m == months || principalPaid > balance) {
                principalPaid = balance
                payment = principalPaid.add(interest, MC)
            }
            balance = balance.subtract(principalPaid, MC).coerceAtLeast(BigDecimal.ZERO)
            totalInterest = totalInterest.add(interest, MC)
            schedule.add(
                AmortizationRow(
                    month = m,
                    payment = payment.setScale(2, RoundingMode.HALF_UP),
                    principalPaid = principalPaid.setScale(2, RoundingMode.HALF_UP),
                    interestPaid = interest.setScale(2, RoundingMode.HALF_UP),
                    remainingBalance = balance.setScale(2, RoundingMode.HALF_UP)
                )
            )
        }

        val totalPayable = principal.add(totalInterest, MC)
        return LoanResult(
            monthlyEmi = emi.setScale(2, RoundingMode.HALF_UP),
            totalInterest = totalInterest.setScale(2, RoundingMode.HALF_UP),
            totalPayable = totalPayable.setScale(2, RoundingMode.HALF_UP),
            schedule = schedule
        )
    }

    fun calculateSimpleInterest(
        principal: BigDecimal,
        annualRatePercent: BigDecimal,
        years: BigDecimal
    ): InvestmentResult {
        val interest = principal.multiply(annualRatePercent, MC).multiply(years, MC).divide(HUNDRED, MC)
        return InvestmentResult(principal, interest, principal.add(interest, MC))
    }

    fun calculateCompoundInterest(
        principal: BigDecimal,
        annualRatePercent: BigDecimal,
        years: BigDecimal,
        compoundsPerYear: Int = 4
    ): InvestmentResult {
        val p = principal.toDouble().coerceAtLeast(0.0)
        val r = annualRatePercent.toDouble().coerceAtLeast(0.0) / 100.0
        val t = years.toDouble().coerceAtLeast(0.0)
        val n = compoundsPerYear.coerceAtLeast(1).toDouble()
        val maturity = p * (1.0 + r / n).pow(n * t)
        val maturityBd = BigDecimal.valueOf(maturity).setScale(2, RoundingMode.HALF_UP)
        val returns = maturityBd.subtract(principal, MC).coerceAtLeast(BigDecimal.ZERO)
        return InvestmentResult(principal, returns, maturityBd)
    }

    fun calculateSip(
        monthlyInvestment: BigDecimal,
        annualRatePercent: BigDecimal,
        years: Int
    ): InvestmentResult {
        val months = (years * 12).coerceAtLeast(0)
        val invested = monthlyInvestment.multiply(BigDecimal.valueOf(months.toLong()), MC)
        if (months == 0 || monthlyInvestment <= BigDecimal.ZERO) {
            return InvestmentResult(invested, BigDecimal.ZERO, invested)
        }
        val monthlyRate = annualRatePercent.coerceAtLeast(BigDecimal.ZERO).divide(BigDecimal("1200"), MC)
        val fv = if (monthlyRate.compareTo(BigDecimal.ZERO) == 0) {
            invested
        } else {
            val factor = BigDecimal.ONE.add(monthlyRate, MC).pow(months, MC)
            monthlyInvestment
                .multiply(factor.subtract(BigDecimal.ONE, MC), MC)
                .divide(monthlyRate, MC)
                .multiply(BigDecimal.ONE.add(monthlyRate, MC), MC)
        }.setScale(2, RoundingMode.HALF_UP)
        val returns = fv.subtract(invested, MC).coerceAtLeast(BigDecimal.ZERO)
        return InvestmentResult(invested, returns, fv)
    }

    fun unitPricePer100(price: BigDecimal, quantity: BigDecimal): BigDecimal? {
        if (quantity <= BigDecimal.ZERO || price < BigDecimal.ZERO) return null
        return price.divide(quantity, MC).multiply(HUNDRED, MC)
    }

    fun calculateBmi(weightKg: BigDecimal, heightCm: BigDecimal): BmiResult? {
        if (weightKg <= BigDecimal.ZERO || heightCm <= BigDecimal.ZERO) return null
        val heightM = heightCm.divide(HUNDRED, MC)
        val bmi = weightKg.divide(heightM.multiply(heightM, MC), MC).setScale(1, RoundingMode.HALF_UP)
        val d = bmi.toDouble()
        val cat = when {
            d < 18.5 -> "Underweight"
            d < 25.0 -> "Normal"
            d < 30.0 -> "Overweight"
            else -> "Obese"
        }
        return BmiResult(bmi, cat)
    }

    fun calculateBmrMifflin(
        weightKg: BigDecimal,
        heightCm: BigDecimal,
        ageYears: Int,
        isMale: Boolean
    ): BigDecimal? {
        if (weightKg <= BigDecimal.ZERO || heightCm <= BigDecimal.ZERO || ageYears <= 0) return null
        val base = weightKg.multiply(BigDecimal("10"), MC)
            .add(heightCm.multiply(BigDecimal("6.25"), MC), MC)
            .subtract(BigDecimal.valueOf(ageYears.toLong()).multiply(BigDecimal("5"), MC), MC)
        return (if (isMale) base.add(BigDecimal("5"), MC) else base.subtract(BigDecimal("161"), MC))
            .setScale(0, RoundingMode.HALF_UP)
    }
}
