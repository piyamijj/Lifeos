package com.lifeos.app.feature.calculator

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.lifeos.app.R
import com.lifeos.app.core.theme.CyberBlue
import com.lifeos.app.core.theme.CyberOrange
import com.lifeos.app.core.theme.CyberPurple
import kotlin.math.*

// ─── Calculator Engine ───────────────────────────────────────────────────────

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
                if (justCalculated && token.matches(Regex("[0-9.]"))) {
                    expression.clear()
                }
                justCalculated = false
                expression.append(token)
            }
        }
    }

    private fun calculate() {
        try {
            val result = evaluate(expression.toString())
            val formatted = if (result == result.toLong().toDouble()) {
                result.toLong().toString()
            } else {
                "%.8g".format(result).trimEnd('0').trimEnd('.')
            }
            lastResult = formatted
            expression.clear()
            expression.append(formatted)
            justCalculated = true
        } catch (_: Exception) {
            expression.clear()
            expression.append("Hata")
            justCalculated = true
        }
    }

    private fun percentage() {
        try {
            val v = evaluate(expression.toString())
            val formatted = "%.8g".format(v / 100).trimEnd('0').trimEnd('.')
            expression.clear()
            expression.append(formatted)
        } catch (_: Exception) {}
    }

    private fun toggleSign() {
        val str = expression.toString()
        if (str.startsWith("-")) {
            expression.deleteCharAt(0)
        } else if (str.isNotEmpty() && str != "0") {
            expression.insert(0, "-")
        }
    }

    // Recursive descent parser for scientific expressions
    fun evaluate(expr: String): Double {
        val tokens = tokenize(expr)
        val pos = intArrayOf(0)
        return parseExpr(tokens, pos)
    }

    private fun tokenize(expr: String): List<String> {
        val result = mutableListOf<String>()
        var i = 0
        val e = expr.replace(" ", "")
        while (i < e.length) {
            when {
                e[i].isDigit() || e[i] == '.' -> {
                    val sb = StringBuilder()
                    while (i < e.length && (e[i].isDigit() || e[i] == '.')) sb.append(e[i++])
                    result.add(sb.toString())
                }
                e[i].isLetter() -> {
                    val sb = StringBuilder()
                    while (i < e.length && e[i].isLetter()) sb.append(e[i++])
                    result.add(sb.toString())
                }
                else -> result.add(e[i++].toString())
            }
        }
        return result
    }

    private fun parseExpr(tokens: List<String>, pos: intArray): Double {
        var left = parseTerm(tokens, pos)
        while (pos[0] < tokens.size && (tokens[pos[0]] == "+" || tokens[pos[0]] == "-")) {
            val op = tokens[pos[0]++]
            val right = parseTerm(tokens, pos)
            left = if (op == "+") left + right else left - right
        }
        return left
    }

    private fun parseTerm(tokens: List<String>, pos: intArray): Double {
        var left = parsePower(tokens, pos)
        while (pos[0] < tokens.size && (tokens[pos[0]] == "*" || tokens[pos[0]] == "/" || tokens[pos[0]] == "×" || tokens[pos[0]] == "÷")) {
            val op = tokens[pos[0]++]
            val right = parsePower(tokens, pos)
            left = if (op == "*" || op == "×") left * right else left / right
        }
        return left
    }

    private fun parsePower(tokens: List<String>, pos: intArray): Double {
        val base = parseUnary(tokens, pos)
        return if (pos[0] < tokens.size && tokens[pos[0]] == "^") {
            pos[0]++
            base.pow(parseUnary(tokens, pos))
        } else base
    }

    private fun parseUnary(tokens: List<String>, pos: intArray): Double {
        if (pos[0] < tokens.size && tokens[pos[0]] == "-") {
            pos[0]++
            return -parseFactor(tokens, pos)
        }
        return parseFactor(tokens, pos)
    }

    private fun parseFactor(tokens: List<String>, pos: intArray): Double {
        if (pos[0] >= tokens.size) return 0.0
        val token = tokens[pos[0]]
        return when {
            token == "(" -> {
                pos[0]++
                val result = parseExpr(tokens, pos)
                if (pos[0] < tokens.size && tokens[pos[0]] == ")") pos[0]++
                result
            }
            token.matches(Regex("-?[0-9.]+")) -> { pos[0]++; token.toDouble() }
            token == "sin" -> { pos[0]++; sin(Math.toRadians(parseFactor(tokens, pos))) }
            token == "cos" -> { pos[0]++; cos(Math.toRadians(parseFactor(tokens, pos))) }
            token == "tan" -> { pos[0]++; tan(Math.toRadians(parseFactor(tokens, pos))) }
            token == "sqrt" || token == "√" -> { pos[0]++; sqrt(parseFactor(tokens, pos)) }
            token == "log" -> { pos[0]++; log10(parseFactor(tokens, pos)) }
            token == "ln" -> { pos[0]++; ln(parseFactor(tokens, pos)) }
            token == "abs" -> { pos[0]++; abs(parseFactor(tokens, pos)) }
            token == "π" -> { pos[0]++; PI }
            token == "e" -> { pos[0]++; E }
            else -> { pos[0]++; 0.0 }
        }
    }
}

// ─── UI ──────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(navController: NavController) {
    val engine = remember { CalculatorEngine() }
    var displayText by remember { mutableStateOf("0") }

    fun onInput(token: String) {
        engine.input(token)
        displayText = engine.display
    }

    val buttons = listOf(
        listOf("C", "(", ")", "⌫"),
        listOf("sin", "cos", "tan", "^"),
        listOf("√", "log", "ln", "π"),
        listOf("7", "8", "9", "÷"),
        listOf("4", "5", "6", "×"),
        listOf("1", "2", "3", "-"),
        listOf("+/-", "0", ".", "+"),
        listOf("e", "%", "=", "="),
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_calculator)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(8.dp)
        ) {
            // Display
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Text(
                    text = displayText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 40.sp),
                    textAlign = TextAlign.End,
                    maxLines = 2,
                    color = CyberBlue,
                    fontWeight = FontWeight.Light
                )
            }

            // Buttons
            buttons.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    row.distinct().forEach { btn ->
                        val span = if (btn == "=" && row.count { it == "=" } > 1) 2 else 1
                        if (span == 2 && row.indexOf(btn) != row.lastIndexOf(btn)) return@forEach
                        CalcButton(
                            label = btn,
                            modifier = Modifier.weight(span.toFloat()),
                            onClick = { onInput(btn) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcButton(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bgColor = when (label) {
        "=" -> CyberBlue
        "C", "⌫" -> MaterialTheme.colorScheme.errorContainer
        "+", "-", "×", "÷", "^" -> CyberPurple.copy(alpha = 0.8f)
        "sin", "cos", "tan", "√", "log", "ln", "π", "e", "abs" -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = when (label) {
        "=" -> Color.White
        "C", "⌫" -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Button(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        colors = ButtonDefaults.buttonColors(containerColor = bgColor, contentColor = textColor),
        contentPadding = PaddingValues(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (label == "=") FontWeight.Bold else FontWeight.Normal
        )
    }
}
