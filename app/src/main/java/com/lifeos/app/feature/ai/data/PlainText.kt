package com.lifeos.app.feature.ai.data

/** Turns LaTeX and Markdown in an answer into readable plain text; the screens show plain text only (pure, unit-tested). */
object PlainText {

    fun of(answer: String): String =
        // Odd parts are ``` code blocks: keep their text as it is, only drop the fence and language line.
        answer.split("```").mapIndexed { i, part ->
            if (i % 2 == 1) part.substringAfter('\n', part).trimEnd() else markdown(math(part))
        }.joinToString("").replace(Regex("\n{3,}"), "\n\n").trim()

    private val symbols = mapOf(
        "cdot" to "·", "times" to "×", "div" to "÷", "pm" to "±", "mp" to "∓", "leq" to "≤", "le" to "≤", "geq" to "≥",
        "ge" to "≥", "neq" to "≠", "ne" to "≠", "approx" to "≈", "equiv" to "≡", "infty" to "∞", "pi" to "π", "theta" to "θ",
        "alpha" to "α", "beta" to "β", "gamma" to "γ", "delta" to "δ", "Delta" to "Δ", "lambda" to "λ", "mu" to "μ",
        "sigma" to "σ", "Sigma" to "Σ", "phi" to "φ", "omega" to "ω", "rho" to "ρ", "epsilon" to "ε",
        "sum" to "Σ", "int" to "∫", "to" to "→", "rightarrow" to "→", "Rightarrow" to "⇒", "implies" to "⇒", "iff" to "⇔",
        "in" to "∈", "cup" to "∪", "cap" to "∩", "circ" to "°", "degree" to "°", "angle" to "∠", "therefore" to "∴",
        "ldots" to "…", "dots" to "…", "cdots" to "…", "quad" to "  ", "qquad" to "  ",
        "left" to "", "right" to "", "displaystyle" to "", "limits" to "",
        "sin" to "sin", "cos" to "cos", "tan" to "tan", "cot" to "cot", "log" to "log", "ln" to "ln", "lim" to "lim", "max" to "max", "min" to "min"
    )

    private fun math(s: String): String {
        if ('\\' !in s && '$' !in s) return s
        var t = s.replace(Regex("\\\\begin\\{\\w+\\*?\\}|\\\\end\\{\\w+\\*?\\}|\\\\[\\[\\]()]|\\$\\$"), "")
        // $x$ is maths only without a space inside the dollar signs, so prices stay untouched.
        t = t.replace(Regex("(?<![\\\\\\w])\\$(?!\\s)([^$\\n]+?)(?<!\\s)\\$(?!\\d)"), "$1")
        // Innermost groups first; a few passes handle nesting.
        repeat(6) {
            t = t.replace(Regex("\\\\(?:text|mathrm|mathbf|mathit|textbf|operatorname|boxed|overline|vec)\\{([^{}]*)\\}"), "$1")
            t = t.replace(Regex("\\\\[dt]?frac\\{([^{}]*)\\}\\{([^{}]*)\\}")) { group(it.groupValues[1]) + "/" + group(it.groupValues[2]) }
            t = t.replace(Regex("\\\\sqrt\\[([^\\]]*)\\]\\{([^{}]*)\\}")) { "(" + it.groupValues[1] + ".) √" + group(it.groupValues[2]) }
            t = t.replace(Regex("\\\\sqrt\\{([^{}]*)\\}")) { "√" + group(it.groupValues[1]) }
            t = t.replace(Regex("\\^\\{([^{}]*)\\}")) { power(it.groupValues[1]) }
            t = t.replace(Regex("_\\{([^{}]*)\\}")) { "_" + group(it.groupValues[1]) }
        }
        t = t.replace("^\\circ", "°").replace(Regex("(?<=[\\w)])\\^(\\d)(?!\\d)")) { power(it.groupValues[1]) }
        t = t.replace(Regex("\\\\([A-Za-z]+)")) { symbols[it.groupValues[1]] ?: it.value }
        t = t.replace(Regex("\\\\\\\\"), "\n").replace(Regex("\\\\[,;:! ]"), " ").replace(Regex("\\\\([%$#&_{}])")) { it.groupValues[1] }
        return t
    }

    /** Brackets only when the content is more than one term, number or name. */
    private fun group(s: String): String = s.trim().let { if (Regex("[\\w.,²³√^]+").matches(it)) it else "($it)" }

    private fun power(s: String): String {
        val sup = "⁰¹²³⁴⁵⁶⁷⁸⁹"
        val e = s.trim()
        return when {
            e == "\\circ" -> "°"
            e.isNotEmpty() && e.all { it in '0'..'9' || it == '-' } -> e.map { if (it == '-') '⁻' else sup[it - '0'] }.joinToString("")
            else -> "^" + group(e)
        }
    }

    private fun markdown(s: String): String = s
        .replace(Regex("(?m)^ {0,3}#{1,6} +(.*?) *#*$"), "$1")
        .replace(Regex("(?m)^ {0,3}([-*_])( *\\1){2,} *$"), "")
        .replace(Regex("(?m)^( *)[*+-] +"), "$1• ")
        .replace(Regex("\\*\\*(?=\\S)(.+?)(?<=\\S)\\*\\*"), "$1")
        .replace(Regex("(?<![\\w*])\\*(?=[^\\s*])([^*\\n]+?)(?<=[^\\s*])\\*(?![\\w*])"), "$1")
        .replace(Regex("`([^`\\n]+)`"), "$1")
}
