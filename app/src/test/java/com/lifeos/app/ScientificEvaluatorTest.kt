package com.lifeos.app

import com.lifeos.app.feature.calculator.AngleMode
import com.lifeos.app.feature.calculator.ScientificEvaluator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.E
import kotlin.math.PI

class ScientificEvaluatorTest {
    private fun ev(s: String, a: AngleMode = AngleMode.DEG, v: Map<String, Double> = emptyMap()) =
        ScientificEvaluator.evaluate(s, a, v)

    @Test fun precedenceAndUnary() {
        assertEquals(14.0, ev("2+3*4"), 1e-9)
        assertEquals(-4.0, ev("-2^2"), 1e-9)
        assertEquals(512.0, ev("2^3^2"), 1e-9)
        assertEquals(0.25, ev("2^-2"), 1e-9)
    }

    @Test fun implicitMultiplication() {
        assertEquals(2 * PI, ev("2π"), 1e-9)
        assertEquals(15.0, ev("3(4+1)"), 1e-9)
        assertEquals(1.0, ev("2sin(30)"), 1e-9)
        assertEquals(6.0, ev("(1+2)(3-1)"), 1e-9)
    }

    @Test fun angleModes() {
        assertEquals(1.0, ev("sin(90)", AngleMode.DEG), 1e-9)
        assertEquals(1.0, ev("sin(pi/2)", AngleMode.RAD), 1e-9)
        assertEquals(30.0, ev("asin(0.5)", AngleMode.DEG), 1e-9)
        assertEquals(0.0, ev("cos(90)"), 0.0)
    }

    @Test fun shortFunctionForm() {
        assertEquals(3.0, ev("sqrt9"), 1e-9)
        assertEquals(2.0, ev("log100"), 1e-9)
        assertEquals(1.0, ev("sin90"), 1e-9)
    }

    @Test fun factorialPercentMod() {
        assertEquals(120.0, ev("5!"), 1e-9)
        assertEquals(0.5, ev("50%"), 1e-9)
        assertEquals(1.0, ev("7 mod 3"), 1e-9)
        assertEquals(2.0, ev("-7 mod 3"), 1e-9)
    }

    @Test fun variablesAndConstants() {
        assertEquals(10.0, ev("A*2+x", v = mapOf("A" to 3.0, "x" to 4.0)), 1e-9)
        assertEquals(E, ev("e"), 1e-9)
        assertEquals(6.0, ev("Ans+1", v = mapOf("Ans" to 5.0)), 1e-9)
    }

    @Test fun autoClosesParentheses() = assertEquals(14.0, ev("(2+5)*(1+1"), 1e-9)

    @Test fun errorsReturnNull() {
        assertNull(ScientificEvaluator.evaluateOrNull("1/0"))
        assertNull(ScientificEvaluator.evaluateOrNull("sqrt(-1)"))
        assertNull(ScientificEvaluator.evaluateOrNull("2+"))
        assertNull(ScientificEvaluator.evaluateOrNull("foo"))
        assertNull(ScientificEvaluator.evaluateOrNull("log(0)"))
        assertNull(ScientificEvaluator.evaluateOrNull("tan(90)"))
    }

    @Test fun formatting() {
        assertEquals("0.3", ScientificEvaluator.format(0.1 + 0.2))
        assertEquals("1000000", ScientificEvaluator.format(1e6))
        assertEquals("0", ScientificEvaluator.format(1e-15))
        assertEquals("3.14159265359", ScientificEvaluator.format(PI))
    }

    @Test fun compiledReusableForGraph() {
        val c = ScientificEvaluator.compile("x^2")
        assertEquals(9.0, c.eval(vars = mapOf("x" to 3.0)), 1e-9)
        assertEquals(16.0, c.eval(vars = mapOf("x" to 4.0)), 1e-9)
    }
}
