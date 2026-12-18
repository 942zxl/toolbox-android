package com.toolbox.app.tools.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpressionEvaluatorTest {
    private fun eval(expression: String): String {
        val result = ExpressionEvaluator.evaluate(expression)
        assertTrue("Expected success for '$expression' but was $result", result is EvalResult.Success)
        return ExpressionEvaluator.format((result as EvalResult.Success).value)
    }

    private fun evalError(expression: String): EvalError {
        val result = ExpressionEvaluator.evaluate(expression)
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
}
