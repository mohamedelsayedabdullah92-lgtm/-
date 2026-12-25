package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY dateKey DESC, id DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses")
    suspend fun getAllOnce(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE isRecurring = 1 AND recurringActive = 1 AND recurringGroupId IS NOT NULL")
    suspend fun getActiveRecurringTemplates(): List<ExpenseEntity>

    @Query("UPDATE expenses SET recurringActive = :active, updatedAt = :updatedAt WHERE recurringGroupId = :groupId")
    suspend fun updateRecurringActiveByGroup(groupId: String, active: Boolean, updatedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<ExpenseEntity>)

    @Update
    suspend fun update(entity: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM expenses WHERE isExample = 1")
    suspend fun deleteExamples()
}

@Dao
interface InstallmentDao {
    @Query("SELECT * FROM installments ORDER BY createdAt DESC, id DESC")
    fun observeAllInstallments(): Flow<List<InstallmentEntity>>

    @Query("SELECT * FROM installment_payments ORDER BY dueDateKey ASC, installmentIndex ASC")
    fun observeAllPayments(): Flow<List<InstallmentPaymentEntity>>

    @Query("SELECT * FROM installment_payments WHERE installmentId = :installmentId ORDER BY installmentIndex ASC")
    suspend fun getPaymentsForInstallment(installmentId: Long): List<InstallmentPaymentEntity>

    @Query("SELECT * FROM installments")
    suspend fun getAllInstallmentsOnce(): List<InstallmentEntity>

    @Query("SELECT * FROM installment_payments")
    suspend fun getAllPaymentsOnce(): List<InstallmentPaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstallment(entity: InstallmentEntity): Long

    @Update
    suspend fun updateInstallment(entity: InstallmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(entities: List<InstallmentPaymentEntity>)

    @Update
    suspend fun updatePayment(entity: InstallmentPaymentEntity)

    @Query("DELETE FROM installment_payments WHERE installmentId = :installmentId")
    suspend fun deletePaymentsForInstallment(installmentId: Long)

    @Query("DELETE FROM installments WHERE id = :id")
    suspend fun deleteInstallmentById(id: Long)

    @Query("DELETE FROM installments WHERE isExample = 1")
    suspend fun deleteExampleInstallments()
}

@Dao
interface IncomeDao {
    @Query("SELECT * FROM monthly_incomes ORDER BY yearMonth DESC")
    fun observeAll(): Flow<List<MonthlyIncomeEntity>>

    @Query("SELECT * FROM monthly_incomes")
    suspend fun getAllOnce(): List<MonthlyIncomeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MonthlyIncomeEntity)
}

@Dao
interface DetectedTransactionDao {
    @Query("SELECT * FROM detected_transactions ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DetectedTransactionEntity>>

    @Query("SELECT COUNT(*) FROM detected_transactions WHERE signatureHash = :hash")
    suspend fun countBySignature(hash: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: DetectedTransactionEntity): Long

    @Query("UPDATE detected_transactions SET isHandled = 1 WHERE id = :id")
    suspend fun markHandled(id: Long)

    @Query("DELETE FROM detected_transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM detected_transactions WHERE isHandled = 1")
    suspend fun clearHandled()
}

