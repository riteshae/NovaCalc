package com.example.core.model

import java.math.BigDecimal

enum class CalcMode(val label: String, val shortLabel: String) {
    STANDARD("Standard", "Std"),
    SCIENTIFIC("Scientific", "Sci"),
    PROGRAMMER("Programmer", "Prog"),
    DATE_TIME("Date & Time", "Date"),
    CONVERTER("Converters", "Units"),
    FINANCE("Finance", "Fin")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED")
}

enum class AngleMode(val label: String) {
    DEG("DEG"),
    RAD("RAD"),
    GRAD("GRAD")
}

enum class NumberFormatStyle(val label: String, val example: String) {
    WESTERN("Western", "1,234,567.89"),
    INDIAN("Indian", "12,34,567.89"),
    EUROPEAN("European", "1.234.567,89")
}

enum class WordSize(val label: String, val bits: Int) {
    BYTE("BYTE", 8),
    WORD("WORD", 16),
    DWORD("DWORD", 32),
    QWORD("QWORD", 64);

    val mask: ULong
        get() = when (bits) {
            8 -> 0xFFuL
            16 -> 0xFFFFuL
            32 -> 0xFFFFFFFFuL
            else -> ULong.MAX_VALUE
        }
}

enum class ProgrammerBase(val label: String, val radix: Int) {
    HEX("HEX", 16),
    DEC("DEC", 10),
    OCT("OCT", 8),
    BIN("BIN", 2)
}

enum class EvalErrorType(val message: String) {
    DIVISION_BY_ZERO("Cannot divide by zero"),
    DOMAIN_ERROR("Invalid input"),
    OVERFLOW("Overflow"),
    SYNTAX_ERROR("Syntax error")
}

sealed class EvalResult {
    data class Success(val value: BigDecimal) : EvalResult()
    data class Error(val type: EvalErrorType, val detail: String = type.message) : EvalResult()
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val angleMode: AngleMode = AngleMode.DEG,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val numberFormatStyle: NumberFormatStyle = NumberFormatStyle.WESTERN,
    val decimalPrecision: Int = 10,
    val showLivePreview: Boolean = true,
    val wordSize: WordSize = WordSize.QWORD,
    val programmerBase: ProgrammerBase = ProgrammerBase.DEC
)
