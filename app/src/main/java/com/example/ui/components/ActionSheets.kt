package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CurrencyOption
import com.example.data.model.Expense
import com.example.data.model.ExpenseCategory
import com.example.data.model.InstallmentFrequency
import com.example.data.model.InstallmentPayment
import com.example.data.model.PaymentMethod
import com.example.ui.theme.MasroufiThemeExtras
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddChooserSheet(
    onAddExpense: () -> Unit,
    onAddInstallment: () -> Unit,
    onImportBankMessage: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "ماذا تريد أن تضيف؟",
                style = MaterialTheme.typography.headlineSmall
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onAddExpense)
                    .testTag("quick_add_expense_option"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "مصروف جديد",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "سجّل مصروفًا لمرة واحدة أو متكررًا شهريًا",
                            style = MaterialTheme.typography.bodySmall,
                            color = MasroufiThemeExtras.colors.mutedText
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onAddInstallment)
                    .testTag("quick_add_installment_option"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventRepeat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondary
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "قسط جديد",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "أنشئ خطة تقسيط مع جدول تلقائي لمواعيد الدفعات",
                            style = MaterialTheme.typography.bodySmall,
                            color = MasroufiThemeExtras.colors.mutedText
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onImportBankMessage)
                    .testTag("quick_add_bank_import_option"),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, MasroufiThemeExtras.colors.cardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "استيراد رسالة بنك أو إنستا باي",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "الصق الرسالة أو فعّل القراءة التلقائية للإشعارات",
                            style = MaterialTheme.typography.bodySmall,
                            color = MasroufiThemeExtras.colors.mutedText
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseFormSheet(
    initialExpense: Expense?,
    defaultDateKey: Int,
    currencySymbol: String,
    onSave: (
        title: String,
        amount: Double,
        category: ExpenseCategory,
        dateKey: Int,
        paymentMethod: PaymentMethod,
        notes: String,
        isRecurring: Boolean
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(initialExpense?.title ?: "") }
    var amountText by remember {
        mutableStateOf(initialExpense?.amount?.let { if (it % 1.0 == 0.0) it.toLong().toString() else it.toString() } ?: "")
    }
    var category by remember { mutableStateOf(initialExpense?.category ?: ExpenseCategory.HOME) }
    var dateKey by remember { mutableStateOf(initialExpense?.dateKey ?: defaultDateKey) }
    var paymentMethod by remember { mutableStateOf(initialExpense?.paymentMethod ?: PaymentMethod.CARD) }
    var notes by remember { mutableStateOf(initialExpense?.notes ?: "") }
    var isRecurring by remember { mutableStateOf(initialExpense?.isRecurring ?: false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initialExpense == null) "إضافة مصروف جديد" else "تعديل المصروف",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMessage = null
                },
                label = { Text("اسم المصروف") },
                placeholder = { Text("مثال: مشتريات المنزل") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_title_input")
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    errorMessage = null
                },
                label = { Text("المبلغ ($currencySymbol)") },
                placeholder = { Text("0") },
                trailingIcon = {
                    CalculatorTrailingButton(
                        onClick = { showCalculator = true },
                        testTag = "expense_amount_calculator_button"
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input")
            )

            Text(
                text = "التصنيف",
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExpenseCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.labelAr) },
                        leadingIcon = {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = if (category == cat) MaterialTheme.colorScheme.primary else cat.color,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            // Date selector
            OutlinedButton(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("expense_date_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("التاريخ: ${DateUtils.formatDateArabic(dateKey)}")
            }

            Text(
                text = "طريقة الدفع",
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method.labelAr) },
                        leadingIcon = {
                            Icon(
                                imageVector = method.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            // Recurring toggle
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Repeat,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مصروف متكرر شهريًا",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "يُضاف تلقائيًا عند فتح الشهور القادمة",
                            style = MaterialTheme.typography.bodySmall,
                            color = MasroufiThemeExtras.colors.mutedText
                        )
                    }
                    Switch(
                        checked = isRecurring,
                        onCheckedChange = { isRecurring = it },
                        modifier = Modifier.testTag("expense_recurring_switch")
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات (اختياري)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            errorMessage?.let { msg ->
                Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("إلغاء")
                }
                Button(
                    onClick = {
                        val parsed = CurrencyFormatter.parseAmount(amountText)
                        when {
                            title.isBlank() -> errorMessage = "يرجى إدخال اسم المصروف"
                            parsed == null || parsed <= 0.0 -> errorMessage = "يرجى إدخال مبلغ صحيح أكبر من صفر"
                            else -> onSave(title, parsed, category, dateKey, paymentMethod, notes, isRecurring)
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("save_expense_button")
                ) {
                    Text(if (initialExpense == null) "حفظ المصروف" else "حفظ التعديلات")
                }
            }
        }
    }

    if (showDatePicker) {
        ArabicDatePickerDialog(
            initialDateKey = dateKey,
            onDateSelected = {
                dateKey = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showCalculator) {
        AmountCalculatorDialog(
            initialAmountText = amountText,
            currencySymbol = currencySymbol,
            onUseResult = { result ->
                amountText = result
                errorMessage = null
                showCalculator = false
            },
            onDismiss = { showCalculator = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstallmentFormSheet(
    defaultDateKey: Int,
    currencySymbol: String,
    onSave: (
        title: String,
        totalAmount: Double,
        installmentAmount: Double,
        totalCount: Int,
        firstDueDateKey: Int,
        frequency: InstallmentFrequency,
        notes: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var totalAmountText by remember { mutableStateOf("") }
    var installmentAmountText by remember { mutableStateOf("") }
    var countText by remember { mutableStateOf("6") }
    var firstDueDateKey by remember { mutableStateOf(defaultDateKey) }
    var frequency by remember { mutableStateOf(InstallmentFrequency.MONTHLY) }
    var notes by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var calculatorTarget by remember { mutableStateOf<Int?>(null) } // 1 = total, 2 = per installment
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "إضافة قسط جديد",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorMessage = null
                },
                label = { Text("اسم الشراء أو الجهة") },
                placeholder = { Text("مثال: جهاز لابتوب، قسط سيارة") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("installment_title_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = totalAmountText,
                    onValueChange = { input ->
                        totalAmountText = input
                        errorMessage = null
                        val total = CurrencyFormatter.parseAmount(input)
                        val count = countText.toIntOrNull()
                        if (total != null && count != null && count > 0) {
                            val per = kotlin.math.round((total / count) * 100.0) / 100.0
                            installmentAmountText = if (per % 1.0 == 0.0) per.toLong().toString() else per.toString()
                        }
                    },
                    label = { Text("إجمالي المبلغ ($currencySymbol)") },
                    trailingIcon = {
                        CalculatorTrailingButton(
                            onClick = { calculatorTarget = 1 },
                            testTag = "installment_total_calculator_button"
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("installment_total_input")
                )

                OutlinedTextField(
                    value = countText,
                    onValueChange = { input ->
                        countText = input.filter { it.isDigit() }
                        errorMessage = null
                        val total = CurrencyFormatter.parseAmount(totalAmountText)
                        val count = countText.toIntOrNull()
                        if (total != null && count != null && count > 0) {
                            val per = kotlin.math.round((total / count) * 100.0) / 100.0
                            installmentAmountText = if (per % 1.0 == 0.0) per.toLong().toString() else per.toString()
                        }
                    },
                    label = { Text("عدد الأقساط") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(0.75f)
                        .testTag("installment_count_input")
                )
            }

            OutlinedTextField(
                value = installmentAmountText,
                onValueChange = { input ->
                    installmentAmountText = input
                    errorMessage = null
                    val total = CurrencyFormatter.parseAmount(totalAmountText)
                    val per = CurrencyFormatter.parseAmount(input)
                    if (total != null && per != null && per > 0.0) {
                        countText = ceil(total / per).toInt().coerceIn(1, 240).toString()
                    }
                },
                label = { Text("قيمة القسط الواحد ($currencySymbol)") },
                trailingIcon = {
                    CalculatorTrailingButton(
                        onClick = { calculatorTarget = 2 },
                        testTag = "installment_amount_calculator_button"
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("installment_amount_input")
            )

            OutlinedButton(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("تاريخ أول استحقاق: ${DateUtils.formatDateArabic(firstDueDateKey)}")
            }

            Text(
                text = "تكرار الاستحقاق",
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InstallmentFrequency.entries.forEach { freq ->
                    FilterChip(
                        selected = frequency == freq,
                        onClick = { frequency = freq },
                        label = { Text(freq.labelAr) }
                    )
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات (اختياري)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            errorMessage?.let { msg ->
                Text(
                    text = msg,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("إلغاء")
                }
                Button(
                    onClick = {
                        val total = CurrencyFormatter.parseAmount(totalAmountText)
                        val per = CurrencyFormatter.parseAmount(installmentAmountText)
                        val count = countText.toIntOrNull()
                        when {
                            title.isBlank() -> errorMessage = "يرجى إدخال اسم الشراء أو الجهة"
                            total == null || total <= 0.0 -> errorMessage = "يرجى إدخال إجمالي صحيح"
                            count == null || count < 1 -> errorMessage = "يرجى إدخال عدد أقساط صحيح"
                            per == null || per <= 0.0 -> errorMessage = "يرجى إدخال قيمة قسط صحيحة"
                            else -> onSave(title, total, per, count, firstDueDateKey, frequency, notes)
                        }
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("save_installment_button")
                ) {
                    Text("حفظ القسط")
                }
            }
        }
    }

    if (showDatePicker) {
        ArabicDatePickerDialog(
            initialDateKey = firstDueDateKey,
            onDateSelected = {
                firstDueDateKey = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    calculatorTarget?.let { target ->
        AmountCalculatorDialog(
            initialAmountText = if (target == 1) totalAmountText else installmentAmountText,
            currencySymbol = currencySymbol,
            onUseResult = { result ->
                errorMessage = null
                if (target == 1) {
                    totalAmountText = result
                    val total = CurrencyFormatter.parseAmount(result)
                    val count = countText.toIntOrNull()
                    if (total != null && count != null && count > 0) {
                        val per = kotlin.math.round((total / count) * 100.0) / 100.0
                        installmentAmountText = if (per % 1.0 == 0.0) per.toLong().toString() else per.toString()
                    }
                } else {
                    installmentAmountText = result
                    val total = CurrencyFormatter.parseAmount(totalAmountText)
                    val per = CurrencyFormatter.parseAmount(result)
                    if (total != null && per != null && per > 0.0) {
                        countText = ceil(total / per).toInt().coerceIn(1, 240).toString()
                    }
                }
                calculatorTarget = null
            },
            onDismiss = { calculatorTarget = null }
        )
    }
}

@Composable
fun RecordPaymentDialog(
    installmentTitle: String,
    payment: InstallmentPayment,
    currencySymbol: String,
    onConfirm: (paidDateKey: Int, amount: Double, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    var amountText by remember {
        mutableStateOf(
            if (payment.amount % 1.0 == 0.0) payment.amount.toLong().toString() else payment.amount.toString()
        )
    }
    var paidDateKey by remember { mutableStateOf(DateUtils.todayKey()) }
    var notes by remember { mutableStateOf(payment.notes) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCalculator by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MasroufiThemeExtras.colors.income
            )
        },
        title = { Text("تسجيل دفعة قسط") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "$installmentTitle — دفعة #${payment.installmentIndex}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "تاريخ الاستحقاق: ${DateUtils.formatDateArabic(payment.dueDateKey)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MasroufiThemeExtras.colors.mutedText
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMsg = null
                    },
                    label = { Text("المبلغ المدفوع ($currencySymbol)") },
                    trailingIcon = {
                        CalculatorTrailingButton(
                            onClick = { showCalculator = true },
                            testTag = "payment_amount_calculator_button"
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_amount_input")
                )
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("تاريخ الدفع: ${DateUtils.formatDateArabic(paidDateKey)}")
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظة (اختياري)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = CurrencyFormatter.parseAmount(amountText)
                    if (amt == null || amt <= 0.0) {
                        errorMsg = "يرجى إدخال مبلغ صحيح"
                    } else {
                        onConfirm(paidDateKey, amt, notes)
                    }
                },
                modifier = Modifier.testTag("confirm_record_payment_button")
            ) {
                Text("تأكيد الدفع")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )

    if (showDatePicker) {
        ArabicDatePickerDialog(
            initialDateKey = paidDateKey,
            onDateSelected = {
                paidDateKey = it
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showCalculator) {
        AmountCalculatorDialog(
            initialAmountText = amountText,
            currencySymbol = currencySymbol,
            onUseResult = { result ->
                amountText = result
                errorMsg = null
                showCalculator = false
            },
            onDismiss = { showCalculator = false }
        )
    }
}

@Composable
fun EditIncomeDialog(
    yearMonth: Int,
    currentAmount: Double,
    currencySymbol: String,
    onSave: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember {
        mutableStateOf(
            if (currentAmount <= 0.0) "" else if (currentAmount % 1.0 == 0.0) currentAmount.toLong().toString() else currentAmount.toString()
        )
    }
    var showCalculator by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("الدخل الشهري — ${DateUtils.formatMonthYear(yearMonth)}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "أدخل إجمالي دخلك لهذا الشهر لحساب المبلغ المتبقي تلقائيًا.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MasroufiThemeExtras.colors.mutedText
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        errorMsg = null
                    },
                    label = { Text("إجمالي الدخل ($currencySymbol)") },
                    trailingIcon = {
                        CalculatorTrailingButton(
                            onClick = { showCalculator = true },
                            testTag = "income_amount_calculator_button"
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("income_amount_input")
                )
                errorMsg?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = CurrencyFormatter.parseAmount(text)
                    if (value == null) {
                        errorMsg = "يرجى إدخال رقم صحيح"
                    } else {
                        onSave(value)
                    }
                },
                modifier = Modifier.testTag("save_income_button")
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )

    if (showCalculator) {
        AmountCalculatorDialog(
            initialAmountText = text,
            currencySymbol = currencySymbol,
            onUseResult = { result ->
                text = result
                errorMsg = null
                showCalculator = false
            },
            onDismiss = { showCalculator = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArabicDatePickerDialog(
    initialDateKey: Int,
    onDateSelected: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberDatePickerState(
        initialSelectedDateMillis = DateUtils.toUtcMidnightMillis(initialDateKey)
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        onDateSelected(DateUtils.fromUtcMillis(millis))
                    } else {
                        onDismiss()
                    }
                }
            ) {
                Text("اختيار")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    ) {
        DatePicker(state = state)
    }
}
