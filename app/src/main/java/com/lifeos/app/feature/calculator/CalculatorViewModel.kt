package com.lifeos.app.feature.calculator

import android.content.Context
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

data class HistoryItem(val expr: String, val result: String, val time: Long)

data class CalcState(
    val expression: String = "",
    val result: String = "",
    val resultIsError: Boolean = false,
    val preview: String = "",
    val angle: AngleMode = AngleMode.DEG,
    val shift: Boolean = false,
    val sto: Boolean = false,
    val memory: Map<String, Double> = mapOf("A" to 0.0, "B" to 0.0, "C" to 0.0, "M" to 0.0, "Ans" to 0.0),
    val history: List<HistoryItem> = emptyList(),
    /** Set after STO: (variable, formatted value) so the screen can show a localized message. */
    val stored: Pair<String, String>? = null,
    val graphFunctions: List<String> = listOf("x^2", "sin(x)", ""),
    val graphScale: Double = 10.0
)

/**
 * fx-style scientific calculator state. History, memory variables, angle mode and graph functions
 * are kept in plain SharedPreferences (no sensitive data).
 */
@HiltViewModel
class CalculatorViewModel @Inject constructor(
    @ApplicationContext context: Context
) : ViewModel() {

    private val prefs: SharedPreferences = context.getSharedPreferences("calculator", Context.MODE_PRIVATE)
    private val gson = Gson()
    private var justEvaluated = false

    private val _state = MutableStateFlow(load())
    val state: StateFlow<CalcState> = _state.asStateFlow()

    private fun load(): CalcState {
        val mem = listOf("A", "B", "C", "M", "Ans").associateWith { prefs.getString("mem_$it", "0")?.toDoubleOrNull() ?: 0.0 }
        val histType = object : TypeToken<List<HistoryItem>>() {}.type
        val hist: List<HistoryItem> = try {
            gson.fromJson(prefs.getString("history", "[]"), histType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        val fns = (0 until 3).map { prefs.getString("graph_$it", null) ?: listOf("x^2", "sin(x)", "")[it] }
        val angle = if (prefs.getString("angle", "DEG") == "RAD") AngleMode.RAD else AngleMode.DEG
        return CalcState(angle = angle, memory = mem, history = hist, graphFunctions = fns)
    }

    private fun vars(s: CalcState) = s.memory

    private fun update(block: (CalcState) -> CalcState) {
        _state.value = block(_state.value)
    }

    private fun withPreview(s: CalcState): CalcState {
        val e = s.expression
        if (e.isBlank() || Regex("[+\\-*/×÷^(]$").containsMatchIn(e)) return s.copy(preview = "")
        val v = ScientificEvaluator.evaluateOrNull(e, s.angle, vars(s))
        return s.copy(preview = v?.let { ScientificEvaluator.format(it) } ?: "")
    }

    fun press(token: String) {
        update { s ->
            var expr = s.expression
            if (justEvaluated) {
                // An operator continues from the last answer; anything else starts a new expression.
                expr = if (token in listOf("+", "-", "×", "÷", "^", "^2", "^3", "!", "%")) "Ans" else ""
            }
            justEvaluated = false
            withPreview(s.copy(expression = expr + token, result = "", resultIsError = false, shift = false, stored = null))
        }
    }

    fun delete() {
        justEvaluated = false
        update { s ->
            val fns = listOf("asin(", "acos(", "atan(", "sinh(", "cosh(", "tanh(", "sin(", "cos(", "tan(", "log(", "ln(", "exp(", "sqrt(", "cbrt(", "abs(", " mod ")
            val e = s.expression
            val cut = fns.firstOrNull { e.endsWith(it) }?.length ?: if (e.endsWith("Ans")) 3 else 1
            withPreview(s.copy(expression = e.dropLast(cut), stored = null))
        }
    }

    fun clear() {
        justEvaluated = false
        update { it.copy(expression = "", result = "", resultIsError = false, preview = "", shift = false, sto = false, stored = null) }
    }

    fun evaluate() {
        val s = _state.value
        if (s.expression.isBlank()) return
        val v = ScientificEvaluator.evaluateOrNull(s.expression, s.angle, vars(s))
        if (v == null) {
            update { it.copy(result = "", resultIsError = true, preview = "") }
            return
        }
        val text = ScientificEvaluator.format(v)
        val mem = s.memory + ("Ans" to v)
        val history = (listOf(HistoryItem(s.expression, text, System.currentTimeMillis())) + s.history).take(100)
        justEvaluated = true
        prefs.edit().putString("mem_Ans", v.toString()).putString("history", gson.toJson(history)).apply()
        update { it.copy(result = text, resultIsError = false, preview = "", memory = mem, history = history, shift = false) }
    }

    fun toggleAngle() {
        update {
            val next = if (it.angle == AngleMode.DEG) AngleMode.RAD else AngleMode.DEG
            prefs.edit().putString("angle", next.name).apply()
            withPreview(it.copy(angle = next))
        }
    }

    fun toggleShift() = update { it.copy(shift = !it.shift) }
    fun toggleSto() = update { it.copy(sto = !it.sto, stored = null) }

    /** A/B/C/M: in STO mode saves the current value, otherwise inserts the variable. */
    fun memoryKey(name: String) {
        val s = _state.value
        if (!s.sto) { press(name); return }
        val value = s.result.toDoubleOrNull()
            ?: ScientificEvaluator.evaluateOrNull(s.expression, s.angle, vars(s))
            ?: 0.0
        prefs.edit().putString("mem_$name", value.toString()).apply()
        update { it.copy(memory = it.memory + (name to value), sto = false, stored = name to ScientificEvaluator.format(value)) }
    }

    fun resetMemory() {
        val zero = mapOf("A" to 0.0, "B" to 0.0, "C" to 0.0, "M" to 0.0, "Ans" to 0.0)
        prefs.edit().apply { zero.keys.forEach { putString("mem_$it", "0") } }.apply()
        update { withPreview(it.copy(memory = zero)) }
    }

    fun recall(item: HistoryItem) {
        justEvaluated = false
        update { withPreview(it.copy(expression = item.expr, result = item.result, resultIsError = false)) }
    }

    fun deleteHistory(item: HistoryItem) {
        update {
            val h = it.history - item
            prefs.edit().putString("history", gson.toJson(h)).apply()
            it.copy(history = h)
        }
    }

    fun clearHistory() {
        prefs.edit().putString("history", "[]").apply()
        update { it.copy(history = emptyList()) }
    }

    fun setGraphFunction(index: Int, text: String) {
        prefs.edit().putString("graph_$index", text).apply()
        update { it.copy(graphFunctions = it.graphFunctions.toMutableList().also { l -> l[index] = text }) }
    }

    fun zoom(factor: Double) = update { it.copy(graphScale = (it.graphScale * factor).coerceIn(0.5, 1000.0)) }
}
