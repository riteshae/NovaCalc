package com.example.core.math

import com.example.core.model.ProgrammerBase
import com.example.core.model.WordSize

enum class BitwiseOp(val label: String) {
    AND("AND"),
    OR("OR"),
    XOR("XOR"),
    NAND("NAND"),
    NOR("NOR"),
    SHL("<<"),
    SHR(">>"),
    USHR(">>>"),
    ADD("+"),
    SUB("−"),
    MUL("×"),
    DIV("÷")
}

object ProgrammerEngine {

    fun mask(value: Long, wordSize: WordSize): Long {
        return (value.toULong() and wordSize.mask).toLong()
    }

    fun toSigned(value: Long, wordSize: WordSize): Long {
        val masked = value.toULong() and wordSize.mask
        return when (wordSize) {
            WordSize.BYTE -> masked.toByte().toLong()
            WordSize.WORD -> masked.toShort().toLong()
            WordSize.DWORD -> masked.toInt().toLong()
            WordSize.QWORD -> masked.toLong()
        }
    }

    fun parseInput(text: String, base: ProgrammerBase, wordSize: WordSize): Long? {
        val cleaned = text.trim().replace(" ", "").replace("_", "")
        if (cleaned.isEmpty() || cleaned == "-") return 0L
        return try {
            val parsed = when (base) {
                ProgrammerBase.DEC -> cleaned.toLong(10)
                else -> cleaned.toULong(base.radix).toLong()
            }
            mask(parsed, wordSize)
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun formatValue(value: Long, base: ProgrammerBase, wordSize: WordSize): String {
        val masked = value.toULong() and wordSize.mask
        return when (base) {
            ProgrammerBase.HEX -> masked.toString(16).uppercase().chunked(4).joinToString(" ")
            ProgrammerBase.DEC -> toSigned(value, wordSize).toString()
            ProgrammerBase.OCT -> masked.toString(8).chunked(3).joinToString(" ")
            ProgrammerBase.BIN -> {
                val raw = masked.toString(2).padStart(wordSize.bits, '0')
                raw.chunked(4).joinToString(" ")
            }
        }
    }

    fun formatCompact(value: Long, base: ProgrammerBase, wordSize: WordSize): String {
        val masked = value.toULong() and wordSize.mask
        return when (base) {
            ProgrammerBase.HEX -> masked.toString(16).uppercase()
            ProgrammerBase.DEC -> toSigned(value, wordSize).toString()
            ProgrammerBase.OCT -> masked.toString(8)
            ProgrammerBase.BIN -> masked.toString(2)
        }
    }

    fun applyBinary(left: Long, right: Long, op: BitwiseOp, wordSize: WordSize): Result<Long> {
        val l = mask(left, wordSize)
        val r = mask(right, wordSize)
        val raw: Long = when (op) {
            BitwiseOp.AND -> l and r
            BitwiseOp.OR -> l or r
            BitwiseOp.XOR -> l xor r
            BitwiseOp.NAND -> (l and r).inv()
            BitwiseOp.NOR -> (l or r).inv()
            BitwiseOp.SHL -> l shl (r.toInt() and 63)
            BitwiseOp.SHR -> toSigned(l, wordSize) shr (r.toInt() and 63)
            BitwiseOp.USHR -> ((l.toULong() and wordSize.mask) shr (r.toInt() and 63)).toLong()
            BitwiseOp.ADD -> toSigned(l, wordSize) + toSigned(r, wordSize)
            BitwiseOp.SUB -> toSigned(l, wordSize) - toSigned(r, wordSize)
            BitwiseOp.MUL -> toSigned(l, wordSize) * toSigned(r, wordSize)
            BitwiseOp.DIV -> {
                val divisor = toSigned(r, wordSize)
                if (divisor == 0L) return Result.failure(ArithmeticException("Cannot divide by zero"))
                toSigned(l, wordSize) / divisor
            }
        }
        return Result.success(mask(raw, wordSize))
    }

    fun applyNot(value: Long, wordSize: WordSize): Long = mask(value.inv(), wordSize)

    fun toggleBit(value: Long, bitIndex: Int, wordSize: WordSize): Long {
        if (bitIndex < 0 || bitIndex >= wordSize.bits) return mask(value, wordSize)
        return mask(value xor (1L shl bitIndex), wordSize)
    }

    fun isBitSet(value: Long, bitIndex: Int, wordSize: WordSize): Boolean {
        val masked = value.toULong() and wordSize.mask
        return ((masked shr bitIndex) and 1uL) == 1uL
    }

    fun asciiInspector(value: Long, wordSize: WordSize): String {
        val byteCount = wordSize.bits / 8
        val masked = value.toULong() and wordSize.mask
        val chars = (byteCount - 1 downTo 0).map { i ->
            val b = ((masked shr (i * 8)) and 0xFFuL).toInt()
            if (b in 32..126) b.toChar() else '.'
        }
        return chars.joinToString("")
    }
}
