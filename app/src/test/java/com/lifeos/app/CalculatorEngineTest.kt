package com.lifeos.app

import com.lifeos.app.feature.calculator.CalculatorEngine
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import kotlin.math.*

class CalculatorEngineTest {

    private lateinit var engine: CalculatorEngine

    @Before fun setUp() { engine = CalculatorEngine() }

    @Test fun `basic addition`() = assertEquals(5.0, engine.evaluate("2+3"), 1e-9)
    @Test fun `basic subtraction`() = assertEquals(1.0, engine.evaluate("3-2"), 1e-9)
    @Test fun `basic multiplication`() = assertEquals(6.0, engine.evaluate("2*3"), 1e-9)
    @Test fun `basic division`() = assertEquals(2.0, engine.evaluate("6/3"), 1e-9)
    @Test fun `power`() = assertEquals(8.0, engine.evaluate("2^3"), 1e-9)
    @Test fun `sqrt`() = assertEquals(3.0, engine.evaluate("sqrt9"), 1e-9)
    @Test fun `sin 90`() = assertEquals(1.0, engine.evaluate("sin90"), 1e-9)
    @Test fun `cos 0`() = assertEquals(1.0, engine.evaluate("cos0"), 1e-9)
    @Test fun `log 100`() = assertEquals(2.0, engine.evaluate("log100"), 1e-9)
    @Test fun `pi constant`() = assertEquals(PI, engine.evaluate("π"), 1e-9)
    @Test fun `parentheses`() = assertEquals(14.0, engine.evaluate("(2+5)*2"), 1e-9)
    @Test fun `negative number`() = assertEquals(-5.0, engine.evaluate("-5"), 1e-9)
    @Test fun `chained ops`() = assertEquals(10.0, engine.evaluate("2+3*4-4"), 1e-9)
}
