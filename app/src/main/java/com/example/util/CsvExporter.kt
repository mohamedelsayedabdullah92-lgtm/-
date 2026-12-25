package com.example.util

import com.example.data.model.Expense
import com.example.data.model.Installment
import com.example.data.model.InstallmentPayment
import com.example.data.model.MonthlyIncome

object CsvExporter {

    private const val UTF8_BOM = "\uFEFF"

    fun buildCsvContent(
        expenses: List<Expense>,
        installments: List<Installment>,
        payments: List<InstallmentPayment>,
        incomes: List<MonthlyIncome>,
        currencySymbol: String
    ): String {
        val sb = StringBuilder()
        sb.append(UTF8_BOM)

        // Section 1: Monthly Incomes
        sb.appendLine("القسم,التفاصيل,المبلغ ($currencySymbol),التصنيف/الحالة,التاريخ/الاستحقاق,طريقة الدفع/التكرار,ملاحظات,مثال تجريبي")
        incomes.sortedByDescending { it.yearMonth }.forEach { income ->
            sb.appendLine(
                row(
                    "دخل شهري",
                    DateUtils.formatMonthYear(income.yearMonth),
                    formatPlain(income.amount),
                    "دخل",
                    "${DateUtils.yearOfYm(income.yearMonth)}-${DateUtils.monthOfYm(income.yearMonth).toString().padStart(2, '0')}",
                    "",
                    "",
                    "لا"
                )
            )
        }

        // Section 2: Expenses
        expenses.sortedByDescending { it.dateKey }.forEach { expense ->
            val recurringNote = if (expense.isRecurring) {
                if (expense.recurringActive) "متكرر شهريًا" else "متكرر (متوقف)"
            } else {
                ""
            }
            val notes = listOf(recurringNote, expense.notes).filter { it.isNotBlank() }.joinToString(" - ")
            sb.appendLine(
                row(
                    "مصروف",
                    expense.title,
                    formatPlain(expense.amount),
                    expense.category.labelAr,
                    DateUtils.formatDateIso(expense.dateKey),
                    expense.paymentMethod.labelAr,
                    notes,
                    if (expense.isExample) "نعم" else "لا"
                )
            )
        }

        // Section 3: Installments overview
        val installmentById = installments.associateBy { it.id }
        installments.sortedByDescending { it.createdAt }.forEach { inst ->
            sb.appendLine(
                row(
                    "قسط (ملخص)",
                    inst.title,
                    formatPlain(inst.totalAmount),
                    "${inst.totalCount} دفعة",
                    DateUtils.formatDateIso(inst.firstDueDateKey),
                    inst.frequency.labelAr,
                    "قيمة القسط: ${formatPlain(inst.installmentAmount)} ${inst.notes}".trim(),
                    if (inst.isExample) "نعم" else "لا"
                )
            )
        }

        // Section 4: Installment payments schedule
        payments.sortedWith(compareBy({ it.dueDateKey }, { it.installmentId }, { it.installmentIndex }))
            .forEach { payment ->
                val inst = installmentById[payment.installmentId]
                val statusLabel = when {
                    payment.isPaid -> "مدفوع"
                    payment.dueDateKey < DateUtils.todayKey() -> "متأخر"
                    else -> "قادم"
                }
                sb.appendLine(
                    row(
                        "دفعة قسط",
                        "${inst?.title ?: "قسط"} #${payment.installmentIndex}",
                        formatPlain(payment.amount),
                        statusLabel,
                        DateUtils.formatDateIso(payment.dueDateKey),
                        payment.paidDateKey?.let { "دُفع في ${DateUtils.formatDateIso(it)}" } ?: "",
                        payment.notes,
                        if (inst?.isExample == true) "نعم" else "لا"
                    )
                )
            }

        return sb.toString()
    }

    private fun formatPlain(amount: Double): String {
        return String.format(java.util.Locale.US, "%.2f", amount)
    }

    private fun row(vararg fields: String): String {
        return fields.joinToString(",") { escapeCsv(it) }
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value.replace("\r\n", " ").replace('\n', ' ').replace('\r', ' ')
        return if (cleaned.contains(',') || cleaned.contains('"')) {
            "\"${cleaned.replace("\"", "\"\"")}\""
        } else {
            cleaned
        }
    }
}
