package com.example.di

import android.content.Context
import com.example.data.local.MasroufiDatabase
import com.example.data.local.PreferencesStorage
import com.example.data.repository.DetectedTransactionRepository
import com.example.data.repository.ExpenseRepository
import com.example.data.repository.IncomeRepository
import com.example.data.repository.InstallmentRepository
import com.example.data.repository.LocalDetectedTransactionRepository
import com.example.data.repository.LocalExpenseRepository
import com.example.data.repository.LocalIncomeRepository
import com.example.data.repository.LocalInstallmentRepository
import com.example.data.repository.LocalOnlySyncCoordinator
import com.example.data.repository.LocalSettingsRepository
import com.example.data.repository.OptionalExampleSeeder
import com.example.data.repository.SettingsRepository
import com.example.data.repository.SyncCoordinator

/**
 * Manual dependency container wired once in MainActivity.
 * To add Firebase Auth + Firestore later, swap local repository implementations here.
 */
class AppContainer(context: Context) {
    private val database = MasroufiDatabase.getInstance(context)
    private val prefs = PreferencesStorage(context)

    val expenseRepository: ExpenseRepository = LocalExpenseRepository(database.expenseDao())
    val installmentRepository: InstallmentRepository = LocalInstallmentRepository(database.installmentDao())
    val incomeRepository: IncomeRepository = LocalIncomeRepository(database.incomeDao())
    val detectedTransactionRepository: DetectedTransactionRepository =
        LocalDetectedTransactionRepository(database.detectedTransactionDao())
    val settingsRepository: SettingsRepository = LocalSettingsRepository(prefs)
    val syncCoordinator: SyncCoordinator = LocalOnlySyncCoordinator()
    val exampleSeeder = OptionalExampleSeeder(
        expenseRepository = expenseRepository,
        installmentRepository = installmentRepository,
        incomeRepository = incomeRepository
    )
}
