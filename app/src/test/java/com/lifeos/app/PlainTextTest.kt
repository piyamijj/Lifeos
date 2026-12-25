package com.lifeos.app

import com.lifeos.app.feature.ai.data.AiMessage
import com.lifeos.app.feature.ai.data.ChatHistory
import com.lifeos.app.feature.ai.data.PlainText
import org.junit.Assert.assertEquals
import org.junit.Test

class PlainTextTest {
    private fun check(expected: String, input: String) = assertEquals(expected, PlainText.of(input))

    @Test fun latexFromRealAnswers() {
        check("x²/3 - 5x + 6 = 0", "$$ \\frac{x^2}{3} - 5x + 6 = 0 $$")
        check("x = (-b ± √D)/(2a)".replace("(2a)", "2a"), "$$ x = \\frac{-b \\pm \\sqrt{D}}{2a} $$")
        check("x_1 = (15 + 3√17)/2", "$$ x_1 = \\frac{15 + 3\\sqrt{17}}{2} $$")
        check("Sonuç: 42", "Sonuç: \\(\\boxed{42}\\)")
        check("√(9 · 17)'ye eşit", "$\\sqrt{9 \\cdot 17}$'ye eşit")
        check("90° ve 10⁻³", "$90^\\circ$ ve $10^{-3}$")
    }

    @Test fun markdown() {
        check("Başlık\n• bir\n• iki kalın", "### Başlık\n*   bir\n- iki **kalın**")
        check("2*3*4 ve a_b", "2*3*4 ve a_b")
        check("önce\nval x = \"**a**\"", "önce\n```kotlin\nval x = \"**a**\"\n```")
    }

    @Test fun pricesAndPlainTextStay() {
        check("5$ ile 10$ arası", "5$ ile 10$ arası")
        check("$5 and $10 are prices", "$5 and $10 are prices")
        check("سلام، ۲ + ۲ = ۴", "سلام، ۲ + ۲ = ۴")
    }

    @Test fun historyKeepsSystemAndCurrentMessage() {
        val m = listOf(AiMessage("system", "s"), AiMessage("user", "a".repeat(50)), AiMessage("assistant", "b".repeat(50)), AiMessage("user", "c".repeat(60)))
        assertEquals(listOf(m[0], m[2], m[3]), ChatHistory.trim(m, 110))
        assertEquals(listOf(m[0], m[3]), ChatHistory.trim(m, 10))
        assertEquals(m, ChatHistory.trim(m, 1000))
    }
}
