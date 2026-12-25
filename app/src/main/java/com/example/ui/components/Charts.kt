package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryTotal
import com.example.data.model.MonthlyComparisonPoint
import com.example.ui.theme.MasroufiThemeExtras
import com.example.util.CurrencyFormatter
import kotlin.math.max

@Composable
fun CategoryDonutChart(
    totals: List<CategoryTotal>,
    currencySymbol: String,
    totalAmount: Double,
    modifier: Modifier = Modifier,
    chartSize: Dp = 148.dp,
    strokeWidth: Dp = 20.dp
) {
    var playAnim by remember { mutableStateOf(false) }
    LaunchedEffect(totals) { playAnim = true }
    val sweepScale by animateFloatAsState(
        targetValue = if (playAnim) 1f else 0f,
        animationSpec = tween(durationMillis = 550),
        label = "donut_sweep"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier.size(chartSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            val topLeft = Offset(inset, inset)

            // Base ring track
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
            )

            if (totals.isNotEmpty() && totalAmount > 0.0) {
                var startAngle = -90f
                val gap = if (totals.size > 1) 2.5f else 0f
                totals.forEach { item ->
                    val rawSweep = (item.percentage * 360f * sweepScale)
                    val sweep = (rawSweep - gap).coerceAtLeast(1.5f)
                    drawArc(
                        color = item.category.color,
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                    startAngle += rawSweep
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "الإجمالي",
                style = MaterialTheme.typography.labelSmall,
                color = MasroufiThemeExtras.colors.mutedText
            )
            Text(
                text = CurrencyFormatter.formatCompactNumber(totalAmount),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = currencySymbol,
                style = MaterialTheme.typography.labelSmall,
                color = MasroufiThemeExtras.colors.mutedText
            )
        }
    }
}

@Composable
fun CategoryBreakdownList(
    totals: List<CategoryTotal>,
    currencySymbol: String,
    modifier: Modifier = Modifier,
    maxItems: Int = Int.MAX_VALUE
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        totals.take(maxItems).forEach { item ->
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(item.category.color)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = item.category.labelAr,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${(item.percentage * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MasroufiThemeExtras.colors.mutedText
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = CurrencyFormatter.formatAmount(item.amount, currencySymbol),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                LinearProgressIndicator(
                    progress = { item.percentage.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = item.category.color,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}

@Composable
fun MonthlyComparisonBarChart(
    points: List<MonthlyComparisonPoint>,
    currencySymbol: String,
    includeInstallments: Boolean,
    modifier: Modifier = Modifier
) {
    val expensesColor = MaterialTheme.colorScheme.primary
    val installmentsColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    val maxValue = remember(points, includeInstallments) {
        val m = points.maxOfOrNull {
            if (includeInstallments) it.expensesTotal + it.installmentsPaidTotal else it.expensesTotal
        } ?: 0.0
        max(m, 100.0)
    }

    var playAnim by remember { mutableStateOf(false) }
    LaunchedEffect(points, includeInstallments) { playAnim = true }
    val heightScale by animateFloatAsState(
        targetValue = if (playAnim) 1f else 0f,
        animationSpec = tween(durationMillis = 500),
        label = "bar_height"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        // Legend
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = expensesColor, label = "المصروفات")
            if (includeInstallments) {
                LegendDot(color = installmentsColor, label = "أقساط مدفوعة")
            }
        }

        // Bar canvas + bottom labels
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
        ) {
            val h = size.height
            val w = size.width
            val topPadding = 12.dp.toPx()
            val usableH = h - topPadding

            // Horizontal guide lines
            repeat(3) { idx ->
                val y = topPadding + usableH * (idx / 2f)
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            if (points.isNotEmpty()) {
                val slotW = w / points.size
                val barW = (slotW * 0.48f).coerceAtMost(32.dp.toPx())
                points.forEachIndexed { i, point ->
                    val centerX = slotW * i + slotW / 2f
                    val expH = ((point.expensesTotal / maxValue).toFloat() * usableH * heightScale)
                        .coerceAtLeast(if (point.expensesTotal > 0) 4.dp.toPx() else 0f)
                    val instH = if (includeInstallments) {
                        ((point.installmentsPaidTotal / maxValue).toFloat() * usableH * heightScale)
                            .coerceAtLeast(if (point.installmentsPaidTotal > 0) 4.dp.toPx() else 0f)
                    } else 0f

                    val barLeft = centerX - barW / 2f
                    val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                    if (expH > 0f) {
                        drawRoundRect(
                            color = expensesColor,
                            topLeft = Offset(barLeft, h - expH),
                            size = Size(barW, expH),
                            cornerRadius = radius
                        )
                    }
                    if (instH > 0f) {
                        drawRoundRect(
                            color = installmentsColor,
                            topLeft = Offset(barLeft, (h - expH - instH).coerceAtLeast(0f)),
                            size = Size(barW, instH),
                            cornerRadius = radius
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { point ->
                val value = if (includeInstallments) {
                    point.expensesTotal + point.installmentsPaidTotal
                } else {
                    point.expensesTotal
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = point.labelShort,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (value > 0) CurrencyFormatter.formatCompactNumber(value) else "0",
                        style = MaterialTheme.typography.labelSmall,
                        color = MasroufiThemeExtras.colors.mutedText,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(4.dp))
        Text(
            text = "الأعلى خلال الفترة: ${CurrencyFormatter.formatAmount(maxValue, currencySymbol)}",
            style = MaterialTheme.typography.labelSmall,
            color = MasroufiThemeExtras.colors.mutedText
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MasroufiThemeExtras.colors.mutedText
        )
    }
}
