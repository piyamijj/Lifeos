package com.lifeos.app.feature.calculator

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.lifeos.app.R
import com.lifeos.app.core.navigation.Screen
import com.lifeos.app.core.theme.CyberBlue
import com.lifeos.app.core.theme.CyberOrange
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

private data class Key(
    val label: String,
    val insert: String = label,
    val shiftLabel: String? = null,
    val shiftInsert: String? = shiftLabel,
    val kind: Kind = Kind.FUNC
)

private enum class Kind { NUM, OP, FUNC, MEM, CLEAR, EQUALS, MODE }

private val keyRows: List<List<Key>> = listOf(
    listOf(Key("SHIFT", kind = Kind.MODE), Key("STO", kind = Kind.MODE), Key("A", kind = Kind.MEM), Key("B", kind = Kind.MEM), Key("C", kind = Kind.MEM)),
    listOf(Key("M", kind = Kind.MEM), Key("Ans"), Key("e"), Key("("), Key(")")),
    listOf(Key("sin", "sin(", "sin⁻¹", "asin("), Key("cos", "cos(", "cos⁻¹", "acos("), Key("tan", "tan(", "tan⁻¹", "atan("), Key("log", "log(", "10ˣ", "10^("), Key("ln", "ln(", "eˣ", "exp(")),
    listOf(Key("√", "sqrt(", "∛", "cbrt("), Key("x²", "^2", "x³", "^3"), Key("xʸ", "^", "|x|", "abs("), Key("x!", "!"), Key("π", "π", "mod", " mod ")),
    listOf(Key("7", kind = Kind.NUM), Key("8", kind = Kind.NUM), Key("9", kind = Kind.NUM), Key("DEL", kind = Kind.CLEAR), Key("AC", kind = Kind.CLEAR)),
    listOf(Key("4", kind = Kind.NUM), Key("5", kind = Kind.NUM), Key("6", kind = Kind.NUM), Key("×", kind = Kind.OP), Key("÷", kind = Kind.OP)),
    listOf(Key("1", kind = Kind.NUM), Key("2", kind = Kind.NUM), Key("3", kind = Kind.NUM), Key("+", kind = Kind.OP), Key("-", kind = Kind.OP)),
    listOf(Key("0", kind = Kind.NUM), Key(".", kind = Kind.NUM), Key("%"), Key("+/-", kind = Kind.OP), Key("=", kind = Kind.EQUALS))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    navController: NavController,
    viewModel: CalculatorViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    var tab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        stringResource(R.string.calc_tab_comp),
        stringResource(R.string.calc_tab_graph),
        stringResource(R.string.calc_tab_history),
        stringResource(R.string.calc_tab_solve)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_calculator)) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                tabs.forEachIndexed { i, title ->
                    Tab(selected = tab == i, onClick = { tab = i }, text = { Text(title, maxLines = 1, fontSize = 12.sp) })
                }
            }
            when (tab) {
                0 -> CompTab(state, viewModel)
                1 -> GraphTab(state, viewModel)
                2 -> HistoryTab(state, viewModel) { tab = 0 }
                else -> SolveTab { navController.navigate(Screen.Solver.route) }
            }
        }
    }
}

// ─── COMP ────────────────────────────────────────────────────────────────────

@Composable
private fun CompTab(state: CalcState, vm: CalculatorViewModel) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Display
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.End) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilterChip(selected = state.angle == AngleMode.DEG, onClick = { if (state.angle != AngleMode.DEG) vm.toggleAngle() }, label = { Text("DEG") })
                        FilterChip(selected = state.angle == AngleMode.RAD, onClick = { if (state.angle != AngleMode.RAD) vm.toggleAngle() }, label = { Text("RAD") })
                    }
                    Text(
                        buildString { if (state.shift) append("SHIFT "); if (state.sto) append("STO") },
                        color = CyberOrange, style = MaterialTheme.typography.labelMedium
                    )
                }
                Text(
                    state.expression.ifEmpty { "0" },
                    fontFamily = FontFamily.Monospace, fontSize = 22.sp, textAlign = TextAlign.End,
                    maxLines = 3, modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
                if (state.preview.isNotEmpty() && state.result.isEmpty()) {
                    Text("= ${state.preview}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace)
                }
                Text(
                    if (state.resultIsError) stringResource(R.string.calc_error) else state.result.ifEmpty { " " },
                    fontSize = 34.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                    color = if (state.resultIsError) MaterialTheme.colorScheme.error else CyberBlue
                )
                val status = when {
                    state.sto -> stringResource(R.string.calc_choose_memory)
                    state.stored != null -> stringResource(R.string.calc_stored, state.stored.first, state.stored.second)
                    else -> null
                }
                if (status != null) Text(status, color = CyberOrange, style = MaterialTheme.typography.labelSmall)
            }
        }

        // Memory strip
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("A", "B", "C", "M", "Ans").forEach { k ->
                Text("$k=${ScientificEvaluator.format(state.memory[k] ?: 0.0)}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
            }
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(R.string.calc_reset_memory),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.clickable { vm.resetMemory() }
            )
        }

        keyRows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { key ->
                    val showShift = state.shift && key.shiftLabel != null
                    val label = when {
                        key.label == "SHIFT" || key.label == "STO" -> key.label
                        showShift -> key.shiftLabel!!
                        else -> key.label
                    }
                    val active = (key.label == "SHIFT" && state.shift) || (key.label == "STO" && state.sto)
                    CalcKey(label, key.kind, active, Modifier.weight(1f)) {
                        when (key.label) {
                            "SHIFT" -> vm.toggleShift()
                            "STO" -> vm.toggleSto()
                            "DEL" -> vm.delete()
                            "AC" -> vm.clear()
                            "=" -> vm.evaluate()
                            "+/-" -> vm.press("-")
                            "A", "B", "C", "M" -> vm.memoryKey(key.label)
                            else -> vm.press(if (showShift) key.shiftInsert!! else key.insert)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcKey(label: String, kind: Kind, active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val bg = when {
        active -> CyberOrange
        kind == Kind.EQUALS -> CyberBlue
        kind == Kind.CLEAR -> MaterialTheme.colorScheme.errorContainer
        kind == Kind.OP -> MaterialTheme.colorScheme.tertiaryContainer
        kind == Kind.NUM -> MaterialTheme.colorScheme.surfaceVariant
        kind == Kind.MEM || kind == Kind.MODE -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val fg = if (kind == Kind.EQUALS || active) Color.Black else MaterialTheme.colorScheme.onSurface
    Button(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.buttonColors(containerColor = bg, contentColor = fg),
        contentPadding = PaddingValues(2.dp)
    ) {
        Text(label, fontSize = if (label.length > 3) 13.sp else 17.sp, maxLines = 1, fontWeight = if (kind == Kind.EQUALS) FontWeight.Bold else FontWeight.Medium)
    }
}

// ─── GRAPH ───────────────────────────────────────────────────────────────────

private val graphColors = listOf(CyberOrange, CyberBlue, Color(0xFF00E676))

@Composable
private fun GraphTab(state: CalcState, vm: CalculatorViewModel) {
    val compiled = state.graphFunctions.map { f ->
        if (f.isBlank()) null else try { ScientificEvaluator.compile(f) } catch (e: Exception) { null }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.graphFunctions.forEachIndexed { i, f ->
            OutlinedTextField(
                value = f,
                onValueChange = { vm.setGraphFunction(i, it) },
                label = { Text(stringResource(R.string.graph_fn_label, i + 1)) },
                singleLine = true,
                isError = f.isNotBlank() && compiled[i] == null,
                modifier = Modifier.fillMaxWidth(),
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, color = graphColors[i])
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = { vm.zoom(1 / 1.5) }) { Icon(Icons.Default.ZoomIn, null); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.graph_zoom_in)) }
            OutlinedButton(onClick = { vm.zoom(1.5) }) { Icon(Icons.Default.ZoomOut, null); Spacer(Modifier.width(4.dp)); Text(stringResource(R.string.graph_zoom_out)) }
            Text("±${ScientificEvaluator.format(state.graphScale)}", style = MaterialTheme.typography.labelMedium)
        }
        val axisColor = MaterialTheme.colorScheme.onSurfaceVariant
        val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        Canvas(
            Modifier.fillMaxWidth().aspectRatio(1f).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
        ) {
            val s = state.graphScale
            val w = size.width
            val h = size.height
            fun px(x: Double) = ((x + s) / (2 * s) * w).toFloat()
            fun py(y: Double) = (h - (y + s) / (2 * s) * h).toFloat()
            // grid every "nice" step
            val raw = s / 5
            val mag = 10.0.pow(floor(log10(raw)))
            val step = listOf(1.0, 2.0, 5.0, 10.0).map { it * mag }.first { it >= raw }
            var g = -floor(s / step) * step
            while (g <= s) {
                drawLine(gridColor, Offset(px(g), 0f), Offset(px(g), h), 1f)
                drawLine(gridColor, Offset(0f, py(g)), Offset(w, py(g)), 1f)
                g += step
            }
            drawLine(axisColor, Offset(px(0.0), 0f), Offset(px(0.0), h), 2f)
            drawLine(axisColor, Offset(0f, py(0.0)), Offset(w, py(0.0)), 2f)
            val n = 400
            compiled.forEachIndexed { idx, c ->
                if (c == null) return@forEachIndexed
                val path = Path()
                var pen = false
                var prevY = 0.0
                for (k in 0..n) {
                    val x = -s + 2 * s * k / n
                    val y = try { c.eval(state.angle, state.memory + ("x" to x)) } catch (e: Exception) { Double.NaN }
                    if (y.isNaN() || y.isInfinite() || abs(y) > s * 50) { pen = false; continue }
                    // break the line across asymptotes (huge jumps between samples)
                    if (pen && abs(y - prevY) > s * 4) pen = false
                    if (!pen) { path.moveTo(px(x), py(y)); pen = true } else path.lineTo(px(x), py(y))
                    prevY = y
                }
                drawPath(path, graphColors[idx], style = Stroke(width = 3f))
            }
        }
    }
}

// ─── HISTORY ─────────────────────────────────────────────────────────────────

@Composable
private fun HistoryTab(state: CalcState, vm: CalculatorViewModel, onPicked: () -> Unit) {
    if (state.history.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(stringResource(R.string.history_empty)) }
        return
    }
    Column(Modifier.fillMaxSize()) {
        TextButton(onClick = { vm.clearHistory() }, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(stringResource(R.string.history_clear))
        }
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(state.history, key = { it.time.toString() + it.expr }) { item ->
                Card(Modifier.fillMaxWidth().clickable { vm.recall(item); onPicked() }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.expr, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodyMedium)
                            Text("= ${item.result}", color = CyberBlue, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                        IconButton(onClick = { vm.deleteHistory(item) }) { Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.delete)) }
                    }
                }
            }
        }
    }
}

// ─── SOLVE (photo + AI) ──────────────────────────────────────────────────────

@Composable
private fun SolveTab(onOpenSolver: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.CameraAlt, null, Modifier.size(64.dp), tint = CyberOrange)
        Text(stringResource(R.string.calc_solve_title), style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Text(stringResource(R.string.calc_solve_desc), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onOpenSolver) { Text(stringResource(R.string.calc_solve_button)) }
    }
}
