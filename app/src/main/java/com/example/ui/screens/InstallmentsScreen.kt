package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Installment
import com.example.data.model.InstallmentPayment
import com.example.data.model.InstallmentWithSchedule
import com.example.data.model.PaymentStatus
import com.example.data.model.UpcomingPaymentItem
import com.example.ui.MasroufiUiState
import com.example.ui.components.EmptyFinanceState
import com.example.ui.components.ExampleDataBanner
import com.example.ui.components.SectionCard
import com.example.ui.components.SmallInfoChip
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MasroufiThemeExtras
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils

@Composable
fun InstallmentsScreen(
    uiState: MasroufiUiState,
    onAddInstallment: () -> Unit,
    onDeleteInstallment: (Installment) -> Unit,
    onRecordPayment: (installmentTitle: String, payment: InstallmentPayment) -> Unit,
    onUndoPayment: (InstallmentPayment) -> Unit,
    onLoadExamples: () -> Unit,
    onRemoveExamples: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = uiState.currency.symbolAr
    val semantic = MasroufiThemeExtras.colors
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Plans, 1 = Upcoming Schedule Table

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (uiState.hasAnyExampleData) {
            item {
                ExampleDataBanner(
                    onRemoveExamples = onRemoveExamples,
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }
        }

        // Totals Summary Card
        item {
            val overallProgress = if (uiState.totalInstallmentsAmount > 0.0) {
                (uiState.totalInstallmentsPaid / uiState.totalInstallmentsAmount).toFloat().coerceIn(0f, 1f)
            } else 0f

            SectionCard(modifier = Modifier.widthIn(max = 720.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SummaryStat(
                            label = "المدفوع من الأقساط",
                            value = CurrencyFormatter.formatAmount(uiState.totalInstallmentsPaid, currency),
                            valueColor = semantic.income
                        )
                        SummaryStat(
                            label = "المتبقي",
                            value = CurrencyFormatter.formatAmount(uiState.totalInstallmentsRemaining, currency),
                            valueColor = MaterialTheme.colorScheme.secondary,
                            horizontalAlignment = Alignment.End
                        )
                    }
                    LinearProgressIndicator(
                        progress = { overallProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = semantic.income,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SmallInfoChip(
                            label = "نسبة السداد ${(overallProgress * 100).toInt()}%",
                            containerColor = semantic.incomeContainer,
                            contentColor = semantic.onIncomeContainer
                        )
                        if (uiState.overduePaymentsCount > 0) {
                            SmallInfoChip(
                                label = "${uiState.overduePaymentsCount} متأخر (${CurrencyFormatter.formatAmount(uiState.overduePaymentsTotal, currency)})",
                                icon = Icons.Rounded.WarningAmber,
                                containerColor = semantic.overdueContainer,
                                contentColor = semantic.overdue
                            )
                        } else if (uiState.dueSoonPaymentsCount > 0) {
                            SmallInfoChip(
                                label = "${uiState.dueSoonPaymentsCount} مستحق قريبًا",
                                containerColor = semantic.warningContainer,
                                contentColor = semantic.onWarningContainer
                            )
                        }
                    }
                }
            }
        }

        // Toggle between Plans & Upcoming Schedule Table
        item {
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("installments_tab_plans")
                ) {
                    Text("خطط الأقساط (${uiState.installmentsWithSchedule.size})")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("installments_tab_schedule")
                ) {
                    Text("جدول الدفعات (${uiState.allUpcomingSchedule.size})")
                }
            }
        }

        if (uiState.installmentsWithSchedule.isEmpty()) {
            item {
                SectionCard(modifier = Modifier.widthIn(max = 720.dp)) {
                    EmptyFinanceState(
                        title = "لا توجد أقساط مسجلة",
                        subtitle = "أضف أي التزام أو تقسيط لإنشاء جدول الدفعات ومتابعة الأقساط المتأخرة والرصيد المتبقي تلقائيًا.",
                        primaryActionLabel = "إضافة قسط جديد",
                        onPrimaryAction = onAddInstallment,
                        secondaryActionLabel = if (!uiState.hasAnyDataAtAll) "إضافة أمثلة اختيارية" else null,
                        onSecondaryAction = if (!uiState.hasAnyDataAtAll) onLoadExamples else null
                    )
                }
            }
        } else if (selectedTab == 0) {
            items(
                items = uiState.installmentsWithSchedule,
                key = { "inst_${it.installment.id}" }
            ) { item ->
                InstallmentPlanCard(
                    item = item,
                    currencySymbol = currency,
                    onDelete = { onDeleteInstallment(item.installment) },
                    onRecordPayment = { payment -> onRecordPayment(item.installment.title, payment) },
                    onUndoPayment = onUndoPayment,
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }
        } else {
            // Schedule Table View
            if (uiState.allUpcomingSchedule.isEmpty()) {
                item {
                    SectionCard(modifier = Modifier.widthIn(max = 720.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = semantic.income,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("جميع الأقساط مدفوعة بالكامل", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            } else {
                item {
                    UpcomingScheduleTableCard(
                        items = uiState.allUpcomingSchedule,
                        currencySymbol = currency,
                        onRecordPayment = { upcoming ->
                            onRecordPayment(upcoming.installmentTitle, upcoming.payment)
                        },
                        modifier = Modifier.widthIn(max = 720.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start
) {
    Column(horizontalAlignment = horizontalAlignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MasroufiThemeExtras.colors.mutedText
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun InstallmentPlanCard(
    item: InstallmentWithSchedule,
    currencySymbol: String,
    onDelete: () -> Unit,
    onRecordPayment: (InstallmentPayment) -> Unit,
    onUndoPayment: (InstallmentPayment) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MasroufiThemeExtras.colors
    val today = DateUtils.todayKey()
    var expanded by remember { mutableStateOf(false) }

    val progress = if (item.paidAmount + item.remainingAmount > 0.0) {
        (item.paidAmount / (item.paidAmount + item.remainingAmount)).toFloat().coerceIn(0f, 1f)
    } else 0f

    val borderColor = when {
        item.overdueCount > 0 -> semantic.overdue.copy(alpha = 0.5f)
        item.isCompleted -> semantic.income.copy(alpha = 0.35f)
        else -> semantic.cardBorder
    }

    SectionCard(
        modifier = modifier.testTag("installment_card_${item.installment.id}"),
        borderColor = borderColor,
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                item.overdueCount > 0 -> semantic.overdueContainer
                                item.isCompleted -> semantic.incomeContainer
                                else -> MaterialTheme.colorScheme.secondaryContainer
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            item.overdueCount > 0 -> Icons.Rounded.WarningAmber
                            item.isCompleted -> Icons.Rounded.CheckCircle
                            else -> Icons.Rounded.EventRepeat
                        },
                        contentDescription = null,
                        tint = when {
                            item.overdueCount > 0 -> semantic.overdue
                            item.isCompleted -> semantic.income
                            else -> MaterialTheme.colorScheme.secondary
                        },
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
                            text = item.installment.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.installment.isExample) {
                            SmallInfoChip(
                                label = "مثال",
                                containerColor = semantic.warningContainer,
                                contentColor = semantic.onWarningContainer
                            )
                        }
                    }
                    Text(
                        text = "${item.installment.frequency.labelAr} • ${item.paidCount} من ${item.payments.size} دفعة مدفوعة",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.mutedText
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_installment_${item.installment.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "حذف القسط",
                        tint = semantic.overdue,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Progress & Amounts
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (item.isCompleted) semantic.income else MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("المدفوع", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                    Text(
                        text = CurrencyFormatter.formatAmount(item.paidAmount, currencySymbol),
                        style = MaterialTheme.typography.titleSmall,
                        color = semantic.income
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("قيمة القسط", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                    Text(
                        text = CurrencyFormatter.formatAmount(item.installment.installmentAmount, currencySymbol),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("المتبقي", style = MaterialTheme.typography.labelSmall, color = semantic.mutedText)
                    Text(
                        text = CurrencyFormatter.formatAmount(item.remainingAmount, currencySymbol),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (item.overdueCount > 0) semantic.overdue else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Next Due / Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val next = item.nextDuePayment
                if (next != null) {
                    val isOverdue = next.dueDateKey < today
                    Text(
                        text = "القادم: ${DateUtils.relativeDueLabel(next.dueDateKey)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isOverdue) semantic.overdue else semantic.mutedText
                    )
                    Button(
                        onClick = { onRecordPayment(next) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isOverdue) semantic.overdue else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("record_next_payment_${item.installment.id}")
                    ) {
                        Text("تسجيل دفعة", style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    SmallInfoChip(
                        label = "مكتمل بالكامل",
                        icon = Icons.Rounded.CheckCircle,
                        containerColor = semantic.incomeContainer,
                        contentColor = semantic.income
                    )
                }
            }

            // Expand schedule button
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = if (expanded) "إخفاء جدول الدفعات" else "عرض جميع الدفعات (${item.payments.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item.payments.forEach { payment ->
                        val status = when {
                            payment.isPaid -> PaymentStatus.PAID
                            payment.dueDateKey < today -> PaymentStatus.OVERDUE
                            DateUtils.daysBetween(today, payment.dueDateKey) <= 14 -> PaymentStatus.DUE_SOON
                            else -> PaymentStatus.UPCOMING
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(
                                1.dp,
                                if (status == PaymentStatus.OVERDUE) semantic.overdue.copy(alpha = 0.35f)
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "دفعة #${payment.installmentIndex}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        StatusBadge(status = status)
                                    }
                                    Text(
                                        text = if (payment.isPaid && payment.paidDateKey != null) {
                                            "دُفعت في ${DateUtils.formatDateArabic(payment.paidDateKey)}"
                                        } else {
                                            "الاستحقاق: ${DateUtils.formatDateArabic(payment.dueDateKey)}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.mutedText
                                    )
                                }
                                Text(
                                    text = CurrencyFormatter.formatAmount(payment.amount, currencySymbol),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.width(6.dp))
                                if (payment.isPaid) {
                                    IconButton(onClick = { onUndoPayment(payment) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Undo,
                                            contentDescription = "إلغاء الدفعة",
                                            tint = semantic.mutedText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else {
                                    TextButton(onClick = { onRecordPayment(payment) }) {
                                        Text("دفع", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingScheduleTableCard(
    items: List<UpcomingPaymentItem>,
    currencySymbol: String,
    onRecordPayment: (UpcomingPaymentItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MasroufiThemeExtras.colors
    SectionCard(
        modifier = modifier,
        contentPadding = PaddingValues(0.dp)
    ) {
        Column {
            // Table header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "القسط",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1.3f)
                )
                Text(
                    text = "الاستحقاق",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "المبلغ",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(0.9f)
                )
                Text(
                    text = "إجراء",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.width(64.dp)
                )
            }

            items.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.3f)) {
                        Text(
                            text = item.installmentTitle,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "#${item.payment.installmentIndex}",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.mutedText
                            )
                            StatusBadge(status = item.status)
                        }
                    }
                    Text(
                        text = DateUtils.formatDateArabic(item.payment.dueDateKey),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.status == PaymentStatus.OVERDUE) semantic.overdue else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = CurrencyFormatter.formatAmount(item.payment.amount, currencySymbol),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(0.9f)
                    )
                    TextButton(
                        onClick = { onRecordPayment(item) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                        modifier = Modifier.width(64.dp)
                    ) {
                        Text(
                            text = "دفع",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (item.status == PaymentStatus.OVERDUE) semantic.overdue else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
