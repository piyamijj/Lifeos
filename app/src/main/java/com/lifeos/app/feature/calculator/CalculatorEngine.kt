package com.lifeos.app.feature.calculator

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.*

enum class AngleMode { DEG, RAD }

/**
 * Scientific expression evaluator (pure Kotlin, no eval, unit-tested).
 *
 * Supports + - × ÷ * / ^ % ! ², mod, parentheses (auto-closed at the end), implicit multiplication
 * (2π, 3(4+1), 2sin(30)), constants pi/π/e, variables (A B C M Ans x y ...), and the functions
 * sin cos tan asin acos atan sinh cosh tanh log ln exp sqrt √ cbrt abs floor ceil round.
 * Functions accept "sin(30)" or the short form "sin30".
 */
object ScientificEvaluator {

    private sealed class Tok {
        data class Num(val v: Double) : Tok()
        data class Op(val c: Char) : Tok()
        data class Name(val s: String) : Tok()
    }

    private val functions = setOf(
        "sin", "cos", "tan", "asin", "acos", "atan", "sinh", "cosh", "tanh",
        "log", "ln", "exp", "sqrt", "cbrt", "abs", "floor", "ceil", "round"
    )
    private val constants = setOf("pi", "e")
    // Longest names first so "asin" wins over "a", "exp" over "e".
    private val knownNames = (functions + constants + setOf("mod", "Ans")).sortedByDescending { it.length }

    class CompileException(message: String) : IllegalArgumentException(message)

    /** Tokenized expression that can be evaluated many times (graph sampling). */
    class Compiled internal constructor(private val toks: List<Any>) {
        @Suppress("UNCHECKED_CAST")
        fun eval(angle: AngleMode = AngleMode.DEG, vars: Map<String, Double> = emptyMap()): Double =
            Parser(toks as List<Tok>, angle, vars).parse()
    }

    fun compile(expr: String): Compiled = Compiled(tokenize(expr))

    fun evaluate(expr: String, angle: AngleMode = AngleMode.DEG, vars: Map<String, Double> = emptyMap()): Double =
        compile(expr).eval(angle, vars)

    fun evaluateOrNull(expr: String, angle: AngleMode = AngleMode.DEG, vars: Map<String, Double> = emptyMap()): Double? =
        try { evaluate(expr, angle, vars) } catch (_: Exception) { null }

    /** Display formatting: 12 significant digits, plain for normal magnitudes, scientific otherwise. */
    fun format(v: Double): String {
        if (v == 0.0 || abs(v) < 1e-12) return "0"
        val bd = BigDecimal(v).round(MathContext(12)).stripTrailingZeros()
        val a = abs(v)
        return if (a >= 1e12 || a < 1e-6) bd.toString() else bd.toPlainString()
    }

    private fun tokenize(raw: String): List<Tok> {
        val s = raw.replace('×', '*').replace('÷', '/').replace('−', '-').replace('√', '√').replace(',', '.')
        val out = mutableListOf<Tok>()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c.isWhitespace() -> i++
                c.isDigit() || c == '.' -> {
                    val st = i
                    while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
                    if (i < s.length && (s[i] == 'E') && i + 1 < s.length && (s[i + 1].isDigit() || s[i + 1] == '-' || s[i + 1] == '+')) {
                        i++
                        if (s[i] == '-' || s[i] == '+') i++
                        while (i < s.length && s[i].isDigit()) i++
                    }
                    out.add(Tok.Num(s.substring(st, i).toDoubleOrNull() ?: throw CompileException("number")))
                }
                c == 'π' -> { out.add(Tok.Name("pi")); i++ }
                c == '√' -> { out.add(Tok.Name("sqrt")); i++ }
                c == '²' -> { out.add(Tok.Op('^')); out.add(Tok.Num(2.0)); i++ }
                c == '³' -> { out.add(Tok.Op('^')); out.add(Tok.Num(3.0)); i++ }
                c.isLetter() -> {
                    val rest = s.substring(i)
                    val known = knownNames.firstOrNull { rest.startsWith(it) }
                    if (known != null) { out.add(Tok.Name(known)); i += known.length }
                    else { out.add(Tok.Name(c.toString())); i++ }
                }
                c in "+-*/^%!()" -> { out.add(Tok.Op(c)); i++ }
                else -> throw CompileException("char:$c")
            }
        }
        return out
    }

    private class Parser(
        private val t: List<Tok>,
        private val angle: AngleMode,
        private val vars: Map<String, Double>
    ) {
        private var p = 0

        fun parse(): Double {
            if (t.isEmpty()) throw CompileException("empty")
            val v = expr()
            if (p < t.size) throw CompileException("unexpected")
            return check(v)
        }

        private fun peek(): Tok? = t.getOrNull(p)
        private fun isOp(c: Char) = (peek() as? Tok.Op)?.c == c
        private fun isName(s: String) = (peek() as? Tok.Name)?.s == s

        private fun check(v: Double): Double {
            if (v.isNaN() || v.isInfinite()) throw ArithmeticException("undefined")
            return v
        }

        private fun expr(): Double {
            var v = term()
            while (true) {
                if (isOp('+')) { p++; v += term() }
                else if (isOp('-')) { p++; v -= term() }
                else return v
            }
        }

        private fun startsPrimary(): Boolean = when (val k = peek()) {
            is Tok.Num -> true
            is Tok.Op -> k.c == '('
            is Tok.Name -> k.s != "mod"
            null -> false
        }

        private fun term(): Double {
            var v = unary()
            while (true) {
                when {
                    isOp('*') -> { p++; v *= unary() }
                    isOp('/') -> { p++; val d = unary(); if (d == 0.0) throw ArithmeticException("div0"); v /= d }
                    isName("mod") -> { p++; val d = unary(); if (d == 0.0) throw ArithmeticException("div0"); v = ((v % d) + d) % d }
                    startsPrimary() -> v *= unary() // implicit multiplication
                    else -> return v
                }
            }
        }

        private fun unary(): Double {
            if (isOp('-')) { p++; return -unary() }
            if (isOp('+')) { p++; return unary() }
            return power()
        }

        private fun power(): Double {
            val base = postfix()
            if (isOp('^')) { p++; return base.pow(unary()) }
            return base
        }

        private fun postfix(): Double {
            var v = primary()
            while (true) {
                if (isOp('!')) { p++; v = factorial(v) }
                else if (isOp('%')) { p++; v /= 100.0 }
                else return v
            }
        }

        private fun factorial(v: Double): Double {
            if (v < 0 || v != floor(v) || v > 170) throw ArithmeticException("factorial")
            var r = 1.0
            for (i in 2..v.toInt()) r *= i
            return r
        }

        private fun primary(): Double {
            val k = peek() ?: throw CompileException("unexpected end")
            if (k is Tok.Num) { p++; return k.v }
            if (k is Tok.Op) {
                if (k.c == '(') {
                    p++
                    val v = expr()
                    if (isOp(')')) p++ // missing ")" at the end is auto-closed
                    return v
                }
                throw CompileException("unexpected ${k.c}")
            }
            val n = (k as Tok.Name).s
            p++
            if (n == "pi") return PI
            if (n == "e") return E
            if (n in functions) return applyFn(n, functionArg())
            return vars[n] ?: throw CompileException("unknown:$n")
        }

        /** "sin(30)" or the short form "sin30" / "sin-30". */
        private fun functionArg(): Double {
            if (isOp('(')) return primary()
            if (isOp('-')) { p++; return -functionArg() }
            return postfix()
        }

        private fun rad(x: Double) = if (angle == AngleMode.DEG) Math.toRadians(x) else x
        private fun back(x: Double) = if (angle == AngleMode.DEG) Math.toDegrees(x) else x

        private fun applyFn(n: String, a: Double): Double = when (n) {
            "sin" -> sin(rad(a)).let(::clean)
            "cos" -> cos(rad(a)).let(::clean)
            "tan" -> {
                val r = rad(a)
                if (abs(cos(r)) < 1e-12) throw ArithmeticException("tan")
                clean(tan(r))
            }
            "asin" -> { if (a < -1 || a > 1) throw ArithmeticException("asin"); back(asin(a)) }
            "acos" -> { if (a < -1 || a > 1) throw ArithmeticException("acos"); back(acos(a)) }
            "atan" -> back(atan(a))
            "sinh" -> sinh(a)
            "cosh" -> cosh(a)
            "tanh" -> tanh(a)
            "log" -> { if (a <= 0) throw ArithmeticException("log"); log10(a) }
            "ln" -> { if (a <= 0) throw ArithmeticException("ln"); ln(a) }
            "exp" -> exp(a)
            "sqrt" -> { if (a < 0) throw ArithmeticException("sqrt"); sqrt(a) }
            "cbrt" -> cbrt(a)
            "abs" -> abs(a)
            "floor" -> floor(a)
            "ceil" -> ceil(a)
            "round" -> Math.rint(a)
            else -> throw CompileException("fn:$n")
        }

        private fun clean(x: Double) = if (abs(x) < 1e-12) 0.0 else x
    }
}

/** Backwards-compatible wrapper (degrees mode) used by older tests. */
class CalculatorEngine {
    fun evaluate(expr: String): Double = ScientificEvaluator.evaluate(expr, AngleMode.DEG)
}
