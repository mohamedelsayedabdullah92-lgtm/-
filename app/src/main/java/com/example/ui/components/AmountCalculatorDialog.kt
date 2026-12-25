package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.ui.theme.MasroufiThemeExtras
import com.example.util.CurrencyFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

@Composable
fun CalculatorTrailingButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "open_calculator_button"
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.testTag(testTag)
    ) {
        Icon(
            imageVector = Icons.Rounded.Calculate,
            contentDescription = "آلة حاسبة",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun AmountCalculatorDialog(
    initialAmountText: String,
    currencySymbol: String,
    onUseResult: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sanitizedInitial = remember(initialAmountText) {
        AmountExpressionEvaluator.normalizeInput(initialAmountText)
            .filter { it.isDigit() || it == '.' }
            .trimStart('.')
    }
    var expression by remember { mutableStateOf(sanitizedInitial) }
    val evaluated = remember(expression) { AmountExpressionEvaluator.evaluate(expression) }
    val semantic = MasroufiThemeExtras.colors

    fun appendOperator(op: String) {
        if (expression.isEmpty()) {
            if (op == "-") expression = "-"
            return
        }
        val last = expression.last()
        expression = if (last in charArrayOf('+', '-', '×', '÷')) {
            expression.dropLast(1) + op
        } else {
            expression + op
        }
    }

    fun appendDot() {
        val currentSegment = expression.split('+', '-', '×', '÷').lastOrNull().orEmpty()
        if (!currentSegment.contains('.')) {
            expression += if (currentSegment.isEmpty()) "0." else "."
        }
    }

    fun appendDigit(digit: String) {
        val currentSegment = expression.split('+', '-', '×', '÷').lastOrNull().orEmpty()
        expression = if (currentSegment == "0" && digit != "0") {
            expression.dropLast(1) + digit
        } else if (currentSegment == "0" && digit == "0") {
            expression
        } else {
            expression + digit
        }
    }

    fun formatClean(value: Double): String {
        val rounded = round(value * 100.0) / 100.0
        return if (abs(rounded - rounded.toLong()) < 0.005) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, semantic.cardBorder),
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "حاسبة المبلغ",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("calculator_cancel_button")
                    ) {
                        Text("إغلاق")
                    }
                }

                // Display (always LTR for clean math readability)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = expression.ifBlank { "0" },
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calculator_expression_text")
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = when {
                                    evaluated == null -> "خطأ حسابي"
                                    else -> "= ${CurrencyFormatter.formatAmount(evaluated, currencySymbol)}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (evaluated == null || evaluated < 0.0) semantic.overdue else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.testTag("calculator_result_text")
                            )
                        }
                    }

                    // Keypad
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Row 1: C, ⌫, ÷, ×
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CalcKey(
                                label = "C",
                                containerColor = semantic.overdueContainer,
                                contentColor = semantic.overdue,
                                onClick = { expression = "" },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_key_clear")
                            )
                            CalcIconKey(
                                onClick = {
                                    if (expression.isNotEmpty()) expression = expression.dropLast(1)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_key_backspace")
                            )
                            CalcKey(
                                label = "÷",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.secondary,
                                onClick = { appendOperator("÷") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_key_div")
                            )
                            CalcKey(
                                label = "×",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.secondary,
                                onClick = { appendOperator("×") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_key_mul")
                            )
                        }

                        // Row 2: 7, 8, 9, -
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CalcKey("7", onClick = { appendDigit("7") }, modifier = Modifier.weight(1f))
                            CalcKey("8", onClick = { appendDigit("8") }, modifier = Modifier.weight(1f))
                            CalcKey("9", onClick = { appendDigit("9") }, modifier = Modifier.weight(1f))
                            CalcKey(
                                label = "-",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary,
                                onClick = { appendOperator("-") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_key_minus")
                            )
                        }

                        // Row 3: 4, 5, 6, +
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CalcKey("4", onClick = { appendDigit("4") }, modifier = Modifier.weight(1f))
                            CalcKey("5", onClick = { appendDigit("5") }, modifier = Modifier.weight(1f))
                            CalcKey("6", onClick = { appendDigit("6") }, modifier = Modifier.weight(1f))
                            CalcKey(
                                label = "+",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.primary,
                                onClick = { appendOperator("+") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_key_plus")
                            )
                        }

                        // Row 4: 1, 2, 3, =
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CalcKey("1", onClick = { appendDigit("1") }, modifier = Modifier.weight(1f))
                            CalcKey("2", onClick = { appendDigit("2") }, modifier = Modifier.weight(1f))
                            CalcKey("3", onClick = { appendDigit("3") }, modifier = Modifier.weight(1f))
                            CalcKey(
                                label = "=",
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                onClick = {
                                    evaluated?.let { expression = formatClean(it) }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("calc_key_equals")
                            )
                        }

                        // Row 5: 0 (wide), ., 00
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CalcKey("0", onClick = { appendDigit("0") }, modifier = Modifier.weight(2f))
                            CalcKey("00", onClick = {
                                appendDigit("0")
                                appendDigit("0")
                            }, modifier = Modifier.weight(1f))
                            CalcKey(".", onClick = { appendDot() }, modifier = Modifier.weight(1f))
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                Button(
                    onClick = {
                        val value = evaluated ?: 0.0
                        if (value >= 0.0) {
                            onUseResult(formatClean(value))
                        }
                    },
                    enabled = evaluated != null && evaluated >= 0.0,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("calculator_use_result_button")
                ) {
                    Text(
                        text = if (evaluated != null && evaluated >= 0.0)
                            "استخدام الناتج (${formatClean(evaluated)} $currencySymbol)"
                        else
                            "أدخل رقمًا موجبًا صحيحًا",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun CalcKey(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    contentColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = contentColor
        )
    }
}

@Composable
private fun CalcIconKey(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "حذف رقم",
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * Safe recursive-descent arithmetic evaluator supporting +, -, multiplication, division, decimals,
 * and Arabic-Indic digits. Never throws on partial expressions.
 */
object AmountExpressionEvaluator {
    fun normalizeInput(input: String): String = input
        .replace('٠', '0')
        .replace('١', '1')
        .replace('٢', '2')
        .replace('٣', '3')
        .replace('٤', '4')
        .replace('٥', '5')
        .replace('٦', '6')
        .replace('٧', '7')
        .replace('٨', '8')
        .replace('٩', '9')
        .replace('٫', '.')
        .replace(',', '.')
        .replace('*', '×')
        .replace('/', '÷')
        .replace(" ", "")

    fun evaluate(raw: String): Double? {
        val cleaned = normalizeInput(raw)
            .trimEnd('+', '-', '×', '÷', '.')
        if (cleaned.isEmpty()) return 0.0
        val parser = Parser(cleaned)
        val result = parser.parseExpression() ?: return null
        if (!parser.isAtEnd() || !result.isFinite()) return null
        return result
    }

    private class Parser(private val text: String) {
        private var pos = 0

        fun isAtEnd(): Boolean = pos >= text.length

        fun parseExpression(): Double? {
            var left = parseTerm() ?: return null
            while (pos < text.length) {
                val op = text[pos]
                if (op != '+' && op != '-') break
                pos++
                val right = parseTerm() ?: return null
                left = if (op == '+') left + right else left - right
            }
            return left
        }

        private fun parseTerm(): Double? {
            var left = parseFactor() ?: return null
            while (pos < text.length) {
                val op = text[pos]
                if (op != '×' && op != '÷') break
                pos++
                val right = parseFactor() ?: return null
                left = if (op == '×') {
                    left * right
                } else {
                    if (abs(right) < 1e-12) return null
                    left / right
                }
            }
            return left
        }

        private fun parseFactor(): Double? {
            if (pos >= text.length) return null
            val ch = text[pos]
            if (ch == '+') {
                pos++
                return parseFactor()
            }
            if (ch == '-') {
                pos++
                val v = parseFactor() ?: return null
                return -v
            }
            val start = pos
            var seenDot = false
            while (pos < text.length) {
                val c = text[pos]
                if (c.isDigit()) {
                    pos++
                } else if (c == '.' && !seenDot) {
                    seenDot = true
                    pos++
                } else {
                    break
                }
            }
            if (pos == start) return null
            return text.substring(start, pos).toDoubleOrNull()
        }
    }
}
