package com.example.data.repository

import com.example.data.model.CurrencyOption
import com.example.data.model.DetectedTransaction
import com.example.data.model.DeveloperProfile
import com.example.data.model.Expense
import com.example.data.model.Installment
import com.example.data.model.InstallmentPayment
import com.example.data.model.MonthlyIncome
import com.example.data.model.ThemeModeOption
import kotlinx.coroutines.flow.Flow

/**
 * Clean repository abstractions so local Room persistence can later be paired with
 * Firebase Auth + Firestore cloud synchronization without modifying ViewModels or UI.
 */
interface ExpenseRepository {
    val allExpenses: Flow<List<Expense>>
    suspend fun addExpense(expense: Expense): Long
    suspend fun updateExpense(expense: Expense)
    suspend fun deleteExpense(id: Long)
    suspend fun setRecurringActive(groupId: String, active: Boolean)
    suspend fun ensureRecurringMaterializedForMonth(yearMonth: Int)
    suspend fun getAllOnce(): List<Expense>
    suspend fun deleteExamples()
}

interface InstallmentRepository {
    val allInstallments: Flow<List<Installment>>
    val allPayments: Flow<List<InstallmentPayment>>
    suspend fun addInstallmentWithSchedule(installment: Installment): Long
    suspend fun updateInstallment(installment: Installment, regenerateUnpaidSchedule: Boolean = false)
    suspend fun deleteInstallment(id: Long)
    suspend fun recordPayment(payment: InstallmentPayment, paidDateKey: Int, paidAmount: Double, notes: String = "")
    suspend fun undoPayment(payment: InstallmentPayment)
    suspend fun getAllInstallmentsOnce(): List<Installment>
    suspend fun getAllPaymentsOnce(): List<InstallmentPayment>
    suspend fun deleteExamples()
}

interface IncomeRepository {
    val allIncomes: Flow<List<MonthlyIncome>>
    suspend fun setIncomeForMonth(yearMonth: Int, amount: Double)
    suspend fun getAllOnce(): List<MonthlyIncome>
}

interface DetectedTransactionRepository {
    val allDetected: Flow<List<DetectedTransaction>>
    suspend fun recordDetected(tx: DetectedTransaction): Long
    suspend fun markHandled(id: Long)
    suspend fun delete(id: Long)
    suspend fun clearHandled()
}

interface SettingsRepository {
    val currency: Flow<CurrencyOption>
    val themeMode: Flow<ThemeModeOption>
    val autoAddBankTransactions: Flow<Boolean>
    val developerProfile: Flow<DeveloperProfile>
    suspend fun setCurrency(option: CurrencyOption)
    suspend fun setThemeMode(mode: ThemeModeOption)
    suspend fun setAutoAddBankTransactions(enabled: Boolean)
    suspend fun setDeveloperProfile(profile: DeveloperProfile)
}

/**
 * Extension point for future Firebase Auth & Firestore sync.
 * Currently runs in local-only mode with no API keys or login required.
 */
interface SyncCoordinator {
    val isCloudSyncEnabled: Boolean
    val statusLabelAr: String
    suspend fun syncPendingChanges(): Result<Unit>
}

class LocalOnlySyncCoordinator : SyncCoordinator {
    override val isCloudSyncEnabled: Boolean = false
    override val statusLabelAr: String = "حفظ محلي على الجهاز"
    override suspend fun syncPendingChanges(): Result<Unit> = Result.success(Unit)
}
