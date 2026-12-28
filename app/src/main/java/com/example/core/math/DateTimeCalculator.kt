package com.example.core.math

import java.util.Calendar
import java.util.GregorianCalendar
import kotlin.math.abs

data class SimpleDate(val year: Int, val month: Int, val day: Int) {
    fun toDisplayString(): String = "%04d-%02d-%02d".format(year, month, day)

    companion object {
        fun today(): SimpleDate {
            val cal = Calendar.getInstance()
            return SimpleDate(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH)
            )
        }
    }
}

data class DateDifference(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Long,
    val totalWeeks: Long,
    val remainingDaysAfterWeeks: Long,
    val totalHours: Long,
    val isNegative: Boolean
)

data class DurationValue(
    val hours: Long,
    val minutes: Long,
    val seconds: Long
) {
    fun toTotalSeconds(): Long = hours * 3600L + minutes * 60L + seconds

    fun formatted(): String {
        val neg = toTotalSeconds() < 0
        val total = abs(toTotalSeconds())
        val h = total / 3600L
        val m = (total % 3600L) / 60L
        val s = total % 60L
        val sign = if (neg) "−" else ""
        return "$sign%02d:%02d:%02d".format(h, m, s)
    }

    companion object {
        fun fromSeconds(totalSeconds: Long): DurationValue {
            val neg = totalSeconds < 0
            val absSec = abs(totalSeconds)
            val h = absSec / 3600L
            val m = (absSec % 3600L) / 60L
            val s = absSec % 60L
            return if (neg) DurationValue(-h, -m, -s) else DurationValue(h, m, s)
        }
    }
}

/**
 * Pure Gregorian Calendar & Julian Day Number calculator.
 * Compatible with Android API 24+ without requiring core library desugaring.
 */
object DateTimeCalculator {

    fun isLeapYear(year: Int): Boolean =
        (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

    fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 30
    }

    fun isValidDate(year: Int, month: Int, day: Int): Boolean {
        if (year !in 1..9999 || month !in 1..12) return false
        return day in 1..daysInMonth(year, month)
    }

    fun toJulianDay(date: SimpleDate): Long {
        val a = (14 - date.month) / 12
        val y = date.year + 4800 - a
        val m = date.month + 12 * a - 3
        return date.day.toLong() + (153L * m + 2) / 5 + 365L * y + y / 4 - y / 100 + y / 400 - 32045
    }

    fun difference(from: SimpleDate, to: SimpleDate): DateDifference {
        val jdFrom = toJulianDay(from)
        val jdTo = toJulianDay(to)
        val isNegative = jdTo < jdFrom
        val start = if (isNegative) to else from
        val end = if (isNegative) from else to
        val totalDays = abs(jdTo - jdFrom)

        var years = end.year - start.year
        var months = end.month - start.month
        var days = end.day - start.day

        if (days < 0) {
            months -= 1
            val prevMonthYear = if (end.month == 1) end.year - 1 else end.year
            val prevMonth = if (end.month == 1) 12 else end.month - 1
            days += daysInMonth(prevMonthYear, prevMonth)
        }
        if (months < 0) {
            years -= 1
            months += 12
        }

        return DateDifference(
            years = years,
            months = months,
            days = days,
            totalDays = totalDays,
            totalWeeks = totalDays / 7L,
            remainingDaysAfterWeeks = totalDays % 7L,
            totalHours = totalDays * 24L,
            isNegative = isNegative
        )
    }

    fun add(date: SimpleDate, years: Int = 0, months: Int = 0, weeks: Int = 0, days: Int = 0): SimpleDate {
        val cal = GregorianCalendar(date.year, date.month - 1, date.day)
        cal.add(Calendar.YEAR, years)
        cal.add(Calendar.MONTH, months)
        cal.add(Calendar.DAY_OF_MONTH, weeks * 7 + days)
        return SimpleDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun dayOfWeekName(date: SimpleDate): String {
        val cal = GregorianCalendar(date.year, date.month - 1, date.day)
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SUNDAY -> "Sunday"
            Calendar.MONDAY -> "Monday"
            Calendar.TUESDAY -> "Tuesday"
            Calendar.WEDNESDAY -> "Wednesday"
            Calendar.THURSDAY -> "Thursday"
            Calendar.FRIDAY -> "Friday"
            Calendar.SATURDAY -> "Saturday"
            else -> ""
        }
    }

    fun nextBirthdayCountdown(birthDate: SimpleDate, today: SimpleDate = SimpleDate.today()): Long {
        val clampedDay = birthDate.day.coerceAtMost(daysInMonth(today.year, birthDate.month))
        var next = SimpleDate(today.year, birthDate.month, clampedDay)
        if (toJulianDay(next) < toJulianDay(today)) {
            val nextYear = today.year + 1
            next = SimpleDate(
                nextYear,
                birthDate.month,
                birthDate.day.coerceAtMost(daysInMonth(nextYear, birthDate.month))
            )
        }
        return toJulianDay(next) - toJulianDay(today)
    }

    fun addDurations(a: DurationValue, b: DurationValue): DurationValue =
        DurationValue.fromSeconds(a.toTotalSeconds() + b.toTotalSeconds())

    fun subtractDurations(a: DurationValue, b: DurationValue): DurationValue =
        DurationValue.fromSeconds(a.toTotalSeconds() - b.toTotalSeconds())
}
