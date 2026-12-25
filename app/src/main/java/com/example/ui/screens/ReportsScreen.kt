package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.MasroufiUiState
import com.example.ui.components.CategoryBreakdownList
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.EmptyFinanceState
import com.example.ui.components.MonthlyComparisonBarChart
import com.example.ui.components.SectionCard
import com.example.ui.components.SmallInfoChip
import com.example.ui.theme.MasroufiThemeExtras
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils

@Composable
fun ReportsScreen(
    uiState: MasroufiUiState,
    onExportCsv: () -> Unit,
    onShareCsv: () -> Unit,
    onQuickAdd: () -> Unit,
    onLoadExamples: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = uiState.currency.symbolAr
    val semantic = MasroufiThemeExtras.colors
    var includeInstallmentsInBars by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!uiState.hasAnyDataAtAll) {
            item {
                SectionCard(modifier = Modifier.widthIn(max = 720.dp)) {
                    EmptyFinanceState(
                        title = "لا توجد بيانات كافية للتقارير",
                        subtitle = "أضف مصروفات أو أقساط لعرض المقارنة بين الشهور وملخص التصنيفات وتصدير بياناتك إلى CSV.",
                        primaryActionLabel = "إضافة مصروف أو قسط",
                        onPrimaryAction = onQuickAdd,
                        secondaryActionLabel = "إضافة أمثلة اختيارية",
                        onSecondaryAction = onLoadExamples
                    )
                }
            }
        } else {
            // 1. Monthly Comparison Card
            item {
                SectionCard(modifier = Modifier.widthIn(max = 720.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "مقارنة المصروفات بين الشهور",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "آخر 6 شهور حتى ${DateUtils.formatMonthYear(uiState.selectedYearMonth)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.mutedText
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = includeInstallmentsInBars,
                                onCheckedChange = { includeInstallmentsInBars = it }
                            )
                            Text(
                                text = "تضمين دفعات الأقساط المسددة في المقارنة",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        MonthlyComparisonBarChart(
                            points = uiState.monthlyComparison,
                            currencySymbol = currency,
                            includeInstallments = includeInstallmentsInBars
                        )
                    }
                }
            }

            // 2. Category Summary Card
            item {
                SectionCard(modifier = Modifier.widthIn(max = 720.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = "ملخص التصنيفات — ${DateUtils.formatMonthYear(uiState.selectedYearMonth)}",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (uiState.categoryTotals.isEmpty()) {
                            Text(
                                text = "لا توجد مصروفات مسجلة في هذا الشهر لعرض توزيع التصنيفات.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = semantic.mutedText
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                CategoryDonutChart(
                                    totals = uiState.categoryTotals,
                                    currencySymbol = currency,
                                    totalAmount = uiState.selectedMonthExpensesTotal,
                                    chartSize = 160.dp,
                                    strokeWidth = 22.dp
                                )
                            }
                            CategoryBreakdownList(
                                totals = uiState.categoryTotals,
                                currencySymbol = currency
                            )
                        }
                    }
                }
            }

            // 3. Installments Total Summary Card
            item {
                val paidRatio = if (uiState.totalInstallmentsAmount > 0.0) {
                    (uiState.totalInstallmentsPaid / uiState.totalInstallmentsAmount).toFloat().coerceIn(0f, 1f)
                } else 0f

                SectionCard(modifier = Modifier.widthIn(max = 720.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "إجمالي الأقساط",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("إجمالي الالتزامات", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                                Text(
                                    text = CurrencyFormatter.formatAmount(uiState.totalInstallmentsAmount, currency),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("المدفوع", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                                Text(
                                    text = CurrencyFormatter.formatAmount(uiState.totalInstallmentsPaid, currency),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.income
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("المتبقي", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                                Text(
                                    text = CurrencyFormatter.formatAmount(uiState.totalInstallmentsRemaining, currency),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { paidRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = semantic.income,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        if (uiState.overduePaymentsCount > 0) {
                            SmallInfoChip(
                                label = "يوجد ${uiState.overduePaymentsCount} قسط متأخر بقيمة ${CurrencyFormatter.formatAmount(uiState.overduePaymentsTotal, currency)}",
                                icon = Icons.Rounded.WarningAmber,
                                containerColor = semantic.overdueContainer,
                                contentColor = semantic.overdue
                            )
                        }
                    }
                }
            }
        }

        // 4. CSV Export Card (Always available)
        item {
            SectionCard(modifier = Modifier.widthIn(max = 720.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "تصدير البيانات إلى CSV",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "احفظ جميع المصروفات والأقساط ومواعيد الدفعات والدخل الشهري في ملف CSV بترميز UTF-8 متوافق مع Excel وGoogle Sheets.",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.mutedText
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportCsv,
                            shape = RoundedCornerShape(12.dp),
                            enabled = uiState.hasAnyDataAtAll,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_csv_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("حفظ CSV")
                        }
                        OutlinedButton(
                            onClick = onShareCsv,
                            shape = RoundedCornerShape(12.dp),
                            enabled = uiState.hasAnyDataAtAll,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_csv_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("مشاركة CSV")
                        }
                    }
                }
            }
        }
    }
}
