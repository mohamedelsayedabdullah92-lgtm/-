package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class ExpenseCategory(
    val labelAr: String,
    val color: Color,
    val containerColor: Color,
    val icon: ImageVector
) {
    HOME(
        labelAr = "البيت",
        color = Color(0xFF0F766E),
        containerColor = Color(0xFFCCFBF1),
        icon = Icons.Rounded.Home
    ),
    FOOD(
        labelAr = "الطعام",
        color = Color(0xFFD97706),
        containerColor = Color(0xFFFEF3C7),
        icon = Icons.Rounded.Restaurant
    ),
    TRANSPORT(
        labelAr = "المواصلات",
        color = Color(0xFF0284C7),
        containerColor = Color(0xFFE0F2FE),
        icon = Icons.Rounded.DirectionsCar
    ),
    BILLS(
        labelAr = "الفواتير",
        color = Color(0xFF4F46E5),
        containerColor = Color(0xFFE0E7FF),
        icon = Icons.Rounded.ReceiptLong
    ),
    HEALTH(
        labelAr = "الصحة",
        color = Color(0xFFDC2626),
        containerColor = Color(0xFFFEE2E2),
        icon = Icons.Rounded.LocalHospital
    ),
    ENTERTAINMENT(
        labelAr = "الترفيه",
        color = Color(0xFF9333EA),
        containerColor = Color(0xFFF3E8FF),
        icon = Icons.Rounded.Movie
    ),
    OTHER(
        labelAr = "أخرى",
        color = Color(0xFF475569),
        containerColor = Color(0xFFE2E8F0),
        icon = Icons.Rounded.Category
    );

    companion object {
        fun fromName(raw: String): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class PaymentMethod(
    val labelAr: String,
    val icon: ImageVector
) {
    CASH("نقدي", Icons.Rounded.Payments),
    CARD("بطاقة بنكية", Icons.Rounded.CreditCard),
    TRANSFER("تحويل بنكي", Icons.Rounded.SwapHoriz),
    WALLET("محفظة إلكترونية", Icons.Rounded.AccountBalanceWallet);

    companion object {
        fun fromName(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class InstallmentFrequency(
    val labelAr: String,
    val shortAr: String
) {
    MONTHLY("شهريًا", "شهري"),
    BIWEEKLY("كل أسبوعين", "نصف شهري"),
    QUARTERLY("ربع سنوي (كل 3 أشهر)", "ربع سنوي");

    companion object {
        fun fromName(raw: String): InstallmentFrequency =
            entries.firstOrNull { it.name == raw } ?: MONTHLY
    }
}

enum class SyncStatus {
    LOCAL_ONLY,
    PENDING_SYNC,
    SYNCED;

    companion object {
        fun fromName(raw: String): SyncStatus =
            entries.firstOrNull { it.name == raw } ?: LOCAL_ONLY
    }
}

enum class PaymentStatus(val labelAr: String) {
    PAID("مدفوع"),
    OVERDUE("متأخر"),
    DUE_SOON("مستحق قريبًا"),
    UPCOMING("قادم")
}

enum class CurrencyOption(
    val code: String,
    val symbolAr: String,
    val labelAr: String
) {
    EGP("EGP", "ج.م", "جنيه مصري"),
    SAR("SAR", "ر.س", "ريال سعودي"),
    AED("AED", "د.إ", "درهم إماراتي"),
    KWD("KWD", "د.ك", "دينار كويتي"),
    JOD("JOD", "د.أ", "دينار أردني"),
    USD("USD", "$", "دولار أمريكي");

    companion object {
        fun fromCode(code: String): CurrencyOption =
            entries.firstOrNull { it.code == code } ?: EGP
    }
}

enum class ThemeModeOption(val labelAr: String) {
    SYSTEM("تلقائي"),
    LIGHT("فاتح"),
    DARK("داكن");

    companion object {
        fun fromName(raw: String): ThemeModeOption =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

enum class DetectedTransactionType(val labelAr: String) {
    EXPENSE("خصم / مصروف"),
    INCOME("إيداع / تحويل وارد")
}

data class DeveloperProfile(
    val name: String = "MSA Tech",
    val email: String = "ceo.msatech@gmail.com",
    val phone: String = "",
    val website: String = ""
)

data class DetectedTransaction(
    val id: Long = 0L,
    val signatureHash: String,
    val sourceName: String,
    val title: String,
    val amount: Double,
    val type: DetectedTransactionType,
    val suggestedCategory: ExpenseCategory,
    val suggestedPaymentMethod: PaymentMethod,
    val dateKey: Int,
    val rawMessage: String,
    val isHandled: Boolean = false,
    val isAutoAdded: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class Expense(
    val id: Long = 0L,
    val title: String,
    val amount: Double,
    val category: ExpenseCategory,
    val dateKey: Int,
    val paymentMethod: PaymentMethod,
    val notes: String = "",
    val isRecurring: Boolean = false,
    val recurringActive: Boolean = false,
    val recurringGroupId: String? = null,
    val isExample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val remoteId: String? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

data class Installment(
    val id: Long = 0L,
    val title: String,
    val totalAmount: Double,
    val installmentAmount: Double,
    val totalCount: Int,
    val firstDueDateKey: Int,
    val frequency: InstallmentFrequency,
    val notes: String = "",
    val isExample: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val remoteId: String? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

data class InstallmentPayment(
    val id: Long = 0L,
    val installmentId: Long,
    val installmentIndex: Int,
    val dueDateKey: Int,
    val amount: Double,
    val paidDateKey: Int? = null,
    val isPaid: Boolean = false,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class MonthlyIncome(
    val yearMonth: Int,
    val amount: Double,
    val updatedAt: Long = System.currentTimeMillis(),
    val remoteId: String? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY
)

data class InstallmentWithSchedule(
    val installment: Installment,
    val payments: List<InstallmentPayment>,
    val paidAmount: Double,
    val remainingAmount: Double,
    val paidCount: Int,
    val remainingCount: Int,
    val overdueCount: Int,
    val overdueAmount: Double,
    val nextDuePayment: InstallmentPayment?,
    val isCompleted: Boolean
)

data class UpcomingPaymentItem(
    val payment: InstallmentPayment,
    val installmentTitle: String,
    val status: PaymentStatus
)

data class CategoryTotal(
    val category: ExpenseCategory,
    val amount: Double,
    val percentage: Float,
    val count: Int
)

data class MonthlyComparisonPoint(
    val yearMonth: Int,
    val labelShort: String,
    val labelFull: String,
    val expensesTotal: Double,
    val installmentsPaidTotal: Double,
    val incomeTotal: Double
)

enum class AppDestination(val route: String, val labelAr: String) {
    HOME("home", "الرئيسية"),
    EXPENSES("expenses", "المصاريف"),
    INSTALLMENTS("installments", "الأقساط"),
    REPORTS("reports", "التقارير")
}
