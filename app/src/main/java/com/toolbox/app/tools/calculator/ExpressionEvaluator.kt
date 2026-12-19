package com.toolbox.app.tools.calculator

import java.math.BigDecimal
import java.math.BigInteger
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

enum class EvalError { INVALID_EXPRESSION, DIVISION_BY_ZERO }

enum class AngleMode { DEG, RAD }

sealed interface EvalResult {
    data class Success(val value: BigDecimal) : EvalResult
    data class Failure(val error: EvalError) : EvalResult
}

object ExpressionEvaluator {
    private val MATH = MathContext(16, RoundingMode.HALF_UP)
    private val DISPLAY_MATH = MathContext(12, RoundingMode.HALF_UP)
    private val PERCENT = BigDecimal("0.01")
    private val PI = BigDecimal.valueOf(Math.PI)
    private val E = BigDecimal.valueOf(Math.E)
    private val MAX_POWER = BigInteger.valueOf(10_000)
    private const val MAX_FACTORIAL = 1000
    private const val TRIG_EPSILON = 1e-12

    fun evaluate(expression: String, angleMode: AngleMode = AngleMode.DEG): EvalResult {
        val tokens = tokenize(expression) ?: return EvalResult.Failure(EvalError.INVALID_EXPRESSION)
        if (tokens.isEmpty()) return EvalResult.Failure(EvalError.INVALID_EXPRESSION)
        return try {
            val value = Parser(tokens, angleMode).parse()
            EvalResult.Success(value.round(DISPLAY_MATH).stripTrailingZeros())
        } catch (e: ParseException) {
            EvalResult.Failure(e.error)
        }
    }

    fun format(value: BigDecimal): String {
        val stripped = value.stripTrailingZeros()
        return if (stripped.scale() < 0) stripped.setScale(0).toPlainString() else stripped.toPlainString()
    }

    private sealed interface Token {
        data class Num(val value: BigDecimal) : Token
        data class Op(val char: Char) : Token
        data class Func(val name: String) : Token
        data object LParen : Token
        data object RParen : Token
    }

    private fun tokenize(input: String): List<Token>? {
        val s = input.replace('×', '*').replace('÷', '/')
        val tokens = ArrayList<Token>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || c == '.' -> {
                    val start = i
                    var dots = 0
                    while (i < s.length && (s[i].isDigit() || s[i] == '.')) {
                        if (s[i] == '.') dots++
                        i++
                    }
                    if (dots > 1 || s.substring(start, i) == ".") return null
                    val number = s.substring(start, i).toBigDecimalOrNull() ?: return null
                    tokens.add(Token.Num(number))
                }
                c in "+-*/%^!" -> {
                    tokens.add(Token.Op(c))
                    i++
                }
                c == '(' -> {
                    tokens.add(Token.LParen)
                    i++
                }
                c == ')' -> {
                    tokens.add(Token.RParen)
                    i++
                }
                c == 'π' -> {
                    tokens.add(Token.Num(PI))
                    i++
                }
                c == '√' -> {
                    tokens.add(Token.Func("√"))
                    i++
                }
                c.isLetter() -> {
                    val start = i
                    while (i < s.length && s[i].isLetter()) i++
                    when (val name = s.substring(start, i)) {
                        "sin", "cos", "tan", "ln", "log" -> tokens.add(Token.Func(name))
                        "e" -> tokens.add(Token.Num(E))
                        else -> return null
                    }
                }
                else -> return null
            }
        }
        return tokens
    }

    private class ParseException(val error: EvalError) : Exception()

    private class Parser(private val tokens: List<Token>, private val angleMode: AngleMode) {
        private var pos = 0

        fun parse(): BigDecimal {
            val value = parseExpression()
            if (pos != tokens.size) throw invalid()
            return value
        }

        private fun peek(): Token? = tokens.getOrNull(pos)

        private fun next(): Token = tokens[pos++]

        private fun invalid(): ParseException = ParseException(EvalError.INVALID_EXPRESSION)

        private fun parseExpression(): BigDecimal {
            var value = parseTerm()
            while (true) {
                val t = peek()
                if (t is Token.Op && (t.char == '+' || t.char == '-')) {
                    next()
                    val rhs = parseTerm()
                    value = if (t.char == '+') value.add(rhs, MATH) else value.subtract(rhs, MATH)
                } else {
                    break
                }
            }
            return value
        }

        private fun parseTerm(): BigDecimal {
            var value = parseUnary()
            while (true) {
                val t = peek()
                if (t is Token.Op && (t.char == '*' || t.char == '/')) {
                    next()
                    val rhs = parseUnary()
                    if (t.char == '*') {
                        value = value.multiply(rhs, MATH)
                    } else {
                        if (rhs.signum() == 0) throw ParseException(EvalError.DIVISION_BY_ZERO)
                        value = value.divide(rhs, MATH)
                    }
                } else {
                    break
                }
            }
            return value
        }

        private fun parseUnary(): BigDecimal {
            val t = peek()
            if (t is Token.Op && (t.char == '+' || t.char == '-')) {
                next()
                val value = parseUnary()
                return if (t.char == '-') value.negate() else value
            }
            return parsePower()
        }

        private fun parsePower(): BigDecimal {
            val base = parsePostfix()
            val t = peek()
            if (t is Token.Op && t.char == '^') {
                next()
                val exponent = parseUnary()
                return evaluatePower(base, exponent)
            }
            return base
        }

        private fun parsePostfix(): BigDecimal {
            var value = parsePrimary()
            while (true) {
                val t = peek()
                when {
                    t is Token.Op && t.char == '%' -> {
                        next()
                        value = value.multiply(PERCENT, MATH)
                    }
                    t is Token.Op && t.char == '!' -> {
                        next()
                        value = factorial(value)
                    }
                    else -> break
                }
            }
            return value
        }

        private fun parsePrimary(): BigDecimal {
            return when (val t = peek()) {
                is Token.Num -> {
                    next()
                    t.value
                }
                is Token.Func -> {
                    next()
                    if (peek() !is Token.LParen) throw invalid()
                    next()
                    val arg = parseExpression()
                    if (peek() !is Token.RParen) throw invalid()
                    next()
                    applyFunction(t.name, arg)
                }
                is Token.LParen -> {
                    next()
                    val value = parseExpression()
                    if (peek() !is Token.RParen) throw invalid()
                    next()
                    value
                }
                else -> throw invalid()
            }
        }

        private fun evaluatePower(base: BigDecimal, exponent: BigDecimal): BigDecimal {
            val stripped = exponent.stripTrailingZeros()
            val intExponent = if (stripped.scale() <= 0) {
                try {
                    stripped.toBigIntegerExact()
                } catch (e: ArithmeticException) {
                    throw invalid()
                }
            } else {
                null
            }
            if (intExponent != null) {
                if (intExponent.abs() > MAX_POWER) throw invalid()
                val n = intExponent.toInt()
                if (n < 0) {
                    if (base.signum() == 0) throw ParseException(EvalError.DIVISION_BY_ZERO)
                    return BigDecimal.ONE.divide(base.pow(-n, MATH), MATH)
                }
                return base.pow(n, MATH)
            }
            val result = Math.pow(base.toDouble(), exponent.toDouble())
            if (!result.isFinite()) throw invalid()
            return BigDecimal.valueOf(result)
        }

        private fun factorial(value: BigDecimal): BigDecimal {
            val n = try {
                value.stripTrailingZeros().toBigIntegerExact()
            } catch (e: ArithmeticException) {
                throw invalid()
            }
            if (n.signum() < 0 || n > BigInteger.valueOf(MAX_FACTORIAL.toLong())) throw invalid()
            var result = BigDecimal.ONE
            var i = 2
            val limit = n.toInt()
            while (i <= limit) {
                result = result.multiply(BigDecimal.valueOf(i.toLong()))
                i++
            }
            return result
        }

        private fun applyFunction(name: String, arg: BigDecimal): BigDecimal = when (name) {
            "√" -> {
                if (arg.signum() < 0) throw invalid()
                finiteResult(Math.sqrt(arg.toDouble()))
            }
            "ln" -> {
                if (arg.signum() <= 0) throw invalid()
                finiteResult(Math.log(arg.toDouble()))
            }
            "log" -> {
                if (arg.signum() <= 0) throw invalid()
                finiteResult(Math.log10(arg.toDouble()))
            }
            "sin" -> trigResult(arg) { sin(it) }
            "cos" -> trigResult(arg) { cos(it) }
            "tan" -> {
                val radians = toRadians(arg.toDouble())
                if (abs(cos(radians)) < TRIG_EPSILON) throw invalid()
                finiteResult(tan(radians)).let { result ->
                    if (abs(result.toDouble()) < TRIG_EPSILON) BigDecimal.valueOf(0.0) else result
                }
            }
            else -> throw invalid()
        }

        private fun trigResult(arg: BigDecimal, compute: (Double) -> Double): BigDecimal {
            val value = compute(toRadians(arg.toDouble()))
            if (!value.isFinite()) throw invalid()
            return BigDecimal.valueOf(if (abs(value) < TRIG_EPSILON) 0.0 else value)
        }

        private fun toRadians(x: Double): Double =
            if (angleMode == AngleMode.DEG) Math.toRadians(x) else x

        private fun finiteResult(value: Double): BigDecimal {
            if (!value.isFinite()) throw invalid()
            return BigDecimal.valueOf(value)
        }
    }
}
