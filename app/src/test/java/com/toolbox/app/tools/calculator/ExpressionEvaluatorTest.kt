package com.toolbox.app.tools.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressionEvaluatorTest {
    private fun eval(expression: String, angleMode: AngleMode = AngleMode.DEG): String {
        val result = ExpressionEvaluator.evaluate(expression, angleMode)
        assertTrue("Expected success for '$expression' but was $result", result is EvalResult.Success)
        return ExpressionEvaluator.format((result as EvalResult.Success).value)
    }

    private fun evalError(expression: String, angleMode: AngleMode = AngleMode.DEG): EvalError {
        val result = ExpressionEvaluator.evaluate(expression, angleMode)
        assertTrue("Expected failure for '$expression' but was $result", result is EvalResult.Failure)
        return (result as EvalResult.Failure).error
    }

    @Test
    fun multiplicationTakesPrecedence() {
        assertEquals("14", eval("2+3*4"))
    }

    @Test
    fun parenthesesOverridePrecedence() {
        assertEquals("20", eval("(2+3)*4"))
    }

    @Test
    fun decimalArithmeticIsExact() {
        assertEquals("0.3", eval("0.1+0.2"))
    }

    @Test
    fun division() {
        assertEquals("2.5", eval("10/4"))
    }

    @Test
    fun repeatingDivisionIsRounded() {
        assertEquals("0.333333333333", eval("1/3"))
    }

    @Test
    fun percentIsDivisionByHundred() {
        assertEquals("0.5", eval("50%"))
        assertEquals("20", eval("200*10%"))
        assertEquals("1.5", eval("50%+1"))
    }

    @Test
    fun unaryMinus() {
        assertEquals("2", eval("-3+5"))
        assertEquals("-6", eval("-(2+4)"))
    }

    @Test
    fun unicodeOperatorsAreAccepted() {
        assertEquals("42", eval("6×7"))
        assertEquals("4", eval("8÷2"))
    }

    @Test
    fun divisionByZero() {
        assertEquals(EvalError.DIVISION_BY_ZERO, evalError("1/0"))
        assertEquals(EvalError.DIVISION_BY_ZERO, evalError("5/(3-3)"))
    }

    @Test
    fun invalidExpressions() {
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("2+"))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("(2+3"))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("2..3"))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("abc"))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("2 3"))
    }

    @Test
    fun formatStripsTrailingZeros() {
        assertEquals("12", ExpressionEvaluator.format(java.math.BigDecimal("12.000")))
        assertEquals("1.5", ExpressionEvaluator.format(java.math.BigDecimal("1.50")))
        assertEquals("1000", ExpressionEvaluator.format(java.math.BigDecimal("1E+3")))
    }

    @Test
    fun squareRoot() {
        assertEquals("3", eval("√(9)"))
        assertEquals("1.41421356237", eval("√(2)"))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("√(-1)"))
    }

    @Test
    fun powers() {
        assertEquals("9", eval("3^2"))
        assertEquals("1024", eval("2^10"))
        assertEquals("512", eval("2^3^2"))
        assertEquals("-4", eval("-2^2"))
        assertEquals("4", eval("(-2)^2"))
        assertEquals("0.125", eval("2^-3"))
        assertEquals("2", eval("4^0.5"))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("(-2)^0.5"))
    }

    @Test
    fun trigonometryInDegrees() {
        assertEquals("0.5", eval("sin(30)"))
        assertEquals("0", eval("cos(90)"))
        assertEquals("0", eval("sin(180)"))
        assertEquals("1", eval("tan(45)"))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("tan(90)"))
    }

    @Test
    fun trigonometryInRadians() {
        assertEquals("1", eval("sin(π/2)", AngleMode.RAD))
        assertEquals("1", eval("cos(0)", AngleMode.RAD))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("tan(π/2)", AngleMode.RAD))
    }

    @Test
    fun logarithms() {
        assertEquals("1", eval("ln(e)"))
        assertEquals("3", eval("log(1000)"))
        assertEquals("2", eval("log(100)"))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("ln(0)"))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("ln(-1)"))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("log(0)"))
    }

    @Test
    fun constants() {
        assertEquals("3.14159265359", eval("π"))
        assertEquals("2.71828182846", eval("e"))
        assertEquals("6.28318530718", eval("2×π"))
    }

    @Test
    fun implicitMultiplicationIsRejected() {
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("2π"))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("2(3+1)"))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("2sin(30)"))
    }

    @Test
    fun factorial() {
        assertEquals("120", eval("5!"))
        assertEquals("1", eval("0!"))
        assertEquals("2", eval("2.0!"))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("(-1)!"))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("2.5!"))
        assertEquals(EvalError.INVALID_EXPRESSION, evalError("1001!"))
    }

    @Test
    fun scientificPrecedence() {
        assertEquals("8", eval("2+3!"))
        assertEquals("64", eval("2^3!"))
        assertEquals("18", eval("2*3^2"))
        assertEquals("-6", eval("-3!"))
    }
}
