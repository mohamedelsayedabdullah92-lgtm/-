package com.example.data.repository

import com.example.data.local.DetectedTransactionDao
import com.example.data.local.ExpenseDao
import com.example.data.local.IncomeDao
import com.example.data.local.InstallmentDao
import com.example.data.local.MonthlyIncomeEntity
import com.example.data.local.PreferencesStorage
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.CurrencyOption
import com.example.data.model.DetectedTransaction
import com.example.data.model.DeveloperProfile
import com.example.data.model.Expense
import com.example.data.model.ExpenseCategory
import com.example.data.model.Installment
import com.example.data.model.InstallmentFrequency
import com.example.data.model.InstallmentPayment
import com.example.data.model.MonthlyIncome
import com.example.data.model.PaymentMethod
import com.example.data.model.SyncStatus
import com.example.data.model.ThemeModeOption
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

class LocalExpenseRepository(
    private val expenseDao: ExpenseDao
) : ExpenseRepository {

    override val allExpenses: Flow<List<Expense>> =
        expenseDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun addExpense(expense: Expense): Long {
        val now = System.currentTimeMillis()
        val groupId = if (expense.isRecurring) {
            expense.recurringGroupId ?: UUID.randomUUID().toString()
        } else {
            null
        }
        return expenseDao.insert(
            expense.copy(
                recurringGroupId = groupId,
                recurringActive = expense.isRecurring && expense.recurringActive,
                createdAt = now,
                updatedAt = now,
                syncStatus = SyncStatus.LOCAL_ONLY
            ).toEntity()
        )
    }

    override suspend fun updateExpense(expense: Expense) {
        val now = System.currentTimeMillis()
        val groupId = if (expense.isRecurring) {
            expense.recurringGroupId ?: UUID.randomUUID().toString()
        } else {
            null
        }
        expenseDao.update(
            expense.copy(
                recurringGroupId = groupId,
                updatedAt = now,
                syncStatus = SyncStatus.LOCAL_ONLY
            ).toEntity()
        )
    }

    override suspend fun deleteExpense(id: Long) {
        expenseDao.deleteById(id)
    }

    override suspend fun setRecurringActive(groupId: String, active: Boolean) {
        expenseDao.updateRecurringActiveByGroup(groupId, active, System.currentTimeMillis())
    }

    override suspend fun ensureRecurringMaterializedForMonth(yearMonth: Int) {
        val all = expenseDao.getAllOnce()
        val grouped = all
            .filter { it.isRecurring && !it.recurringGroupId.isNullOrBlank() }
            .groupBy { it.recurringGroupId!! }

        val toInsert = mutableListOf<Expense>()
        val now = System.currentTimeMillis()

        for ((groupId, entries) in grouped) {
            // Skip paused groups
            if (entries.none { it.recurringActive }) continue
            // Earliest occurrence determines start month
            val earliest = entries.minByOrNull { it.dateKey } ?: continue
            val latest = entries.maxByOrNull { it.dateKey } ?: earliest
            val startYm = DateUtils.yearMonthOfDate(earliest.dateKey)
            if (yearMonth <= startYm) continue

            val alreadyExists = entries.any { DateUtils.yearMonthOfDate(it.dateKey) == yearMonth }
            if (alreadyExists) continue

            val targetYear = DateUtils.yearOfYm(yearMonth)
            val targetMonth = DateUtils.monthOfYm(yearMonth)
            val day = DateUtils.clampDayInMonth(targetYear, targetMonth, DateUtils.dayOfDate(latest.dateKey))
            val targetDateKey = DateUtils.makeDateKey(targetYear, targetMonth, day)

            toInsert.add(
                latest.toDomain().copy(
                    id = 0L,
                    dateKey = targetDateKey,
                    recurringGroupId = groupId,
                    recurringActive = true,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }

        if (toInsert.isNotEmpty()) {
            expenseDao.insertAll(toInsert.map { it.toEntity() })
        }
    }

    override suspend fun getAllOnce(): List<Expense> =
        expenseDao.getAllOnce().map { it.toDomain() }

    override suspend fun deleteExamples() {
        expenseDao.deleteExamples()
    }
}

class LocalInstallmentRepository(
    private val installmentDao: InstallmentDao
) : InstallmentRepository {

    override val allInstallments: Flow<List<Installment>> =
        installmentDao.observeAllInstallments().map { list -> list.map { it.toDomain() } }

    override val allPayments: Flow<List<InstallmentPayment>> =
        installmentDao.observeAllPayments().map { list -> list.map { it.toDomain() } }

    override suspend fun addInstallmentWithSchedule(installment: Installment): Long {
        val now = System.currentTimeMillis()
        val id = installmentDao.insertInstallment(
            installment.copy(
                createdAt = now,
                updatedAt = now,
                syncStatus = SyncStatus.LOCAL_ONLY
            ).toEntity()
        )
        val schedule = generateSchedule(
            installmentId = id,
            totalAmount = installment.totalAmount,
            installmentAmount = installment.installmentAmount,
            totalCount = installment.totalCount,
            firstDueDateKey = installment.firstDueDateKey,
            frequency = installment.frequency,
            now = now
        )
        installmentDao.insertPayments(schedule.map { it.toEntity() })
        return id
    }

    override suspend fun updateInstallment(installment: Installment, regenerateUnpaidSchedule: Boolean) {
        val now = System.currentTimeMillis()
        installmentDao.updateInstallment(
            installment.copy(
                updatedAt = now,
                syncStatus = SyncStatus.LOCAL_ONLY
            ).toEntity()
        )
        if (regenerateUnpaidSchedule) {
            val existing = installmentDao.getPaymentsForInstallment(installment.id)
            val hasPaid = existing.any { it.isPaid }
            if (!hasPaid) {
                installmentDao.deletePaymentsForInstallment(installment.id)
                val newSchedule = generateSchedule(
                    installmentId = installment.id,
                    totalAmount = installment.totalAmount,
                    installmentAmount = installment.installmentAmount,
                    totalCount = installment.totalCount,
                    firstDueDateKey = installment.firstDueDateKey,
                    frequency = installment.frequency,
                    now = now
                )
                installmentDao.insertPayments(newSchedule.map { it.toEntity() })
            }
        }
    }

    override suspend fun deleteInstallment(id: Long) {
        installmentDao.deleteInstallmentById(id)
    }

    override suspend fun recordPayment(
        payment: InstallmentPayment,
        paidDateKey: Int,
        paidAmount: Double,
        notes: String
    ) {
        installmentDao.updatePayment(
            payment.copy(
                amount = paidAmount,
                paidDateKey = paidDateKey,
                isPaid = true,
                notes = notes.ifBlank { payment.notes },
                updatedAt = System.currentTimeMillis()
            ).toEntity()
        )
    }

    override suspend fun undoPayment(payment: InstallmentPayment) {
        installmentDao.updatePayment(
            payment.copy(
                paidDateKey = null,
                isPaid = false,
                updatedAt = System.currentTimeMillis()
            ).toEntity()
        )
    }

    override suspend fun getAllInstallmentsOnce(): List<Installment> =
        installmentDao.getAllInstallmentsOnce().map { it.toDomain() }

    override suspend fun getAllPaymentsOnce(): List<InstallmentPayment> =
        installmentDao.getAllPaymentsOnce().map { it.toDomain() }

    override suspend fun deleteExamples() {
        installmentDao.deleteExampleInstallments()
    }

    private fun generateSchedule(
        installmentId: Long,
        totalAmount: Double,
        installmentAmount: Double,
        totalCount: Int,
        firstDueDateKey: Int,
        frequency: InstallmentFrequency,
        now: Long
    ): List<InstallmentPayment> {
        val safeCount = max(1, totalCount)
        val payments = mutableListOf<InstallmentPayment>()
        var remaining = totalAmount
        for (index in 1..safeCount) {
            val dueDate = when (frequency) {
                InstallmentFrequency.MONTHLY -> DateUtils.addMonths(firstDueDateKey, index - 1)
                InstallmentFrequency.BIWEEKLY -> DateUtils.addDays(firstDueDateKey, (index - 1) * 14)
                InstallmentFrequency.QUARTERLY -> DateUtils.addMonths(firstDueDateKey, (index - 1) * 3)
            }
            val amount = if (index == safeCount && abs(remaining) > 0.01) {
                round2(max(0.0, remaining))
            } else {
                round2(installmentAmount)
            }
            remaining -= amount
            payments.add(
                InstallmentPayment(
                    installmentId = installmentId,
                    installmentIndex = index,
                    dueDateKey = dueDate,
                    amount = if (amount > 0.0) amount else round2(installmentAmount),
                    paidDateKey = null,
                    isPaid = false,
                    createdAt = now,
                    updatedAt = now
                )
            )
        }
        return payments
    }

    private fun round2(value: Double): Double = round(value * 100.0) / 100.0
}

class LocalIncomeRepository(
    private val incomeDao: IncomeDao
) : IncomeRepository {

    override val allIncomes: Flow<List<MonthlyIncome>> =
        incomeDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun setIncomeForMonth(yearMonth: Int, amount: Double) {
        incomeDao.upsert(
            MonthlyIncomeEntity(
                yearMonth = yearMonth,
                amount = max(0.0, amount),
                updatedAt = System.currentTimeMillis(),
                remoteId = null,
                syncStatus = SyncStatus.LOCAL_ONLY.name
            )
        )
    }

    override suspend fun getAllOnce(): List<MonthlyIncome> =
        incomeDao.getAllOnce().map { it.toDomain() }
}

class LocalDetectedTransactionRepository(
    private val dao: DetectedTransactionDao
) : DetectedTransactionRepository {
    override val allDetected: Flow<List<DetectedTransaction>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun recordDetected(tx: DetectedTransaction): Long {
        if (dao.countBySignature(tx.signatureHash) > 0) return -1L
        return dao.insert(tx.toEntity())
    }

    override suspend fun markHandled(id: Long) {
        dao.markHandled(id)
    }

    override suspend fun delete(id: Long) {
        dao.deleteById(id)
    }

    override suspend fun clearHandled() {
        dao.clearHandled()
    }
}

class LocalSettingsRepository(
    private val storage: PreferencesStorage
) : SettingsRepository {
    override val currency: Flow<CurrencyOption> = storage.currencyOption
    override val themeMode: Flow<ThemeModeOption> = storage.themeMode
    override val autoAddBankTransactions: Flow<Boolean> = storage.autoAddBankTransactions
    override val developerProfile: Flow<DeveloperProfile> = storage.developerProfile
    override suspend fun setCurrency(option: CurrencyOption) = storage.setCurrency(option)
    override suspend fun setThemeMode(mode: ThemeModeOption) = storage.setThemeMode(mode)
    override suspend fun setAutoAddBankTransactions(enabled: Boolean) = storage.setAutoAddBankTransactions(enabled)
    override suspend fun setDeveloperProfile(profile: DeveloperProfile) = storage.setDeveloperProfile(profile)
}

/**
 * Explicit, optional sample data loader triggered ONLY by user tap.
 * Every inserted record has isExample = true so the user can delete all examples in one tap.
 */
class OptionalExampleSeeder(
    private val expenseRepository: ExpenseRepository,
    private val installmentRepository: InstallmentRepository,
    private val incomeRepository: IncomeRepository
) {
    suspend fun loadOptionalExamples(selectedYearMonth: Int) {
        val today = DateUtils.todayKey()
        val ymYear = DateUtils.yearOfYm(selectedYearMonth)
        val ymMonth = DateUtils.monthOfYm(selectedYearMonth)

        // Add sample monthly income if current month has no income recorded yet
        val existingIncome = incomeRepository.getAllOnce().firstOrNull { it.yearMonth == selectedYearMonth }
        if (existingIncome == null || existingIncome.amount <= 0.0) {
            incomeRepository.setIncomeForMonth(selectedYearMonth, 12000.0)
        }

        val sampleExpenses = listOf(
            Expense(
                title = "إيجار الشقة",
                amount = 2800.0,
                category = ExpenseCategory.HOME,
                dateKey = DateUtils.makeDateKey(ymYear, ymMonth, 1),
                paymentMethod = PaymentMethod.TRANSFER,
                notes = "مثال لمصروف شهري متكرر",
                isRecurring = true,
                recurringActive = true,
                isExample = true
            ),
            Expense(
                title = "مشتريات السوبرماركت",
                amount = 640.0,
                category = ExpenseCategory.FOOD,
                dateKey = DateUtils.makeDateKey(ymYear, ymMonth, DateUtils.clampDayInMonth(ymYear, ymMonth, 5)),
                paymentMethod = PaymentMethod.CARD,
                notes = "مقاضي الأسبوع",
                isExample = true
            ),
            Expense(
                title = "فاتورة الكهرباء والمياه",
                amount = 385.0,
                category = ExpenseCategory.BILLS,
                dateKey = DateUtils.makeDateKey(ymYear, ymMonth, DateUtils.clampDayInMonth(ymYear, ymMonth, 10)),
                paymentMethod = PaymentMethod.WALLET,
                notes = "فاتورة شهرية",
                isRecurring = true,
                recurringActive = true,
                isExample = true
            ),
            Expense(
                title = "وقود السيارة",
                amount = 210.0,
                category = ExpenseCategory.TRANSPORT,
                dateKey = DateUtils.makeDateKey(ymYear, ymMonth, DateUtils.clampDayInMonth(ymYear, ymMonth, 14)),
                paymentMethod = PaymentMethod.CARD,
                isExample = true
            ),
            Expense(
                title = "صيدلية ومستلزمات طبية",
                amount = 165.0,
                category = ExpenseCategory.HEALTH,
                dateKey = DateUtils.makeDateKey(ymYear, ymMonth, DateUtils.clampDayInMonth(ymYear, ymMonth, 18)),
                paymentMethod = PaymentMethod.CASH,
                isExample = true
            )
        )
        sampleExpenses.forEach { expenseRepository.addExpense(it) }

        // Add previous month expense for comparison chart
        val prevYm = DateUtils.shiftYearMonth(selectedYearMonth, -1)
        val prevYear = DateUtils.yearOfYm(prevYm)
        val prevMonth = DateUtils.monthOfYm(prevYm)
        expenseRepository.addExpense(
            Expense(
                title = "مشتريات المنزل (الشهر السابق)",
                amount = 980.0,
                category = ExpenseCategory.HOME,
                dateKey = DateUtils.makeDateKey(prevYear, prevMonth, 12),
                paymentMethod = PaymentMethod.CARD,
                isExample = true
            )
        )
        expenseRepository.addExpense(
            Expense(
                title = "مطاعم وترفيه عائلي",
                amount = 420.0,
                category = ExpenseCategory.ENTERTAINMENT,
                dateKey = DateUtils.makeDateKey(prevYear, prevMonth, 20),
                paymentMethod = PaymentMethod.CARD,
                isExample = true
            )
        )

        // Add sample installment with one overdue payment & upcoming payments
        val firstDueLaptop = DateUtils.addMonths(today, -1)
        val laptopId = installmentRepository.addInstallmentWithSchedule(
            Installment(
                title = "لابتوب للعمل",
                totalAmount = 3600.0,
                installmentAmount = 600.0,
                totalCount = 6,
                firstDueDateKey = firstDueLaptop,
                frequency = InstallmentFrequency.MONTHLY,
                notes = "تقسيط بدون فوائد (مثال)",
                isExample = true
            )
        )
        // Mark no payments yet on laptop so the user sees an overdue alert clearly!
        val laptopPayments = installmentRepository.getAllPaymentsOnce().filter { it.installmentId == laptopId }
        if (laptopPayments.size >= 2) {
            // Keep first overdue? Better: first paid, wait let's show 1 paid and 1 overdue on phone, and 1 upcoming on laptop!
            installmentRepository.recordPayment(
                payment = laptopPayments.first(),
                paidDateKey = firstDueLaptop,
                paidAmount = 600.0,
                notes = "الدفعة الأولى (مثال)"
            )
        }

        val phoneFirstDue = DateUtils.addDays(today, -5)
        installmentRepository.addInstallmentWithSchedule(
            Installment(
                title = "هاتف ذكي",
                totalAmount = 2400.0,
                installmentAmount = 400.0,
                totalCount = 6,
                firstDueDateKey = phoneFirstDue,
                frequency = InstallmentFrequency.MONTHLY,
                notes = "مثال لقسط متأخر للتوضيح",
                isExample = true
            )
        )
    }

    suspend fun removeAllExamples() {
        expenseRepository.deleteExamples()
        installmentRepository.deleteExamples()
    }
}
