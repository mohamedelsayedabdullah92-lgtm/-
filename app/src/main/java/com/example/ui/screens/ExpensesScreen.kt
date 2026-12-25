package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Expense
import com.example.data.model.ExpenseCategory
import com.example.ui.MasroufiUiState
import com.example.ui.components.EmptyFinanceState
import com.example.ui.components.ExampleDataBanner
import com.example.ui.components.SectionCard
import com.example.ui.components.SmallInfoChip
import com.example.ui.theme.MasroufiThemeExtras
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils

@Composable
fun ExpensesScreen(
    uiState: MasroufiUiState,
    onSearchChange: (String) -> Unit,
    onCategoryFilterChange: (ExpenseCategory?) -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (Expense) -> Unit,
    onDeleteExpense: (Expense) -> Unit,
    onToggleRecurring: (Expense) -> Unit,
    onLoadExamples: () -> Unit,
    onRemoveExamples: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currency = uiState.currency.symbolAr
    val semantic = MasroufiThemeExtras.colors
    val recurringCount = uiState.monthExpenses.count { it.isRecurring && it.recurringActive }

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

        // Month summary strip
        item {
            SectionCard(
                modifier = Modifier.widthIn(max = 720.dp),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "مصروفات ${DateUtils.formatMonthYear(uiState.selectedYearMonth)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.mutedText
                        )
                        Text(
                            text = CurrencyFormatter.formatAmount(uiState.selectedMonthExpensesTotal, currency),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallInfoChip(
                            label = "${uiState.monthExpenses.size} عملية",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        if (recurringCount > 0) {
                            SmallInfoChip(
                                label = "$recurringCount متكرر",
                                icon = Icons.Rounded.Repeat,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = uiState.expenseFilter.query,
                onValueChange = onSearchChange,
                placeholder = { Text("ابحث بالاسم أو التصنيف أو طريقة الدفع...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.expenseFilter.query.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .testTag("expense_search_input")
            )
        }

        // Category Filter Chips
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = uiState.expenseFilter.selectedCategory == null,
                    onClick = { onCategoryFilterChange(null) },
                    label = { Text("الكل") },
                    modifier = Modifier.testTag("filter_category_all")
                )
                ExpenseCategory.entries.forEach { cat ->
                    val selected = uiState.expenseFilter.selectedCategory == cat
                    FilterChip(
                        selected = selected,
                        onClick = { onCategoryFilterChange(if (selected) null else cat) },
                        label = { Text(cat.labelAr) },
                        leadingIcon = {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else cat.color,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        modifier = Modifier.testTag("filter_category_${cat.name.lowercase()}")
                    )
                }
            }
        }

        if (uiState.filteredExpenses.isEmpty()) {
            item {
                SectionCard(modifier = Modifier.widthIn(max = 720.dp)) {
                    val isFiltered = uiState.monthExpenses.isNotEmpty()
                    EmptyFinanceState(
                        title = if (isFiltered) "لا توجد نتائج مطابقة" else "لا توجد مصروفات لهذا الشهر",
                        subtitle = if (isFiltered)
                            "جرّب تعديل كلمة البحث أو اختيار تصنيف آخر."
                        else
                            "ابدأ بتسجيل مصروفك الأول لهذا الشهر أو أضف أمثلة اختيارية للاستكشاف.",
                        primaryActionLabel = if (isFiltered) "إظهار جميع المصروفات" else "إضافة مصروف",
                        onPrimaryAction = {
                            if (isFiltered) {
                                onSearchChange("")
                                onCategoryFilterChange(null)
                            } else {
                                onAddExpense()
                            }
                        },
                        showIllustration = !isFiltered,
                        secondaryActionLabel = if (!isFiltered && !uiState.hasAnyDataAtAll) "إضافة أمثلة اختيارية" else null,
                        onSecondaryAction = if (!isFiltered && !uiState.hasAnyDataAtAll) onLoadExamples else null
                    )
                }
            }
        } else {
            items(
                items = uiState.filteredExpenses,
                key = { "expense_${it.id}" }
            ) { expense ->
                ExpenseItemCard(
                    expense = expense,
                    currencySymbol = currency,
                    onEdit = { onEditExpense(expense) },
                    onDelete = { onDeleteExpense(expense) },
                    onToggleRecurring = { onToggleRecurring(expense) },
                    modifier = Modifier.widthIn(max = 720.dp)
                )
            }
        }
    }
}

@Composable
private fun ExpenseItemCard(
    expense: Expense,
    currencySymbol: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleRecurring: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MasroufiThemeExtras.colors

    SectionCard(
        modifier = modifier.testTag("expense_card_${expense.id}"),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(expense.category.containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = expense.category.icon,
                        contentDescription = expense.category.labelAr,
                        tint = expense.category.color,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = expense.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${expense.category.labelAr} • ${DateUtils.formatDateArabic(expense.dateKey)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.mutedText
                    )
                }
                Text(
                    text = CurrencyFormatter.formatAmount(expense.amount, currencySymbol),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Meta chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallInfoChip(
                    label = expense.paymentMethod.labelAr,
                    icon = expense.paymentMethod.icon
                )
                if (expense.isRecurring) {
                    SmallInfoChip(
                        label = if (expense.recurringActive) "متكرر شهريًا" else "التكرار متوقف",
                        icon = Icons.Rounded.Repeat,
                        containerColor = if (expense.recurringActive) MaterialTheme.colorScheme.primaryContainer else semantic.warningContainer,
                        contentColor = if (expense.recurringActive) MaterialTheme.colorScheme.onPrimaryContainer else semantic.onWarningContainer
                    )
                }
                if (expense.isExample) {
                    SmallInfoChip(
                        label = "مثال",
                        containerColor = semantic.warningContainer,
                        contentColor = semantic.onWarningContainer
                    )
                }
            }

            if (expense.notes.isNotBlank()) {
                Text(
                    text = expense.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.mutedText
                )
            }

            // Action row with generous touch targets
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (expense.isRecurring && expense.recurringGroupId != null) {
                        TextButton(onClick = onToggleRecurring) {
                            Icon(
                                imageVector = if (expense.recurringActive) Icons.Rounded.PauseCircleOutline else Icons.Rounded.PlayCircleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (expense.recurringActive) "إيقاف التكرار" else "تفعيل التكرار")
                        }
                    } else {
                        Spacer(Modifier.width(8.dp))
                    }

                    Row {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.testTag("edit_expense_${expense.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "تعديل المصروف",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_expense_${expense.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف المصروف",
                                tint = semantic.overdue,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
