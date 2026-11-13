package com.lifeos.app.feature.calculator

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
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
