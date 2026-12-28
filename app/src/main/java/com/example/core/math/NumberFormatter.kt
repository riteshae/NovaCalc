package com.example.core.math

import com.example.core.model.NumberFormatStyle
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

object NumberFormatter {

    fun format(
        value: BigDecimal,
        style: NumberFormatStyle = NumberFormatStyle.WESTERN,
        maxDecimals: Int = 10,
        useGrouping: Boolean = true
    ): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"

        val abs = value.abs()
        val useScientific = abs >= BigDecimal("1E15") ||
            (abs > BigDecimal.ZERO && abs < BigDecimal("1E-9"))

        val decimalChar = if (style == NumberFormatStyle.EUROPEAN) ',' else '.'
        val groupChar = when (style) {
            NumberFormatStyle.WESTERN, NumberFormatStyle.INDIAN -> ','
            NumberFormatStyle.EUROPEAN -> '.'
        }

        if (useScientific) {
            val rounded = value.round(MathContext(maxDecimals.coerceIn(4, 12), RoundingMode.HALF_UP))
                .stripTrailingZeros()
            val str = rounded.toString()
            return if (decimalChar == ',') str.replace('.', ',') else str
        }

        val scaled = value
            .setScale(maxDecimals.coerceIn(0, 14), RoundingMode.HALF_UP)
            .stripTrailingZeros()
        val plain = scaled.toPlainString()
        val negative = plain.startsWith('-')
        val unsigned = if (negative) plain.substring(1) else plain

        val dotIdx = unsigned.indexOf('.')
        val intPart = if (dotIdx >= 0) unsigned.substring(0, dotIdx) else unsigned
        val fracPart = if (dotIdx >= 0) unsigned.substring(dotIdx + 1) else ""

        val groupedInt = if (useGrouping && intPart.length > 3) {
            applyGrouping(intPart, style, groupChar)
        } else {
            intPart
        }

        val sign = if (negative) "−" else ""
        return if (fracPart.isNotEmpty()) {
            "$sign$groupedInt$decimalChar$fracPart"
        } else {
            "$sign$groupedInt"
        }
    }

    fun formatCurrency(
        value: BigDecimal,
        style: NumberFormatStyle = NumberFormatStyle.WESTERN,
        decimals: Int = 2
    ): String {
        val rounded = value.setScale(decimals, RoundingMode.HALF_UP)
        val plain = rounded.toPlainString()
        val negative = plain.startsWith('-')
        val unsigned = if (negative) plain.substring(1) else plain
        val dotIdx = unsigned.indexOf('.')
        val intPart = if (dotIdx >= 0) unsigned.substring(0, dotIdx) else unsigned
        val fracPart = if (dotIdx >= 0) unsigned.substring(dotIdx + 1) else ""
        val decimalChar = if (style == NumberFormatStyle.EUROPEAN) ',' else '.'
        val groupChar = when (style) {
            NumberFormatStyle.WESTERN, NumberFormatStyle.INDIAN -> ','
            NumberFormatStyle.EUROPEAN -> '.'
        }
        val groupedInt = if (intPart.length > 3) applyGrouping(intPart, style, groupChar) else intPart
        val sign = if (negative) "−" else ""
        return if (decimals > 0) "$sign$groupedInt$decimalChar$fracPart" else "$sign$groupedInt"
    }

    fun formatPlain(value: BigDecimal, maxDecimals: Int = 12): String {
        if (value.compareTo(BigDecimal.ZERO) == 0) return "0"
        return value
            .setScale(maxDecimals.coerceIn(0, 16), RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    fun decimalSeparator(style: NumberFormatStyle): Char =
        if (style == NumberFormatStyle.EUROPEAN) ',' else '.'

    private fun applyGrouping(intPart: String, style: NumberFormatStyle, sep: Char): String {
        val sb = StringBuilder()
        when (style) {
            NumberFormatStyle.INDIAN -> {
                if (intPart.length <= 3) return intPart
                val lastThree = intPart.substring(intPart.length - 3)
                var rest = intPart.substring(0, intPart.length - 3)
                val chunks = mutableListOf<String>()
                while (rest.length > 2) {
                    chunks.add(0, rest.substring(rest.length - 2))
                    rest = rest.substring(0, rest.length - 2)
                }
                if (rest.isNotEmpty()) chunks.add(0, rest)
                sb.append(chunks.joinToString(sep.toString()))
                sb.append(sep)
                sb.append(lastThree)
            }
            NumberFormatStyle.WESTERN, NumberFormatStyle.EUROPEAN -> {
                var count = 0
                for (i in intPart.length - 1 downTo 0) {
                    sb.append(intPart[i])
                    count++
                    if (count == 3 && i != 0) {
                        sb.append(sep)
                        count = 0
                    }
                }
                sb.reverse()
            }
        }
        return sb.toString()
    }
}
