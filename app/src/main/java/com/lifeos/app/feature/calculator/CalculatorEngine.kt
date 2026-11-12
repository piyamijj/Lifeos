package com.lifeos.app.feature.calculator

import kotlin.math.*

class CalculatorEngine {
    private var expression = StringBuilder()
    private var lastResult = ""
    private var justCalculated = false

    val display: String get() = if (expression.isEmpty()) "0" else expression.toString()

    fun input(token: String) {
        when (token) {
            "C" -> { expression.clear(); lastResult = ""; justCalculated = false }
            "⌫" -> if (expression.isNotEmpty()) expression.deleteCharAt(expression.length - 1)
            "=" -> calculate()
            "+/-" -> toggleSign()
            "%" -> percentage()
            else -> {
                if (justCalculated && token.matches(Regex("[0-9.]"))) expression.clear()
                justCalculated = false
                expression.append(token)
            }
        }
    }

    private fun calculate() {
        try {
            val result = evaluate(expression.toString())
            val formatted = if (result == result.toLong().toDouble()) result.toLong().toString()
                            else "%.8g".format(result).trimEnd('0').trimEnd('.')
            lastResult = formatted
            expression.clear()
            expression.append(formatted)
            justCalculated = true
        } catch (_: Exception) {
            expression.clear(); expression.append("Hata"); justCalculated = true
        }
    }

    private fun percentage() {
        try {
            val v = evaluate(expression.toString())
            expression.clear()
            expression.append("%.8g".format(v / 100).trimEnd('0').trimEnd('.'))
        } catch (_: Exception) {}
    }

    private fun toggleSign() {
        val str = expression.toString()
        if (str.startsWith("-")) expression.deleteCharAt(0)
        else if (str.isNotEmpty() && str != "0") expression.insert(0, "-")
    }

    fun evaluate(expr: String): Double {
        val tokens = tokenize(expr)
        val pos = intArrayOf(0)
        return parseExpr(tokens, pos)
    }

    private fun tokenize(expr: String): List<String> {
        val result = mutableListOf<String>(); var i = 0; val e = expr.replace(" ", "")
        while (i < e.length) {
            when {
                e[i].isDigit() || e[i] == '.' -> { val sb = StringBuilder(); while (i < e.length && (e[i].isDigit() || e[i] == '.')) sb.append(e[i++]); result.add(sb.toString()) }
                e[i].isLetter() || e[i] == 'π' -> { val sb = StringBuilder(); while (i < e.length && (e[i].isLetter() || e[i] == 'π')) sb.append(e[i++]); result.add(sb.toString()) }
                else -> result.add(e[i++].toString())
            }
        }
        return result
    }

    private fun parseExpr(t: List<String>, p: IntArray): Double {
        var l = parseTerm(t, p)
        while (p[0] < t.size && (t[p[0]] == "+" || t[p[0]] == "-")) { val op = t[p[0]++]; val r = parseTerm(t, p); l = if (op == "+") l + r else l - r }
        return l
    }

    private fun parseTerm(t: List<String>, p: IntArray): Double {
        var l = parsePower(t, p)
        while (p[0] < t.size && t[p[0]] in listOf("*", "/", "×", "÷")) { val op = t[p[0]++]; val r = parsePower(t, p); l = if (op == "*" || op == "×") l * r else l / r }
        return l
    }

    private fun parsePower(t: List<String>, p: IntArray): Double {
        val base = parseUnary(t, p)
        return if (p[0] < t.size && t[p[0]] == "^") { p[0]++; base.pow(parseUnary(t, p)) } else base
    }

    private fun parseUnary(t: List<String>, p: IntArray): Double {
        if (p[0] < t.size && t[p[0]] == "-") { p[0]++; return -parseFactor(t, p) }
        return parseFactor(t, p)
    }

    private fun parseFactor(t: List<String>, p: IntArray): Double {
        if (p[0] >= t.size) return 0.0
        return when (val tok = t[p[0]]) {
            "(" -> { p[0]++; val r = parseExpr(t, p); if (p[0] < t.size && t[p[0]] == ")") p[0]++; r }
            "sin" -> { p[0]++; sin(Math.toRadians(parseFactor(t, p))) }
            "cos" -> { p[0]++; cos(Math.toRadians(parseFactor(t, p))) }
            "tan" -> { p[0]++; tan(Math.toRadians(parseFactor(t, p))) }
            "sqrt", "√" -> { p[0]++; sqrt(parseFactor(t, p)) }
            "log" -> { p[0]++; log10(parseFactor(t, p)) }
            "ln" -> { p[0]++; ln(parseFactor(t, p)) }
            "abs" -> { p[0]++; abs(parseFactor(t, p)) }
            "π" -> { p[0]++; PI }
            "e" -> { p[0]++; E }
            else -> if (tok.matches(Regex("-?[0-9.]+"))) { p[0]++; tok.toDouble() } else { p[0]++; 0.0 }
        }
    }
}
