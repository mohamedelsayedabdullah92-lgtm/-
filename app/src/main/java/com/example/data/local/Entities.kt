package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.model.DetectedTransaction
import com.example.data.model.DetectedTransactionType
import com.example.data.model.Expense
import com.example.data.model.ExpenseCategory
import com.example.data.model.Installment
import com.example.data.model.InstallmentFrequency
import com.example.data.model.InstallmentPayment
import com.example.data.model.MonthlyIncome
import com.example.data.model.PaymentMethod
import com.example.data.model.SyncStatus

@Entity(
    tableName = "expenses",
    indices = [
        Index(value = ["dateKey"]),
        Index(value = ["recurringGroupId", "dateKey"])
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val amount: Double,
    val category: String,
    val dateKey: Int,
    val paymentMethod: String,
    val notes: String,
    val isRecurring: Boolean,
    val recurringActive: Boolean,
    val recurringGroupId: String?,
    val isExample: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val remoteId: String?,
    val syncStatus: String
)

@Entity(tableName = "installments")
data class InstallmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val totalAmount: Double,
    val installmentAmount: Double,
    val totalCount: Int,
    val firstDueDateKey: Int,
    val frequency: String,
    val notes: String,
    val isExample: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val remoteId: String?,
    val syncStatus: String
)

@Entity(
    tableName = "installment_payments",
    foreignKeys = [
        ForeignKey(
            entity = InstallmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["installmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["installmentId"]),
        Index(value = ["dueDateKey"])
    ]
)
data class InstallmentPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val installmentId: Long,
    val installmentIndex: Int,
    val dueDateKey: Int,
    val amount: Double,
    val paidDateKey: Int?,
    val isPaid: Boolean,
    val notes: String,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "monthly_incomes")
data class MonthlyIncomeEntity(
    @PrimaryKey val yearMonth: Int,
    val amount: Double,
    val updatedAt: Long,
    val remoteId: String?,
    val syncStatus: String
)

fun ExpenseEntity.toDomain(): Expense = Expense(
    id = id,
    title = title,
    amount = amount,
    category = ExpenseCategory.fromName(category),
    dateKey = dateKey,
    paymentMethod = PaymentMethod.fromName(paymentMethod),
    notes = notes,
    isRecurring = isRecurring,
    recurringActive = recurringActive,
    recurringGroupId = recurringGroupId,
    isExample = isExample,
    createdAt = createdAt,
    updatedAt = updatedAt,
    remoteId = remoteId,
    syncStatus = SyncStatus.fromName(syncStatus)
)

fun Expense.toEntity(): ExpenseEntity = ExpenseEntity(
    id = id,
    title = title,
    amount = amount,
    category = category.name,
    dateKey = dateKey,
    paymentMethod = paymentMethod.name,
    notes = notes,
    isRecurring = isRecurring,
    recurringActive = recurringActive,
    recurringGroupId = recurringGroupId,
    isExample = isExample,
    createdAt = createdAt,
    updatedAt = updatedAt,
    remoteId = remoteId,
    syncStatus = syncStatus.name
)

fun InstallmentEntity.toDomain(): Installment = Installment(
    id = id,
    title = title,
    totalAmount = totalAmount,
    installmentAmount = installmentAmount,
    totalCount = totalCount,
    firstDueDateKey = firstDueDateKey,
    frequency = InstallmentFrequency.fromName(frequency),
    notes = notes,
    isExample = isExample,
    createdAt = createdAt,
    updatedAt = updatedAt,
    remoteId = remoteId,
    syncStatus = SyncStatus.fromName(syncStatus)
)

fun Installment.toEntity(): InstallmentEntity = InstallmentEntity(
    id = id,
    title = title,
    totalAmount = totalAmount,
    installmentAmount = installmentAmount,
    totalCount = totalCount,
    firstDueDateKey = firstDueDateKey,
    frequency = frequency.name,
    notes = notes,
    isExample = isExample,
    createdAt = createdAt,
    updatedAt = updatedAt,
    remoteId = remoteId,
    syncStatus = syncStatus.name
)

fun InstallmentPaymentEntity.toDomain(): InstallmentPayment = InstallmentPayment(
    id = id,
    installmentId = installmentId,
    installmentIndex = installmentIndex,
    dueDateKey = dueDateKey,
    amount = amount,
    paidDateKey = paidDateKey,
    isPaid = isPaid,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun InstallmentPayment.toEntity(): InstallmentPaymentEntity = InstallmentPaymentEntity(
    id = id,
    installmentId = installmentId,
    installmentIndex = installmentIndex,
    dueDateKey = dueDateKey,
    amount = amount,
    paidDateKey = paidDateKey,
    isPaid = isPaid,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun MonthlyIncomeEntity.toDomain(): MonthlyIncome = MonthlyIncome(
    yearMonth = yearMonth,
    amount = amount,
    updatedAt = updatedAt,
    remoteId = remoteId,
    syncStatus = SyncStatus.fromName(syncStatus)
)

fun MonthlyIncome.toEntity(): MonthlyIncomeEntity = MonthlyIncomeEntity(
    yearMonth = yearMonth,
    amount = amount,
    updatedAt = updatedAt,
    remoteId = remoteId,
    syncStatus = syncStatus.name
)

@Entity(
    tableName = "detected_transactions",
    indices = [Index(value = ["signatureHash"], unique = true)]
)
data class DetectedTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val signatureHash: String,
    val sourceName: String,
    val title: String,
    val amount: Double,
    val type: String,
    val suggestedCategory: String,
    val suggestedPaymentMethod: String,
    val dateKey: Int,
    val rawMessage: String,
    val isHandled: Boolean,
    val isAutoAdded: Boolean,
    val createdAt: Long
)

fun DetectedTransactionEntity.toDomain(): DetectedTransaction = DetectedTransaction(
    id = id,
    signatureHash = signatureHash,
    sourceName = sourceName,
    title = title,
    amount = amount,
    type = DetectedTransactionType.entries.firstOrNull { it.name == type } ?: DetectedTransactionType.EXPENSE,
    suggestedCategory = ExpenseCategory.fromName(suggestedCategory),
    suggestedPaymentMethod = PaymentMethod.fromName(suggestedPaymentMethod),
    dateKey = dateKey,
    rawMessage = rawMessage,
    isHandled = isHandled,
    isAutoAdded = isAutoAdded,
    createdAt = createdAt
)

fun DetectedTransaction.toEntity(): DetectedTransactionEntity = DetectedTransactionEntity(
    id = id,
    signatureHash = signatureHash,
    sourceName = sourceName,
    title = title,
    amount = amount,
    type = type.name,
    suggestedCategory = suggestedCategory.name,
    suggestedPaymentMethod = suggestedPaymentMethod.name,
    dateKey = dateKey,
    rawMessage = rawMessage,
    isHandled = isHandled,
    isAutoAdded = isAutoAdded,
    createdAt = createdAt
)

