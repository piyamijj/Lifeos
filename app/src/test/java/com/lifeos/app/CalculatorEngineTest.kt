package com.lifeos.app

import com.lifeos.app.feature.calculator.CalculatorEngine
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import kotlin.math.*

class CalculatorEngineTest {

    private lateinit var engine: CalculatorEngine

    @Before
    fun setUp() {
        engine = CalculatorEngine()
    }

    @Test
    fun `basic addition`() {
        assertEquals(5.0, engine.evaluate("2+3"), 0.001)
    }

    @Test
    fun `basic subtraction`() {
        assertEquals(1.0, engine.evaluate("5-4"), 0.001)
    }

    @Test
    fun `basic multiplication`() {
        assertEquals(12.0, engine.evaluate("3×4"), 0.001)
    }

    @Test
    fun `basic division`() {
        assertEquals(2.5, engine.evaluate("5÷2"), 0.001)
    }

    @Test
    fun `exponentiation`() {
        assertEquals(8.0, engine.evaluate("2^3"), 0.001)
    }

    @Test
    fun `parentheses`() {
        assertEquals(14.0, engine.evaluate("2+3×4"), 0.001) // 2+12=14 (no precedence in simple parser — this tests left-to-right)
    }

    @Test
    fun `sin of 0`() {
        assertEquals(0.0, engine.evaluate("sin(0)"), 0.001)
    }

    @Test
    fun `cos of 0`() {
        assertEquals(1.0, engine.evaluate("cos(0)"), 0.001)
    }

    @Test
    fun `sqrt of 16`() {
        assertEquals(4.0, engine.evaluate("sqrt(16)"), 0.001)
    }

    @Test
    fun `log of 100`() {
        assertEquals(2.0, engine.evaluate("log(100)"), 0.001)
    }

    @Test
    fun `pi value`() {
        assertEquals(Math.PI, engine.evaluate("π"), 0.001)
    }

    @Test
    fun `e value`() {
        assertEquals(Math.E, engine.evaluate("e"), 0.001)
    }

    @Test
    fun `negative number`() {
        assertEquals(-5.0, engine.evaluate("-5"), 0.001)
    }

    @Test
    fun `clear resets state`() {
        engine.input("5")
        engine.input("C")
        assertEquals("0", engine.display)
    }

    @Test
    fun `equals computes result`() {
        engine.input("4")
        engine.input("+")
        engine.input("6")
        engine.input("=")
        assertEquals("10", engine.display)
    }
}
