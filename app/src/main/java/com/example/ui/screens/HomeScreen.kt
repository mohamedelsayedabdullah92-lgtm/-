package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppDestination
import com.example.data.model.PaymentStatus
import com.example.data.model.UpcomingPaymentItem
import com.example.ui.MasroufiUiState
import com.example.ui.components.CategoryBreakdownList
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.EmptyFinanceState
import com.example.ui.components.ExampleDataBanner
import com.example.ui.components.SectionCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MasroufiThemeExtras
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils

@Composable
fun HomeScreen(
    uiState: MasroufiUiState,
    onEditIncome: () -> Unit,
    onQuickAdd: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
    onRecordPayment: (UpcomingPaymentItem) -> Unit,
    onOpenBankImport: () -> Unit,
    onLoadExamples: () -> Unit,
    onRemoveExamples: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = uiState.currency.symbolAr
    val semantic = MasroufiThemeExtras.colors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Optional Example Data Banner
        if (uiState.hasAnyExampleData) {
            item {
                ExampleDataBanner(
                    onRemoveExamples = onRemoveExamples,
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }
        }

        // Hero Monthly Overview Card
        item {
            Box(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(semantic.heroStart, semantic.heroEnd)
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "المتبقي من ميزانية ${DateUtils.formatMonthYear(uiState.selectedYearMonth)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = CurrencyFormatter.formatAmount(uiState.selectedMonthRemaining, currency),
                                style = MaterialTheme.typography.displaySmall,
                                color = if (uiState.selectedMonthRemaining < 0.0) Color(0xFFFEE2E2) else Color.White,
                                modifier = Modifier.testTag("home_remaining_amount")
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier
                                .clickable(onClick = onEditIncome)
                                .testTag("edit_income_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "تعديل الدخل",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "الدخل",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Income & Expenses sub-row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HeroMetricBox(
                            label = "إجمالي الدخل",
                            value = CurrencyFormatter.formatAmount(uiState.selectedMonthIncome, currency),
                            icon = Icons.Rounded.ArrowDownward,
                            accentColor = Color(0xFF86EFAC),
                            modifier = Modifier
                                .weight(1f)
                                .clickable(onClick = onEditIncome)
                        )
                        HeroMetricBox(
                            label = "إجمالي المصروفات",
                            value = CurrencyFormatter.formatAmount(
                                uiState.selectedMonthExpensesTotal + uiState.selectedMonthInstallmentsPaidTotal,
                                currency
                            ),
                            icon = Icons.Rounded.ArrowUpward,
                            accentColor = Color(0xFFFDE68A),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onNavigate(AppDestination.EXPENSES) }
                        )
                    }

                    if (uiState.selectedMonthInstallmentsPaidTotal > 0.0) {
                        Text(
                            text = "تشمل ${CurrencyFormatter.formatAmount(uiState.selectedMonthInstallmentsPaidTotal, currency)} دفعات أقساط مسددة هذا الشهر",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Overdue Installments Alert Banner
        if (uiState.overduePaymentsCount > 0) {
            item {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .clickable { onNavigate(AppDestination.INSTALLMENTS) }
                        .testTag("overdue_alert_banner"),
                    shape = MaterialTheme.shapes.large,
                    color = semantic.overdueContainer,
                    border = BorderStroke(1.dp, semantic.overdue.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(semantic.overdue.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = semantic.overdue
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "لديك ${uiState.overduePaymentsCount} قسط متأخر",
                                style = MaterialTheme.typography.titleMedium,
                                color = semantic.onOverdueContainer
                            )
                            Text(
                                text = "الإجمالي المتأخر: ${CurrencyFormatter.formatAmount(uiState.overduePaymentsTotal, currency)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.overdue
                            )
                        }
                        Text(
                            text = "عرض",
                            style = MaterialTheme.typography.labelLarge,
                            color = semantic.overdue
                        )
                    }
                }
            }
        }

        // Bank & InstaPay Messages Quick Card
        item {
            val hasPending = uiState.pendingDetectedCount > 0
            Surface(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .clickable(onClick = onOpenBankImport)
                    .testTag("home_bank_import_card"),
                shape = MaterialTheme.shapes.large,
                color = if (hasPending) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (hasPending) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                    else semantic.cardBorder
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasPending)
                                "لديك ${uiState.pendingDetectedCount} معاملة بنكية جديدة"
                            else
                                "قراءة رسائل البنوك وإنستا باي",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (hasPending)
                                "اضغط لمراجعتها وإضافتها بضغطة واحدة"
                            else
                                "استورد معاملاتك تلقائيًا من الإشعارات أو بلصق الرسالة",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.mutedText
                        )
                    }
                    Text(
                        text = if (hasPending) "مراجعة" else "فتح",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        // First-launch / empty state
        if (!uiState.hasAnyDataAtAll) {
            item {
                SectionCard(modifier = Modifier.widthIn(max = 720.dp)) {
                    EmptyFinanceState(
                        title = "مرحبًا بك في مصروفي",
                        subtitle = "تابع مصاريفك الشهرية وأقساطك بسهولة وخصوصية تامة. بياناتك تُحفظ محليًا على جهازك تلقائيًا.",
                        primaryActionLabel = "إضافة أول مصروف أو قسط",
                        onPrimaryAction = onQuickAdd,
                        secondaryActionLabel = "تجربة بأمثلة اختيارية",
                        onSecondaryAction = onLoadExamples
                    )
                }
            }
        } else {
            // Expenses by Category Summary
            item {
                Column(
                    modifier = Modifier.widthIn(max = 720.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeader(
                        title = "المصروفات حسب التصنيف",
                        actionLabel = "التفاصيل",
                        onAction = { onNavigate(AppDestination.REPORTS) }
                    )
                    SectionCard {
                        if (uiState.categoryTotals.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "لا توجد مصروفات مسجلة في ${DateUtils.formatMonthYear(uiState.selectedYearMonth)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = semantic.mutedText
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = onQuickAdd,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("إضافة مصروف")
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                CategoryDonutChart(
                                    totals = uiState.categoryTotals,
                                    currencySymbol = currency,
                                    totalAmount = uiState.selectedMonthExpensesTotal,
                                    chartSize = 132.dp,
                                    strokeWidth = 18.dp
                                )
                                CategoryBreakdownList(
                                    totals = uiState.categoryTotals,
                                    currencySymbol = currency,
                                    maxItems = 5,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Upcoming & Overdue Installments Section
            item {
                SectionHeader(
                    title = "الأقساط القريبة والمتأخرة",
                    actionLabel = "كل الأقساط",
                    onAction = { onNavigate(AppDestination.INSTALLMENTS) },
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }

            if (uiState.upcomingAndOverduePayments.isEmpty()) {
                item {
                    SectionCard(modifier = Modifier.widthIn(max = 720.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircleOutline,
                                contentDescription = null,
                                tint = semantic.income,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "لا توجد أقساط مستحقة قريبًا",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = if (uiState.installmentsWithSchedule.isEmpty())
                                        "يمكنك إضافة أقساطك لمتابعة مواعيدها تلقائيًا"
                                    else
                                        "جميع دفعاتك القريبة مسددة في موعدها",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.mutedText
                                )
                            }
                        }
                    }
                }
            } else {
                items(
                    items = uiState.upcomingAndOverduePayments,
                    key = { "home_due_${it.payment.id}" }
                ) { item ->
                    UpcomingPaymentMiniCard(
                        item = item,
                        currencySymbol = currency,
                        onRecordPayment = { onRecordPayment(item) },
                        modifier = Modifier.widthIn(max = 720.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricBox(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clip(RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 1
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun UpcomingPaymentMiniCard(
    item: UpcomingPaymentItem,
    currencySymbol: String,
    onRecordPayment: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MasroufiThemeExtras.colors
    val isOverdue = item.status == PaymentStatus.OVERDUE

    SectionCard(
        modifier = modifier,
        borderColor = if (isOverdue) semantic.overdue.copy(alpha = 0.45f) else semantic.cardBorder,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isOverdue) semantic.overdueContainer else MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isOverdue) Icons.Rounded.WarningAmber else Icons.Rounded.EventRepeat,
                    contentDescription = null,
                    tint = if (isOverdue) semantic.overdue else MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.installmentTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    StatusBadge(status = item.status)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "دفعة #${item.payment.installmentIndex} • ${DateUtils.relativeDueLabel(item.payment.dueDateKey)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOverdue) semantic.overdue else semantic.mutedText
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CurrencyFormatter.formatAmount(item.payment.amount, currencySymbol),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onRecordPayment,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isOverdue) semantic.overdue else MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(38.dp)
                ) {
                    Text(
                        text = "تسجيل دفعة",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
    }
}
