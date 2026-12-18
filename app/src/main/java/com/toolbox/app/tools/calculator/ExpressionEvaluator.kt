package com.toolbox.app.tools.calculator

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

enum class EvalError { INVALID_EXPRESSION, DIVISION_BY_ZERO }

sealed interface EvalResult {
    data class Success(val value: BigDecimal) : EvalResult
    data class Failure(val error: EvalError) : EvalResult
}

object ExpressionEvaluator {
    private val MATH = MathContext(16, RoundingMode.HALF_UP)
    private val DISPLAY_MATH = MathContext(12, RoundingMode.HALF_UP)

    fun evaluate(expression: String): EvalResult {
        val tokens = tokenize(expression) ?: return EvalResult.Failure(EvalError.INVALID_EXPRESSION)
        if (tokens.isEmpty()) return EvalResult.Failure(EvalError.INVALID_EXPRESSION)
        return try {
            val value = Parser(tokens).parse()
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
                c in "+-*/%" -> {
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
                else -> return null
            }
        }
        return tokens
    }

    private class ParseException(val error: EvalError) : Exception()

    private class Parser(private val tokens: List<Token>) {
        private var pos = 0

        fun parse(): BigDecimal {
            val value = parseExpression()
            if (pos != tokens.size) throw ParseException(EvalError.INVALID_EXPRESSION)
            return value
        }

        private fun peek(): Token? = tokens.getOrNull(pos)

        private fun next(): Token = tokens[pos++]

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
            return parsePostfix()
        }

        private fun parsePostfix(): BigDecimal {
            var value = parsePrimary()
            while (true) {
                val t = peek()
                if (t is Token.Op && t.char == '%') {
                    next()
                    value = value.multiply(BigDecimal("0.01"), MATH)
                } else {
                    break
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
                is Token.LParen -> {
                    next()
                    val value = parseExpression()
                    if (peek() !is Token.RParen) throw ParseException(EvalError.INVALID_EXPRESSION)
                    next()
                    value
                }
                else -> throw ParseException(EvalError.INVALID_EXPRESSION)
            }
        }
    }
}
