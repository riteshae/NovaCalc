package com.example.core.math

import com.example.core.model.AngleMode
import com.example.core.model.EvalErrorType
import com.example.core.model.EvalResult
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.cosh
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan
import kotlin.math.tanh

/**
 * Precision recursive-descent expression parser & evaluator.
 * Uses BigDecimal (DECIMAL128) for arithmetic so expressions like 0.1 + 0.2 yield exact 0.3,
 * and seamlessly evaluates scientific/trig/hyperbolic/logarithmic functions with DEG/RAD/GRAD modes.
 */
object BigDecimalExpressionEngine {

    private val MC = MathContext.DECIMAL128
    private val PI_BD = BigDecimal("3.14159265358979323846264338327950288")
    private val E_BD = BigDecimal("2.71828182845904523536028747135266250")
    private val MAX_ABS_VALUE = BigDecimal("1E300")
    private const val MAX_FACTORIAL = 170

    fun evaluate(
        rawExpression: String,
        angleMode: AngleMode = AngleMode.DEG,
        constants: Map<String, BigDecimal> = emptyMap(),
        autoCloseParens: Boolean = false
    ): EvalResult {
        val cleaned = normalizeExpression(rawExpression, autoCloseParens)
        if (cleaned.isEmpty()) return EvalResult.Error(EvalErrorType.SYNTAX_ERROR, "Empty")

        return try {
            val tokens = tokenize(cleaned)
            if (tokens.isEmpty()) return EvalResult.Error(EvalErrorType.SYNTAX_ERROR)
            val normalizedTokens = insertImplicitMultiplication(tokens)
            val parser = Parser(normalizedTokens, angleMode, constants)
            val value = parser.parseExpression()
            if (parser.hasMore()) {
                return EvalResult.Error(EvalErrorType.SYNTAX_ERROR)
            }
            val sanitized = sanitizeResult(value)
            EvalResult.Success(sanitized)
        } catch (e: EvalException) {
            EvalResult.Error(e.type, e.message ?: e.type.message)
        } catch (_: ArithmeticException) {
            EvalResult.Error(EvalErrorType.DOMAIN_ERROR)
        } catch (_: NumberFormatException) {
            EvalResult.Error(EvalErrorType.SYNTAX_ERROR)
        }
    }

    private fun normalizeExpression(raw: String, autoCloseParens: Boolean): String {
        val replaced = raw
            .trim()
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace('–', '-')
            .replace("²", "^(2)")
            .replace("³", "^(3)")
            .replace("π", "pi")
            .replace("√(", "sqrt(")
            .replace("√", "sqrt ")
            .replace("∛(", "cbrt(")
            .replace("∛", "cbrt ")
            .replace(" ", "")

        if (replaced.isEmpty()) return ""
        if (!autoCloseParens) return replaced

        // Strip trailing binary operator during live preview? No, let caller or parser handle.
        val openCount = replaced.count { it == '(' }
        val closeCount = replaced.count { it == ')' }
        return if (openCount > closeCount) {
            replaced + ")".repeat(openCount - closeCount)
        } else {
            replaced
        }
    }

    private fun sanitizeResult(value: BigDecimal): BigDecimal {
        if (value.abs() > MAX_ABS_VALUE) {
            throw EvalException(EvalErrorType.OVERFLOW)
        }
        if (value.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO
        // Clean near-zero rounding artifacts from transcendentals
        if (value.abs() < BigDecimal("1E-15") && value.abs() > BigDecimal("1E-30")) {
            return BigDecimal.ZERO
        }
        return value.round(MathContext(28, RoundingMode.HALF_UP)).stripTrailingZeros()
    }

    private class EvalException(val type: EvalErrorType, message: String = type.message) :
        RuntimeException(message)

    private sealed class Token {
        data class Number(val value: BigDecimal) : Token()
        data class Ident(val name: String) : Token()
        data class Op(val symbol: Char) : Token() // + - * / ^ % ! ,
        data object LParen : Token()
        data object RParen : Token()
        data object Pipe : Token() // |x|
    }

    private fun tokenize(input: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch.isDigit() || ch == '.' -> {
                    val start = i
                    var hasDot = ch == '.'
                    i++
                    while (i < input.length) {
                        val c = input[i]
                        if (c.isDigit()) {
                            i++
                        } else if (c == '.' && !hasDot) {
                            hasDot = true
                            i++
                        } else if ((c == 'E' || c == 'e') && i + 1 < input.length &&
                            (input[i + 1].isDigit() ||
                                ((input[i + 1] == '+' || input[i + 1] == '-') &&
                                    i + 2 < input.length && input[i + 2].isDigit()))
                        ) {
                            // Scientific notation literal like 1E5 or 2.5E-3
                            i++
                            if (input[i] == '+' || input[i] == '-') i++
                            while (i < input.length && input[i].isDigit()) i++
                            break
                        } else {
                            break
                        }
                    }
                    val numStr = input.substring(start, i)
                    if (numStr == ".") throw EvalException(EvalErrorType.SYNTAX_ERROR)
                    tokens.add(Token.Number(BigDecimal(numStr)))
                }
                ch.isLetter() || ch == '_' -> {
                    val start = i
                    i++
                    while (i < input.length && (input[i].isLetterOrDigit() || input[i] == '_')) {
                        i++
                    }
                    tokens.add(Token.Ident(input.substring(start, i)))
                }
                ch == '(' -> {
                    tokens.add(Token.LParen)
                    i++
                }
                ch == ')' -> {
                    tokens.add(Token.RParen)
                    i++
                }
                ch == '|' -> {
                    tokens.add(Token.Pipe)
                    i++
                }
                ch == 'ⁿ' -> {
                    // Handle ⁿ√ shorthand handled upstream as nrt(
                    i++
                }
                ch in charArrayOf('+', '-', '*', '/', '^', '%', '!', ',') -> {
                    tokens.add(Token.Op(ch))
                    i++
                }
                else -> throw EvalException(EvalErrorType.SYNTAX_ERROR)
            }
        }
        return tokens
    }

    private fun isFunctionName(name: String): Boolean {
        val lower = name.lowercase()
        return lower in setOf(
            "sin", "cos", "tan", "asin", "acos", "atan",
            "sinh", "cosh", "tanh", "asinh", "acosh", "atanh",
            "ln", "log", "log10", "log2",
            "sqrt", "cbrt", "nrt", "abs", "fact", "exp", "exp10", "pow"
        )
    }

    private fun insertImplicitMultiplication(tokens: List<Token>): List<Token> {
        if (tokens.size < 2) return tokens
        val out = mutableListOf<Token>()
        for (i in tokens.indices) {
            val cur = tokens[i]
            if (out.isNotEmpty()) {
                val prev = out.last()
                val prevEndsValue = prev is Token.Number ||
                    prev is Token.RParen ||
                    (prev is Token.Op && (prev.symbol == '!' || prev.symbol == '%')) ||
                    (prev is Token.Ident && !isFunctionName(prev.name))
                val curStartsValue = cur is Token.Number ||
                    cur is Token.LParen ||
                    cur is Token.Ident
                if (prevEndsValue && curStartsValue) {
                    out.add(Token.Op('*'))
                }
            }
            out.add(cur)
        }
        return out
    }

    private class Parser(
        private val tokens: List<Token>,
        private val angleMode: AngleMode,
        private val constants: Map<String, BigDecimal>
    ) {
        private var pos = 0

        fun hasMore(): Boolean = pos < tokens.size

        private fun peek(): Token? = if (pos < tokens.size) tokens[pos] else null
        private fun consume(): Token = tokens[pos++]

        fun parseExpression(): BigDecimal = parseAddSub()

        private fun parseAddSub(): BigDecimal {
            var left = parseMulDiv()
            while (true) {
                val tok = peek()
                if (tok is Token.Op && (tok.symbol == '+' || tok.symbol == '-')) {
                    consume()
                    // Smart percent: A + B% => A + (A * B / 100), A - B% => A - (A * B / 100)
                    val rhs = parseMulDivCheckingPercent(left)
                    left = if (tok.symbol == '+') {
                        left.add(rhs.value, MC)
                    } else {
                        left.subtract(rhs.value, MC)
                    }
                } else {
                    break
                }
            }
            return left
        }

        private data class TermResult(val value: BigDecimal, val wasPercent: Boolean)

        private fun parseMulDivCheckingPercent(baseForPercent: BigDecimal): TermResult {
            val savedPos = pos
            val val1 = parseMulDiv()
            val prevToken = if (pos > savedPos) tokens[pos - 1] else null
            // Check if simple trailing percentage literal like "10%"
            if (prevToken is Token.Op && prevToken.symbol == '%' && pos - savedPos == 2) {
                return TermResult(baseForPercent.multiply(val1, MC), true)
            }
            return TermResult(val1, false)
        }

        private fun parseMulDiv(): BigDecimal {
            var left = parseUnary()
            while (true) {
                val tok = peek()
                if (tok is Token.Op && (tok.symbol == '*' || tok.symbol == '/')) {
                    consume()
                    val right = parseUnary()
                    left = if (tok.symbol == '*') {
                        left.multiply(right, MC)
                    } else {
                        if (right.compareTo(BigDecimal.ZERO) == 0) {
                            throw EvalException(EvalErrorType.DIVISION_BY_ZERO)
                        }
                        left.divide(right, MC)
                    }
                } else {
                    break
                }
            }
            return left
        }

        private fun parseUnary(): BigDecimal {
            val tok = peek()
            if (tok is Token.Op && (tok.symbol == '+' || tok.symbol == '-')) {
                consume()
                val inner = parseUnary()
                return if (tok.symbol == '-') inner.negate(MC) else inner
            }
            return parsePower()
        }

        private fun parsePower(): BigDecimal {
            val base = parsePostfix()
            val tok = peek()
            if (tok is Token.Op && tok.symbol == '^') {
                consume()
                val exponent = parseUnary() // right-associative
                return safePow(base, exponent)
            }
            return base
        }

        private fun parsePostfix(): BigDecimal {
            var value = parsePrimary()
            while (true) {
                val tok = peek()
                when {
                    tok is Token.Op && tok.symbol == '!' -> {
                        consume()
                        value = computeFactorial(value)
                    }
                    tok is Token.Op && tok.symbol == '%' -> {
                        consume()
                        value = value.divide(BigDecimal(100), MC)
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parsePrimary(): BigDecimal {
            val tok = peek() ?: throw EvalException(EvalErrorType.SYNTAX_ERROR)
            return when (tok) {
                is Token.Number -> {
                    consume()
                    tok.value
                }
                is Token.LParen -> {
                    consume()
                    val expr = parseExpression()
                    if (peek() !is Token.RParen) {
                        throw EvalException(EvalErrorType.SYNTAX_ERROR, "Missing )")
                    }
                    consume()
                    expr
                }
                is Token.Pipe -> {
                    consume()
                    val expr = parseExpression()
                    if (peek() !is Token.Pipe) {
                        throw EvalException(EvalErrorType.SYNTAX_ERROR, "Missing |")
                    }
                    consume()
                    expr.abs()
                }
                is Token.Ident -> {
                    consume()
                    val nameLower = tok.name.lowercase()
                    if (isFunctionName(nameLower)) {
                        val args = parseFunctionArgs()
                        evalFunction(nameLower, args)
                    } else {
                        resolveConstant(tok.name)
                    }
                }
                else -> throw EvalException(EvalErrorType.SYNTAX_ERROR)
            }
        }

        private fun parseFunctionArgs(): List<BigDecimal> {
            return if (peek() is Token.LParen) {
                consume()
                val args = mutableListOf<BigDecimal>()
                if (peek() is Token.RParen) {
                    consume()
                    return args
                }
                args.add(parseExpression())
                while (peek() is Token.Op && (peek() as Token.Op).symbol == ',') {
                    consume()
                    args.add(parseExpression())
                }
                if (peek() !is Token.RParen) {
                    throw EvalException(EvalErrorType.SYNTAX_ERROR, "Missing )")
                }
                consume()
                args
            } else {
                listOf(parseUnary())
            }
        }

        private fun resolveConstant(name: String): BigDecimal {
            constants[name]?.let { return it }
            constants.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.let {
                return it.value
            }
            return when (name.lowercase()) {
                "pi" -> PI_BD
                "e" -> E_BD
                else -> throw EvalException(EvalErrorType.SYNTAX_ERROR, "Unknown symbol: $name")
            }
        }

        private fun evalFunction(name: String, args: List<BigDecimal>): BigDecimal {
            return when (name) {
                "sin" -> trigSin(requireOneArg(args))
                "cos" -> trigCos(requireOneArg(args))
                "tan" -> trigTan(requireOneArg(args))
                "asin" -> trigAsin(requireOneArg(args))
                "acos" -> trigAcos(requireOneArg(args))
                "atan" -> trigAtan(requireOneArg(args))
                "sinh" -> toBigDecimal(sinh(requireOneArg(args).toDouble()))
                "cosh" -> toBigDecimal(cosh(requireOneArg(args).toDouble()))
                "tanh" -> toBigDecimal(tanh(requireOneArg(args).toDouble()))
                "asinh" -> {
                    val x = requireOneArg(args).toDouble()
                    toBigDecimal(ln(x + sqrt(x * x + 1.0)))
                }
                "acosh" -> {
                    val x = requireOneArg(args).toDouble()
                    if (x < 1.0) throw EvalException(EvalErrorType.DOMAIN_ERROR)
                    toBigDecimal(ln(x + sqrt(x * x - 1.0)))
                }
                "atanh" -> {
                    val x = requireOneArg(args).toDouble()
                    if (abs(x) >= 1.0) throw EvalException(EvalErrorType.DOMAIN_ERROR)
                    toBigDecimal(0.5 * ln((1.0 + x) / (1.0 - x)))
                }
                "ln" -> {
                    val x = requireOneArg(args)
                    if (x <= BigDecimal.ZERO) throw EvalException(EvalErrorType.DOMAIN_ERROR)
                    toBigDecimal(ln(x.toDouble()))
                }
                "log", "log10" -> {
                    val x = requireOneArg(args)
                    if (x <= BigDecimal.ZERO) throw EvalException(EvalErrorType.DOMAIN_ERROR)
                    toBigDecimal(log10(x.toDouble()))
                }
                "log2" -> {
                    val x = requireOneArg(args)
                    if (x <= BigDecimal.ZERO) throw EvalException(EvalErrorType.DOMAIN_ERROR)
                    toBigDecimal(log2(x.toDouble()))
                }
                "sqrt" -> {
                    val x = requireOneArg(args)
                    if (x < BigDecimal.ZERO) throw EvalException(EvalErrorType.DOMAIN_ERROR)
                    toBigDecimal(sqrt(x.toDouble()))
                }
                "cbrt" -> toBigDecimal(cbrt(requireOneArg(args).toDouble()))
                "nrt" -> {
                    if (args.size != 2) throw EvalException(EvalErrorType.SYNTAX_ERROR)
                    val n = args[0]
                    val x = args[1]
                    if (n.compareTo(BigDecimal.ZERO) == 0) throw EvalException(EvalErrorType.DIVISION_BY_ZERO)
                    val nDouble = n.toDouble()
                    val xDouble = x.toDouble()
                    val isOddInt = nDouble % 1.0 == 0.0 && abs(nDouble.toLong()) % 2L == 1L
                    if (xDouble < 0.0 && !isOddInt) throw EvalException(EvalErrorType.DOMAIN_ERROR)
                    val result = if (xDouble < 0.0) {
                        -abs(xDouble).pow(1.0 / nDouble)
                    } else {
                        xDouble.pow(1.0 / nDouble)
                    }
                    toBigDecimal(result)
                }
                "abs" -> requireOneArg(args).abs()
                "fact" -> computeFactorial(requireOneArg(args))
                "exp" -> toBigDecimal(exp(requireOneArg(args).toDouble()))
                "exp10" -> safePow(BigDecimal.TEN, requireOneArg(args))
                "pow" -> {
                    if (args.size != 2) throw EvalException(EvalErrorType.SYNTAX_ERROR)
                    safePow(args[0], args[1])
                }
                else -> throw EvalException(EvalErrorType.SYNTAX_ERROR)
            }
        }

        private fun requireOneArg(args: List<BigDecimal>): BigDecimal {
            if (args.size != 1) throw EvalException(EvalErrorType.SYNTAX_ERROR)
            return args[0]
        }

        private fun toRadians(value: BigDecimal): Double = when (angleMode) {
            AngleMode.DEG -> Math.toRadians(value.toDouble())
            AngleMode.RAD -> value.toDouble()
            AngleMode.GRAD -> value.toDouble() * Math.PI / 200.0
        }

        private fun fromRadians(rad: Double): BigDecimal {
            val converted = when (angleMode) {
                AngleMode.DEG -> Math.toDegrees(rad)
                AngleMode.RAD -> rad
                AngleMode.GRAD -> rad * 200.0 / Math.PI
            }
            return toBigDecimal(converted)
        }

        private fun trigSin(value: BigDecimal): BigDecimal {
            val deg = angleToDegreesOrNull(value)
            if (deg != null) {
                val mod = ((deg % 360.0) + 360.0) % 360.0
                when {
                    abs(mod - 0.0) < 1e-12 || abs(mod - 180.0) < 1e-12 -> return BigDecimal.ZERO
                    abs(mod - 30.0) < 1e-12 || abs(mod - 150.0) < 1e-12 -> return BigDecimal("0.5")
                    abs(mod - 90.0) < 1e-12 -> return BigDecimal.ONE
                    abs(mod - 210.0) < 1e-12 || abs(mod - 330.0) < 1e-12 -> return BigDecimal("-0.5")
                    abs(mod - 270.0) < 1e-12 -> return BigDecimal("-1")
                }
            }
            return toBigDecimal(sin(toRadians(value)))
        }

        private fun trigCos(value: BigDecimal): BigDecimal {
            val deg = angleToDegreesOrNull(value)
            if (deg != null) {
                val mod = ((deg % 360.0) + 360.0) % 360.0
                when {
                    abs(mod - 0.0) < 1e-12 -> return BigDecimal.ONE
                    abs(mod - 60.0) < 1e-12 || abs(mod - 300.0) < 1e-12 -> return BigDecimal("0.5")
                    abs(mod - 90.0) < 1e-12 || abs(mod - 270.0) < 1e-12 -> return BigDecimal.ZERO
                    abs(mod - 120.0) < 1e-12 || abs(mod - 240.0) < 1e-12 -> return BigDecimal("-0.5")
                    abs(mod - 180.0) < 1e-12 -> return BigDecimal("-1")
                }
            }
            return toBigDecimal(cos(toRadians(value)))
        }

        private fun trigTan(value: BigDecimal): BigDecimal {
            val deg = angleToDegreesOrNull(value)
            if (deg != null) {
                val mod = ((deg % 180.0) + 180.0) % 180.0
                when {
                    abs(mod - 90.0) < 1e-12 -> throw EvalException(EvalErrorType.DOMAIN_ERROR)
                    abs(mod - 0.0) < 1e-12 -> return BigDecimal.ZERO
                    abs(mod - 45.0) < 1e-12 -> return BigDecimal.ONE
                    abs(mod - 135.0) < 1e-12 -> return BigDecimal("-1")
                }
            }
            val rad = toRadians(value)
            val cosVal = cos(rad)
            if (abs(cosVal) < 1e-15) throw EvalException(EvalErrorType.DOMAIN_ERROR)
            return toBigDecimal(sin(rad) / cosVal)
        }

        private fun trigAsin(value: BigDecimal): BigDecimal {
            val d = value.toDouble()
            if (d < -1.0 || d > 1.0) throw EvalException(EvalErrorType.DOMAIN_ERROR)
            return fromRadians(asin(d))
        }

        private fun trigAcos(value: BigDecimal): BigDecimal {
            val d = value.toDouble()
            if (d < -1.0 || d > 1.0) throw EvalException(EvalErrorType.DOMAIN_ERROR)
            return fromRadians(acos(d))
        }

        private fun trigAtan(value: BigDecimal): BigDecimal = fromRadians(atan(value.toDouble()))

        private fun angleToDegreesOrNull(value: BigDecimal): Double? = when (angleMode) {
            AngleMode.DEG -> value.toDouble()
            AngleMode.GRAD -> value.toDouble() * 0.9
            AngleMode.RAD -> null
        }

        private fun safePow(base: BigDecimal, exponent: BigDecimal): BigDecimal {
            if (exponent.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ONE
            if (base.compareTo(BigDecimal.ZERO) == 0) {
                if (exponent < BigDecimal.ZERO) throw EvalException(EvalErrorType.DIVISION_BY_ZERO)
                return BigDecimal.ZERO
            }
            val isIntExp = exponent.stripTrailingZeros().scale() <= 0
            if (isIntExp) {
                val intExp = try {
                    exponent.intValueExact()
                } catch (_: ArithmeticException) {
                    throw EvalException(EvalErrorType.OVERFLOW)
                }
                if (abs(intExp) <= 1000) {
                    return if (intExp >= 0) {
                        base.pow(intExp, MC)
                    } else {
                        BigDecimal.ONE.divide(base.pow(-intExp, MC), MC)
                    }
                }
            }
            val b = base.toDouble()
            val e = exponent.toDouble()
            if (b < 0.0 && !isIntExp) throw EvalException(EvalErrorType.DOMAIN_ERROR)
            return toBigDecimal(b.pow(e))
        }

        private fun computeFactorial(value: BigDecimal): BigDecimal {
            if (value < BigDecimal.ZERO) throw EvalException(EvalErrorType.DOMAIN_ERROR)
            val stripped = value.stripTrailingZeros()
            if (stripped.scale() > 0) throw EvalException(EvalErrorType.DOMAIN_ERROR)
            val n = try {
                stripped.intValueExact()
            } catch (_: ArithmeticException) {
                throw EvalException(EvalErrorType.OVERFLOW)
            }
            if (n > MAX_FACTORIAL) throw EvalException(EvalErrorType.OVERFLOW)
            var result = BigDecimal.ONE
            for (i in 2..n) {
                result = result.multiply(BigDecimal.valueOf(i.toLong()), MC)
            }
            return result
        }

        private fun toBigDecimal(d: Double): BigDecimal {
            if (d.isNaN()) throw EvalException(EvalErrorType.DOMAIN_ERROR)
            if (d.isInfinite()) throw EvalException(EvalErrorType.OVERFLOW)
            return BigDecimal.valueOf(d)
        }
    }
}
