package com.mintdroid.launcher.ui.windows

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mintdroid.launcher.ui.theme.MintColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

@Composable
fun CalculatorWindow() {
    var display by remember { mutableStateOf("0") }
    var expr by remember { mutableStateOf("") }
    val history = remember { mutableStateListOf<String>() }

    fun pressToken(tok: String) {
        when (tok) {
            "C" -> {
                display = "0"
                expr = ""
            }
            "⌫" -> {
                expr = if (expr.isNotEmpty()) expr.dropLast(1) else ""
                display = expr.ifEmpty { "0" }
            }
            "=" -> {
                if (expr.isNotBlank()) {
                    val res = evaluateSimpleExpr(expr)
                    history.add(0, "$expr = $res")
                    if (history.size > 10) history.removeAt(history.lastIndex)
                    display = res
                    expr = if (res == "Error") "" else res
                }
            }
            "√" -> {
                val v = expr.toDoubleOrNull() ?: display.toDoubleOrNull()
                if (v != null && v >= 0) {
                    val res = formatCalc(sqrt(v))
                    history.add(0, "√($v) = $res")
                    display = res
                    expr = res
                } else display = "Error"
            }
            "x²" -> {
                val v = expr.toDoubleOrNull() ?: display.toDoubleOrNull()
                if (v != null) {
                    val res = formatCalc(v * v)
                    history.add(0, "($v)² = $res")
                    display = res
                    expr = res
                }
            }
            "sin", "cos", "tan" -> {
                val v = expr.toDoubleOrNull() ?: display.toDoubleOrNull()
                if (v != null) {
                    val rad = Math.toRadians(v)
                    val out = when (tok) {
                        "sin" -> sin(rad)
                        "cos" -> cos(rad)
                        else -> tan(rad)
                    }
                    val res = formatCalc(out)
                    history.add(0, "$tok($v°) = $res")
                    display = res
                    expr = res
                }
            }
            "π" -> {
                expr += formatCalc(PI)
                display = expr
            }
            else -> {
                expr = if (expr == "0" && tok in "0".."9") tok else expr + tok
                display = expr
            }
        }
    }

    val rows = listOf(
        listOf("sin", "cos", "tan", "√", "x²"),
        listOf("C", "(", ")", "%", "/"),
        listOf("7", "8", "9", "×", "⌫"),
        listOf("4", "5", "6", "-", "π"),
        listOf("1", "2", "3", "+", "="),
        listOf("0", ".", "00")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MintColors.WindowBg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // History Strip
        LazyColumn(modifier = Modifier.weight(0.28f).fillMaxWidth()) {
            items(history) { item ->
                Text(item, color = MintColors.TextMuted, fontSize = 11.sp, fontFamily = FontFamily.Monospace, textAlign = TextAlign.End, modifier = Modifier.fillMaxWidth())
            }
        }

        // Display
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MintColors.WindowSurface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = display,
                color = MintColors.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
        }

        // Keypad
        Column(modifier = Modifier.weight(0.72f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { row ->
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { key ->
                        val isEq = key == "="
                        val isOp = key in listOf("+", "-", "×", "/", "%", "C", "⌫")
                        Box(
                            modifier = Modifier
                                .weight(if (key == "0") 2f else 1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        isEq -> MintColors.MintGreen
                                        isOp -> MintColors.MintGreenDark.copy(alpha = 0.45f)
                                        else -> MintColors.WindowSurface
                                    }
                                )
                                .clickable { pressToken(key) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = key,
                                color = if (isEq) MintColors.OnAccent else MintColors.TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = if (isEq || isOp) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatCalc(v: Double): String {
    if (v.isNaN() || v.isInfinite()) return "Error"
    return if (v % 1.0 == 0.0 && v in -1e12..1e12) v.toLong().toString()
    else String.format("%.6f", v).trimEnd('0').trimEnd('.')
}

private fun evaluateSimpleExpr(raw: String): String {
    val clean = raw.replace("×", "*").replace(" ", "")
    return runCatching {
        val parser = object {
            var pos = -1
            var ch = 0
            fun nextChar() { ch = if (++pos < clean.length) clean[pos].code else -1 }
            fun eat(charToEat: Int): Boolean {
                while (ch == ' '.code) nextChar()
                if (ch == charToEat) { nextChar(); return true }
                return false
            }
            fun parse(): Double {
                nextChar()
                val x = parseExpression()
                if (pos < clean.length) error("Unexpected")
                return x
            }
            fun parseExpression(): Double {
                var x = parseTerm()
                while (true) {
                    if (eat('+'.code)) x += parseTerm()
                    else if (eat('-'.code)) x -= parseTerm()
                    else return x
                }
            }
            fun parseTerm(): Double {
                var x = parseFactor()
                while (true) {
                    if (eat('*'.code)) x *= parseFactor()
                    else if (eat('/'.code)) x /= parseFactor()
                    else if (eat('%'.code)) x %= parseFactor()
                    else return x
                }
            }
            fun parseFactor(): Double {
                if (eat('+'.code)) return parseFactor()
                if (eat('-'.code)) return -parseFactor()
                val startPos = pos
                var x: Double
                if (eat('('.code)) {
                    x = parseExpression()
                    eat(')'.code)
                } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                    while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                    x = clean.substring(startPos, pos).toDouble()
                } else error("Unexpected")
                return x
            }
        }
        formatCalc(parser.parse())
    }.getOrDefault("Error")
}
