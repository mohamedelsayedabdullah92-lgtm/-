package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppDestination
import com.example.data.model.CategoryTotal
import com.example.data.model.CurrencyOption
import com.example.data.model.DetectedTransaction
import com.example.data.model.DetectedTransactionType
import com.example.data.model.DeveloperProfile
import com.example.data.model.Expense
import com.example.data.model.ExpenseCategory
import com.example.data.model.Installment
import com.example.data.model.InstallmentFrequency
import com.example.data.model.InstallmentPayment
import com.example.data.model.InstallmentWithSchedule
import com.example.data.model.MonthlyComparisonPoint
import com.example.data.model.MonthlyIncome
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ThemeModeOption
import com.example.data.model.UpcomingPaymentItem
import com.example.di.AppContainer
import com.example.service.HistoricalSmsScanner
import com.example.service.SmsScanRange
import com.example.util.BankMessageParser
import com.example.util.CsvExporter
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ExpenseFilterState(
    val query: String = "",
    val selectedCategory: ExpenseCategory? = null
)

data class MasroufiUiState(
    val currentDestination: AppDestination = AppDestination.HOME,
    val selectedYearMonth: Int = DateUtils.currentYearMonth(),
    val currency: CurrencyOption = CurrencyOption.EGP,
    val themeMode: ThemeModeOption = ThemeModeOption.SYSTEM,
    val autoAddBankTransactions: Boolean = true,
    val developerProfile: DeveloperProfile = DeveloperProfile(),
    val detectedTransactions: List<DetectedTransaction> = emptyList(),
    val pendingDetectedCount: Int = 0,
    val isSyncEnabled: Boolean = false,
    val storageStatusLabel: String = "حفظ محلي على الجهاز",
    val selectedMonthIncome: Double = 0.0,
    val selectedMonthExpensesTotal: Double = 0.0,
    val selectedMonthInstallmentsPaidTotal: Double = 0.0,
    val selectedMonthRemaining: Double = 0.0,
    val allExpenses: List<Expense> = emptyList(),
    val monthExpenses: List<Expense> = emptyList(),
    val filteredExpenses: List<Expense> = emptyList(),
    val expenseFilter: ExpenseFilterState = ExpenseFilterState(),
    val categoryTotals: List<CategoryTotal> = emptyList(),
    val installmentsWithSchedule: List<InstallmentWithSchedule> = emptyList(),
    val upcomingAndOverduePayments: List<UpcomingPaymentItem> = emptyList(),
    val allUpcomingSchedule: List<UpcomingPaymentItem> = emptyList(),
    val totalInstallmentsAmount: Double = 0.0,
    val totalInstallmentsPaid: Double = 0.0,
    val totalInstallmentsRemaining: Double = 0.0,
    val overduePaymentsCount: Int = 0,
    val overduePaymentsTotal: Double = 0.0,
    val dueSoonPaymentsCount: Int = 0,
    val monthlyComparison: List<MonthlyComparisonPoint> = emptyList(),
    val hasAnyExampleData: Boolean = false,
    val hasAnyDataAtAll: Boolean = false
)

class MasroufiViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val _selectedYearMonth = MutableStateFlow(DateUtils.currentYearMonth())
    private val _destination = MutableStateFlow(AppDestination.HOME)
    private val _expenseFilter = MutableStateFlow(ExpenseFilterState())

    private val _snackbarMessage = MutableSharedFlow<String>()
    val snackbarMessage = _snackbarMessage.asSharedFlow()

    init {
        viewModelScope.launch {
            container.expenseRepository.ensureRecurringMaterializedForMonth(_selectedYearMonth.value)
        }
    }

    private val settingsFlow = combine(
        container.settingsRepository.currency,
        container.settingsRepository.themeMode,
        container.settingsRepository.autoAddBankTransactions,
        container.settingsRepository.developerProfile
    ) { currency, themeMode, autoAdd, devProfile ->
        SettingsSnapshot(currency, themeMode, autoAdd, devProfile)
    }

    private val baseDataFlow = combine(
        container.expenseRepository.allExpenses,
        container.installmentRepository.allInstallments,
        container.installmentRepository.allPayments,
        container.incomeRepository.allIncomes,
        container.detectedTransactionRepository.allDetected
    ) { expenses, installments, payments, incomes, detected ->
        RawDataSnapshot(expenses, installments, payments, incomes, detected)
    }

    val uiState: StateFlow<MasroufiUiState> = combine(
        baseDataFlow,
        settingsFlow,
        _selectedYearMonth,
        _destination,
        _expenseFilter
    ) { raw, settings, ym, dest, filter ->
        buildUiState(raw, settings, ym, dest, filter)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MasroufiUiState()
    )

    private fun buildUiState(
        raw: RawDataSnapshot,
        settings: SettingsSnapshot,
        ym: Int,
        dest: AppDestination,
        filter: ExpenseFilterState
    ): MasroufiUiState {
        val today = DateUtils.todayKey()
        val monthExpenses = raw.expenses.filter { DateUtils.yearMonthOfDate(it.dateKey) == ym }
        val filteredExpenses = monthExpenses.filter { expense ->
            val matchesCat = filter.selectedCategory == null || expense.category == filter.selectedCategory
            val q = filter.query.trim()
            val matchesQuery = q.isEmpty() ||
                expense.title.contains(q, ignoreCase = true) ||
                expense.notes.contains(q, ignoreCase = true) ||
                expense.category.labelAr.contains(q, ignoreCase = true) ||
                expense.paymentMethod.labelAr.contains(q, ignoreCase = true)
            matchesCat && matchesQuery
        }.sortedWith(compareByDescending<Expense> { it.dateKey }.thenByDescending { it.id })

        val monthExpensesTotal = monthExpenses.sumOf { it.amount }
        val monthIncome = raw.incomes.firstOrNull { it.yearMonth == ym }?.amount ?: 0.0

        val monthInstallmentsPaid = raw.payments
            .filter { it.isPaid && it.paidDateKey != null && DateUtils.yearMonthOfDate(it.paidDateKey) == ym }
            .sumOf { it.amount }

        val remainingBalance = monthIncome - monthExpensesTotal - monthInstallmentsPaid

        val categoryTotals = monthExpenses
            .groupBy { it.category }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                CategoryTotal(
                    category = cat,
                    amount = sum,
                    percentage = if (monthExpensesTotal > 0.0) (sum / monthExpensesTotal).toFloat() else 0f,
                    count = list.size
                )
            }
            .sortedByDescending { it.amount }

        val paymentsByInst = raw.payments.groupBy { it.installmentId }
        val installmentById = raw.installments.associateBy { it.id }

        val schedules = raw.installments.map { inst ->
            val instPayments = (paymentsByInst[inst.id] ?: emptyList()).sortedBy { it.installmentIndex }
            val paid = instPayments.filter { it.isPaid }
            val unpaid = instPayments.filter { !it.isPaid }
            val overdue = unpaid.filter { it.dueDateKey < today }
            InstallmentWithSchedule(
                installment = inst,
                payments = instPayments,
                paidAmount = paid.sumOf { it.amount },
                remainingAmount = unpaid.sumOf { it.amount },
                paidCount = paid.size,
                remainingCount = unpaid.size,
                overdueCount = overdue.size,
                overdueAmount = overdue.sumOf { it.amount },
                nextDuePayment = unpaid.minByOrNull { it.dueDateKey },
                isCompleted = instPayments.isNotEmpty() && unpaid.isEmpty()
            )
        }.sortedWith(
            compareBy<InstallmentWithSchedule> { it.isCompleted }
                .thenByDescending { it.overdueCount > 0 }
                .thenBy { it.nextDuePayment?.dueDateKey ?: Int.MAX_VALUE }
        )

        val allUnpaidItems = raw.payments
            .filter { !it.isPaid }
            .mapNotNull { payment ->
                val inst = installmentById[payment.installmentId] ?: return@mapNotNull null
                val diff = DateUtils.daysBetween(today, payment.dueDateKey)
                val status = when {
                    diff < 0 -> PaymentStatus.OVERDUE
                    diff <= 14 -> PaymentStatus.DUE_SOON
                    else -> PaymentStatus.UPCOMING
                }
                UpcomingPaymentItem(payment = payment, installmentTitle = inst.title, status = status)
            }
            .sortedBy { it.payment.dueDateKey }

        val overdueItems = allUnpaidItems.filter { it.status == PaymentStatus.OVERDUE }
        val dueSoonItems = allUnpaidItems.filter { it.status == PaymentStatus.DUE_SOON }
        val highlightUpcoming = (overdueItems + dueSoonItems).take(6)

        val comparisonPoints = (5 downTo 0).map { offset ->
            val targetYm = DateUtils.shiftYearMonth(ym, -offset)
            val expSum = raw.expenses
                .filter { DateUtils.yearMonthOfDate(it.dateKey) == targetYm }
                .sumOf { it.amount }
            val instSum = raw.payments
                .filter { it.isPaid && it.paidDateKey != null && DateUtils.yearMonthOfDate(it.paidDateKey) == targetYm }
                .sumOf { it.amount }
            val incSum = raw.incomes.firstOrNull { it.yearMonth == targetYm }?.amount ?: 0.0
            MonthlyComparisonPoint(
                yearMonth = targetYm,
                labelShort = DateUtils.formatMonthShort(targetYm),
                labelFull = DateUtils.formatMonthYear(targetYm),
                expensesTotal = expSum,
                installmentsPaidTotal = instSum,
                incomeTotal = incSum
            )
        }

        val totalInstAmount = schedules.sumOf { it.paidAmount + it.remainingAmount }
        val totalInstPaid = schedules.sumOf { it.paidAmount }
        val totalInstRemaining = schedules.sumOf { it.remainingAmount }

        val hasExample = raw.expenses.any { it.isExample } || raw.installments.any { it.isExample }
        val hasAny = raw.expenses.isNotEmpty() || raw.installments.isNotEmpty() || raw.incomes.any { it.amount > 0.0 }
        val pendingCount = raw.detected.count { !it.isHandled }

        return MasroufiUiState(
            currentDestination = dest,
            selectedYearMonth = ym,
            currency = settings.currency,
            themeMode = settings.themeMode,
            autoAddBankTransactions = settings.autoAddBank,
            developerProfile = settings.developerProfile,
            detectedTransactions = raw.detected,
            pendingDetectedCount = pendingCount,
            isSyncEnabled = container.syncCoordinator.isCloudSyncEnabled,
            storageStatusLabel = container.syncCoordinator.statusLabelAr,
            selectedMonthIncome = monthIncome,
            selectedMonthExpensesTotal = monthExpensesTotal,
            selectedMonthInstallmentsPaidTotal = monthInstallmentsPaid,
            selectedMonthRemaining = remainingBalance,
            allExpenses = raw.expenses,
            monthExpenses = monthExpenses,
            filteredExpenses = filteredExpenses,
            expenseFilter = filter,
            categoryTotals = categoryTotals,
            installmentsWithSchedule = schedules,
            upcomingAndOverduePayments = highlightUpcoming,
            allUpcomingSchedule = allUnpaidItems,
            totalInstallmentsAmount = totalInstAmount,
            totalInstallmentsPaid = totalInstPaid,
            totalInstallmentsRemaining = totalInstRemaining,
            overduePaymentsCount = overdueItems.size,
            overduePaymentsTotal = overdueItems.sumOf { it.payment.amount },
            dueSoonPaymentsCount = dueSoonItems.size,
            monthlyComparison = comparisonPoints,
            hasAnyExampleData = hasExample,
            hasAnyDataAtAll = hasAny
        )
    }

    fun navigateTo(destination: AppDestination) {
        _destination.value = destination
    }

    fun changeMonth(delta: Int) {
        val nextYm = DateUtils.shiftYearMonth(_selectedYearMonth.value, delta)
        _selectedYearMonth.value = nextYm
        viewModelScope.launch {
            container.expenseRepository.ensureRecurringMaterializedForMonth(nextYm)
        }
    }

    fun updateSearchQuery(query: String) {
        _expenseFilter.value = _expenseFilter.value.copy(query = query)
    }

    fun updateCategoryFilter(category: ExpenseCategory?) {
        _expenseFilter.value = _expenseFilter.value.copy(selectedCategory = category)
    }

    fun saveMonthlyIncome(amount: Double) {
        val ym = _selectedYearMonth.value
        viewModelScope.launch {
            container.incomeRepository.setIncomeForMonth(ym, amount)
            _snackbarMessage.emit("تم تحديث الدخل الشهري")
        }
    }

    fun saveExpense(
        existing: Expense?,
        title: String,
        amount: Double,
        category: ExpenseCategory,
        dateKey: Int,
        paymentMethod: PaymentMethod,
        notes: String,
        isRecurring: Boolean
    ) {
        viewModelScope.launch {
            if (existing == null) {
                container.expenseRepository.addExpense(
                    Expense(
                        title = title.trim(),
                        amount = amount,
                        category = category,
                        dateKey = dateKey,
                        paymentMethod = paymentMethod,
                        notes = notes.trim(),
                        isRecurring = isRecurring,
                        recurringActive = isRecurring
                    )
                )
                _snackbarMessage.emit("تمت إضافة المصروف بنجاح")
            } else {
                container.expenseRepository.updateExpense(
                    existing.copy(
                        title = title.trim(),
                        amount = amount,
                        category = category,
                        dateKey = dateKey,
                        paymentMethod = paymentMethod,
                        notes = notes.trim(),
                        isRecurring = isRecurring,
                        recurringActive = if (isRecurring) existing.recurringActive || !existing.isRecurring else false
                    )
                )
                _snackbarMessage.emit("تم تعديل المصروف")
            }
        }
    }

    fun toggleExpenseRecurring(expense: Expense) {
        val groupId = expense.recurringGroupId ?: return
        viewModelScope.launch {
            val newState = !expense.recurringActive
            container.expenseRepository.setRecurringActive(groupId, newState)
            _snackbarMessage.emit(
                if (newState) "تم تفعيل التكرار الشهري" else "تم إيقاف التكرار الشهري"
            )
        }
    }

    fun deleteExpense(expense: Expense) {
        viewModelScope.launch {
            container.expenseRepository.deleteExpense(expense.id)
            _snackbarMessage.emit("تم حذف المصروف")
        }
    }

    fun saveInstallment(
        title: String,
        totalAmount: Double,
        installmentAmount: Double,
        totalCount: Int,
        firstDueDateKey: Int,
        frequency: InstallmentFrequency,
        notes: String
    ) {
        viewModelScope.launch {
            container.installmentRepository.addInstallmentWithSchedule(
                Installment(
                    title = title.trim(),
                    totalAmount = totalAmount,
                    installmentAmount = installmentAmount,
                    totalCount = totalCount,
                    firstDueDateKey = firstDueDateKey,
                    frequency = frequency,
                    notes = notes.trim()
                )
            )
            _snackbarMessage.emit("تمت إضافة القسط وجدول الدفعات")
        }
    }

    fun deleteInstallment(installment: Installment) {
        viewModelScope.launch {
            container.installmentRepository.deleteInstallment(installment.id)
            _snackbarMessage.emit("تم حذف القسط")
        }
    }

    fun recordInstallmentPayment(
        payment: InstallmentPayment,
        paidDateKey: Int,
        amount: Double,
        notes: String = ""
    ) {
        viewModelScope.launch {
            container.installmentRepository.recordPayment(payment, paidDateKey, amount, notes)
            _snackbarMessage.emit("تم تسجيل الدفعة وتحديث الرصيد")
        }
    }

    fun undoInstallmentPayment(payment: InstallmentPayment) {
        viewModelScope.launch {
            container.installmentRepository.undoPayment(payment)
            _snackbarMessage.emit("تم التراجع عن تسجيل الدفعة")
        }
    }

    fun setCurrency(option: CurrencyOption) {
        viewModelScope.launch {
            container.settingsRepository.setCurrency(option)
            _snackbarMessage.emit("تم تغيير العملة إلى ${option.labelAr}")
        }
    }

    fun setThemeMode(mode: ThemeModeOption) {
        viewModelScope.launch {
            container.settingsRepository.setThemeMode(mode)
        }
    }

    fun toggleQuickThemeMode(currentlyDark: Boolean) {
        viewModelScope.launch {
            val next = if (currentlyDark) ThemeModeOption.LIGHT else ThemeModeOption.DARK
            container.settingsRepository.setThemeMode(next)
            _snackbarMessage.emit(
                if (next == ThemeModeOption.DARK) "تم تفعيل الوضع الداكن" else "تم تفعيل الوضع الفاتح"
            )
        }
    }

    fun setAutoAddBankTransactions(enabled: Boolean) {
        viewModelScope.launch {
            container.settingsRepository.setAutoAddBankTransactions(enabled)
            _snackbarMessage.emit(
                if (enabled) "تم تفعيل الإضافة التلقائية للمصاريف البنكية" else "سيتم عرض الرسائل للمراجعة قبل الإضافة"
            )
        }
    }

    fun saveDeveloperProfile(profile: DeveloperProfile) {
        viewModelScope.launch {
            container.settingsRepository.setDeveloperProfile(profile)
            _snackbarMessage.emit("تم حفظ بيانات المطور")
        }
    }

    fun addParsedBankTransaction(parsed: DetectedTransaction) {
        viewModelScope.launch {
            val ym = DateUtils.yearMonthOfDate(parsed.dateKey)
            if (parsed.type == DetectedTransactionType.EXPENSE) {
                container.expenseRepository.addExpense(
                    Expense(
                        title = parsed.title,
                        amount = parsed.amount,
                        category = parsed.suggestedCategory,
                        dateKey = parsed.dateKey,
                        paymentMethod = parsed.suggestedPaymentMethod,
                        notes = "مستورد من ${parsed.sourceName}"
                    )
                )
                container.detectedTransactionRepository.recordDetected(
                    parsed.copy(isHandled = true, isAutoAdded = false)
                )
                _snackbarMessage.emit("تمت إضافة المصروف من ${parsed.sourceName}")
            } else {
                val existing = container.incomeRepository.getAllOnce().firstOrNull { it.yearMonth == ym }?.amount ?: 0.0
                container.incomeRepository.setIncomeForMonth(ym, existing + parsed.amount)
                container.detectedTransactionRepository.recordDetected(
                    parsed.copy(isHandled = true, isAutoAdded = false)
                )
                _snackbarMessage.emit("تمت إضافة الإيداع إلى دخل ${DateUtils.formatMonthYear(ym)}")
            }
        }
    }

    fun approveDetectedTransaction(tx: DetectedTransaction) {
        viewModelScope.launch {
            val ym = DateUtils.yearMonthOfDate(tx.dateKey)
            if (tx.type == DetectedTransactionType.EXPENSE) {
                container.expenseRepository.addExpense(
                    Expense(
                        title = tx.title,
                        amount = tx.amount,
                        category = tx.suggestedCategory,
                        dateKey = tx.dateKey,
                        paymentMethod = tx.suggestedPaymentMethod,
                        notes = "مستورد من ${tx.sourceName}"
                    )
                )
                _snackbarMessage.emit("تمت إضافة المصروف")
            } else {
                val existing = container.incomeRepository.getAllOnce().firstOrNull { it.yearMonth == ym }?.amount ?: 0.0
                container.incomeRepository.setIncomeForMonth(ym, existing + tx.amount)
                _snackbarMessage.emit("تمت إضافة الإيداع إلى دخل الشهر")
            }
            container.detectedTransactionRepository.markHandled(tx.id)
        }
    }

    fun dismissDetectedTransaction(tx: DetectedTransaction) {
        viewModelScope.launch {
            container.detectedTransactionRepository.delete(tx.id)
            _snackbarMessage.emit("تم حذف الإشعار")
        }
    }

    private val _isScanningSms = MutableStateFlow(false)
    val isScanningSms: StateFlow<Boolean> = _isScanningSms

    fun scanOldBankSms(context: Context, range: SmsScanRange) {
        if (_isScanningSms.value) return
        viewModelScope.launch {
            _isScanningSms.value = true
            try {
                val appContext = context.applicationContext
                val scanResult = withContext(Dispatchers.IO) {
                    HistoricalSmsScanner.scanInbox(appContext, range)
                }
                var newlyAdded = 0
                for (tx in scanResult.foundTransactions) {
                    val inserted = container.detectedTransactionRepository.recordDetected(
                        tx.copy(isHandled = false, isAutoAdded = false)
                    )
                    if (inserted > 0L) newlyAdded++
                }
                when {
                    scanResult.scannedMessagesCount == 0 ->
                        _snackbarMessage.emit("لا توجد رسائل SMS ضمن الفترة المختارة")
                    newlyAdded > 0 ->
                        _snackbarMessage.emit("تم العثور على $newlyAdded معاملة جديدة — راجعها وأضفها الآن")
                    scanResult.foundTransactions.isNotEmpty() ->
                        _snackbarMessage.emit("جميع المعاملات المكتشفة (${scanResult.foundTransactions.size}) مسجلة مسبقًا")
                    else ->
                        _snackbarMessage.emit("تم فحص ${scanResult.scannedMessagesCount} رسالة ولم يُعثر على معاملات بنكية")
                }
            } finally {
                _isScanningSms.value = false
            }
        }
    }

    fun approveAllPendingDetected() {
        val pending = uiState.value.detectedTransactions.filter { !it.isHandled }
        if (pending.isEmpty()) return
        viewModelScope.launch {
            var expenseCount = 0
            var incomeCount = 0
            val incomesMap = container.incomeRepository.getAllOnce().associate { it.yearMonth to it.amount }.toMutableMap()

            for (tx in pending) {
                if (tx.type == DetectedTransactionType.EXPENSE) {
                    container.expenseRepository.addExpense(
                        Expense(
                            title = tx.title,
                            amount = tx.amount,
                            category = tx.suggestedCategory,
                            dateKey = tx.dateKey,
                            paymentMethod = tx.suggestedPaymentMethod,
                            notes = "مستورد من ${tx.sourceName}"
                        )
                    )
                    expenseCount++
                } else {
                    val ym = DateUtils.yearMonthOfDate(tx.dateKey)
                    val updated = (incomesMap[ym] ?: 0.0) + tx.amount
                    incomesMap[ym] = updated
                    container.incomeRepository.setIncomeForMonth(ym, updated)
                    incomeCount++
                }
                container.detectedTransactionRepository.markHandled(tx.id)
            }
            _snackbarMessage.emit("تمت إضافة $expenseCount مصروف و$incomeCount إيداع بنجاح")
        }
    }

    fun clearHandledDetectedTransactions() {
        viewModelScope.launch {
            container.detectedTransactionRepository.clearHandled()
            _snackbarMessage.emit("تم تنظيف سجل الإشعارات المكتملة")
        }
    }

    fun loadOptionalExamples() {
        val ym = _selectedYearMonth.value
        viewModelScope.launch {
            container.exampleSeeder.loadOptionalExamples(ym)
            _snackbarMessage.emit("تمت إضافة أمثلة تجريبية (يمكنك حذفها في أي وقت)")
        }
    }

    fun removeAllExamples() {
        viewModelScope.launch {
            container.exampleSeeder.removeAllExamples()
            _snackbarMessage.emit("تم حذف جميع الأمثلة التجريبية")
        }
    }

    fun parseMessagePreview(text: String): DetectedTransaction? {
        return BankMessageParser.parse(rawText = text, dateKey = DateUtils.todayKey())
    }

    suspend fun generateCsvReport(): String {
        val expenses = container.expenseRepository.getAllOnce()
        val installments = container.installmentRepository.getAllInstallmentsOnce()
        val payments = container.installmentRepository.getAllPaymentsOnce()
        val incomes = container.incomeRepository.getAllOnce()
        return CsvExporter.buildCsvContent(
            expenses = expenses,
            installments = installments,
            payments = payments,
            incomes = incomes,
            currencySymbol = uiState.value.currency.symbolAr
        )
    }

    fun showMessage(msg: String) {
        viewModelScope.launch { _snackbarMessage.emit(msg) }
    }

    private data class SettingsSnapshot(
        val currency: CurrencyOption,
        val themeMode: ThemeModeOption,
        val autoAddBank: Boolean,
        val developerProfile: DeveloperProfile
    )

    private data class RawDataSnapshot(
        val expenses: List<Expense>,
        val installments: List<Installment>,
        val payments: List<InstallmentPayment>,
        val incomes: List<MonthlyIncome>,
        val detected: List<DetectedTransaction>
    )

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MasroufiViewModel(container) as T
        }
    }
}
