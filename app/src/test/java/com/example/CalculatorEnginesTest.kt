package com.example

import com.example.core.math.BigDecimalExpressionEngine
import com.example.core.math.BitwiseOp
import com.example.core.math.DateTimeCalculator
import com.example.core.math.DurationValue
import com.example.core.math.FinanceAndHealthEngine
import com.example.core.math.NumberFormatter
import com.example.core.math.ProgrammerEngine
import com.example.core.math.SimpleDate
import com.example.core.math.TipRounding
import com.example.core.math.UnitCategory
import com.example.core.math.UnitConverterData
import com.example.core.model.AngleMode
import com.example.core.model.EvalErrorType
import com.example.core.model.EvalResult
import com.example.core.model.NumberFormatStyle
import com.example.core.model.ProgrammerBase
import com.example.core.model.WordSize
import com.example.data.local.HistoryEntry
import com.example.data.local.HistoryExportCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class CalculatorEnginesTest {

    @Test
    fun exactBigDecimalArithmetic_avoidsFloatingPointDrift() {
        val res = BigDecimalExpressionEngine.evaluate("0.1+0.2") as EvalResult.Success
        assertEquals(0, res.value.compareTo(BigDecimal("0.3")))
    }

    @Test
    fun smartPercentAndPrecedence() {
        val addPct = BigDecimalExpressionEngine.evaluate("100+10%") as EvalResult.Success
        assertEquals(0, addPct.value.compareTo(BigDecimal("110")))

        val subPct = BigDecimalExpressionEngine.evaluate("200−25%") as EvalResult.Success
        assertEquals(0, subPct.value.compareTo(BigDecimal("150")))

        val mul = BigDecimalExpressionEngine.evaluate("2(3+4)") as EvalResult.Success
        assertEquals(0, mul.value.compareTo(BigDecimal("14")))
    }

    @Test
    fun scientificTrigAndAngleModes() {
        val sin30Deg = BigDecimalExpressionEngine.evaluate("sin(30)", AngleMode.DEG) as EvalResult.Success
        assertEquals(0, sin30Deg.value.compareTo(BigDecimal("0.5")))

        val sin100Grad = BigDecimalExpressionEngine.evaluate("sin(100)", AngleMode.GRAD) as EvalResult.Success
        assertEquals(0, sin100Grad.value.compareTo(BigDecimal.ONE))

        val fact5 = BigDecimalExpressionEngine.evaluate("5!") as EvalResult.Success
        assertEquals(0, fact5.value.compareTo(BigDecimal("120")))

        val customConst = BigDecimalExpressionEngine.evaluate(
            "1000*tax_rate",
            constants = mapOf("tax_rate" to BigDecimal("0.18"))
        ) as EvalResult.Success
        assertEquals(0, customConst.value.compareTo(BigDecimal("180")))
    }

    @Test
    fun errorHandling_divideByZeroAndDomain() {
        val divZero = BigDecimalExpressionEngine.evaluate("42÷0") as EvalResult.Error
        assertEquals(EvalErrorType.DIVISION_BY_ZERO, divZero.type)

        val sqrtNeg = BigDecimalExpressionEngine.evaluate("√(-4)") as EvalResult.Error
        assertEquals(EvalErrorType.DOMAIN_ERROR, sqrtNeg.type)

        val lnZero = BigDecimalExpressionEngine.evaluate("ln(0)") as EvalResult.Error
        assertEquals(EvalErrorType.DOMAIN_ERROR, lnZero.type)
    }

    @Test
    fun programmerEngine_bitwiseAndWordSize() {
        val andRes = ProgrammerEngine.applyBinary(0xFFL, 0x0FL, BitwiseOp.AND, WordSize.BYTE).getOrThrow()
        assertEquals(0x0FL, andRes)

        val notByte = ProgrammerEngine.applyNot(0x0FL, WordSize.BYTE)
        assertEquals(0xF0L, notByte)

        val shlRes = ProgrammerEngine.applyBinary(1L, 4L, BitwiseOp.SHL, WordSize.BYTE).getOrThrow()
        assertEquals(16L, shlRes)

        assertEquals("A", ProgrammerEngine.asciiInspector(65L, WordSize.BYTE))
        assertEquals("0000 1010", ProgrammerEngine.formatValue(10L, ProgrammerBase.BIN, WordSize.BYTE))
    }

    @Test
    fun dateTimeCalculator_diffAddAndDuration() {
        val diff = DateTimeCalculator.difference(SimpleDate(2024, 1, 1), SimpleDate(2024, 3, 1))
        assertEquals(60L, diff.totalDays) // 2024 is leap year
        assertEquals(2, diff.months)

        val d = DateTimeCalculator.addDurations(DurationValue(1, 45, 30), DurationValue(0, 30, 45))
        assertEquals("02:16:15", d.formatted())
    }

    @Test
    fun unitConverter_temperatureAndFuel() {
        val tempUnits = UnitConverterData.unitsFor(UnitCategory.TEMPERATURE)
        val c = tempUnits.first { it.id == "c" }
        val f = tempUnits.first { it.id == "f" }
        val boilingF = UnitConverterData.convert(UnitCategory.TEMPERATURE, BigDecimal("100"), c, f)!!
        assertEquals(0, boilingF.compareTo(BigDecimal("212")))

        val fuelUnits = UnitConverterData.unitsFor(UnitCategory.FUEL)
        val kml = fuelUnits.first { it.id == "kml" }
        val l100 = fuelUnits.first { it.id == "l100" }
        assertEquals(0, UnitConverterData.convert(UnitCategory.FUEL, BigDecimal("20"), kml, l100)!!.compareTo(BigDecimal("5")))
    }

    @Test
    fun financeAndHealth_formulas() {
        val tip = FinanceAndHealthEngine.calculateTip(BigDecimal("100"), BigDecimal("15"), 2, TipRounding.NONE)
        assertEquals(0, tip.perPersonTotal.compareTo(BigDecimal("57.50")))

        val loan = FinanceAndHealthEngine.calculateLoan(BigDecimal("120000"), BigDecimal("12"), 12)!!
        assertEquals(12, loan.schedule.size)
        assertEquals(0, loan.schedule.last().remainingBalance.compareTo(BigDecimal.ZERO))

        val bmi = FinanceAndHealthEngine.calculateBmi(BigDecimal("70"), BigDecimal("175"))!!
        assertEquals("Normal", bmi.category)
    }

    @Test
    fun numberFormatter_indianAndEuropeanGrouping() {
        val num = BigDecimal("1234567.89")
        assertEquals("1,234,567.89", NumberFormatter.format(num, NumberFormatStyle.WESTERN))
        assertEquals("12,34,567.89", NumberFormatter.format(num, NumberFormatStyle.INDIAN))
        assertEquals("1.234.567,89", NumberFormatter.format(num, NumberFormatStyle.EUROPEAN))
    }

    @Test
    fun historyExportCodec_jsonRoundTrip() {
        val list = listOf(
            HistoryEntry(expression = "2×(3+4)", result = "14", mode = "STANDARD", timestamp = 1700000000000L, isPinned = true, note = "test")
        )
        val json = HistoryExportCodec.toJson(list)
        val parsed = HistoryExportCodec.fromJson(json)
        assertEquals(1, parsed.size)
        assertEquals("2×(3+4)", parsed.first().expression)
        assertEquals("14", parsed.first().result)
        assertTrue(parsed.first().isPinned)
    }
}
