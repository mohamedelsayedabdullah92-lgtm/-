package com.example.util

import com.example.data.model.DetectedTransaction
import com.example.data.model.DetectedTransactionType
import com.example.data.model.ExpenseCategory
import com.example.data.model.PaymentMethod
import java.security.MessageDigest
import java.util.Locale

/**
 * Local, on-device parser for Egyptian banks, InstaPay, and mobile wallet SMS / notifications.
 * Handles both Arabic and English messages, Arabic-Indic numerals, and ignores card numbers & balances.
 */
object BankMessageParser {

    private val bankPatterns: List<Pair<String, List<String>>> = listOf(
        "إنستا باي (InstaPay)" to listOf("instapay", "انستا باي", "إنستا باي", "انستاباي", "إنستاباي", "ipn"),
        "البنك الأهلي المصري" to listOf("nbe", "national bank of egypt", "الأهلي", "الاهلي", "alahly", "ahly"),
        "بنك مصر" to listOf("banque misr", "بنك مصر", "bm online", "bm-"),
        "البنك التجاري الدولي CIB" to listOf("cib", "التجاري الدولي", "التجارى الدولى"),
        "QNB الأهلي" to listOf("qnb", "قطر الوطني"),
        "بنك القاهرة" to listOf("بنك القاهرة", "banque du caire", "bdc"),
        "بنك الإسكندرية" to listOf("alexbank", "الإسكندرية", "الاسكندرية"),
        "فودافون كاش" to listOf("vodafone cash", "فودافون كاش", "vf-cash", "vfcash"),
        "أورانج كاش" to listOf("orange cash", "أورانج كاش", "اورانج كاش"),
        "اتصالات كاش" to listOf("etisalat cash", "اتصالات كاش", "e& cash"),
        "WE Pay" to listOf("we pay", "وي باي"),
        "فوري Fawry" to listOf("fawry", "فوري", "فورى"),
        "تيلدا Telda" to listOf("telda", "تيلدا"),
        "HSBC" to listOf("hsbc"),
        "FABMISR" to listOf("fabmisr", "أبوظبي الأول", "ابوظبي الاول"),
        "ADIB" to listOf("adib", "مصرف أبوظبي الإسلامي", "مصرف ابوظبي الاسلامي"),
        "AAIB" to listOf("aaib", "العربي الأفريقي", "العربي الافريقي"),
        "بنك فيصل" to listOf("فيصل", "faisal"),
        "كليفر Klivvr" to listOf("klivvr", "كليفر"),
        "ثندر Thndr" to listOf("thndr", "ثندر")
    )

    private val debitKeywords = listOf(
        "تم خصم", "خصم مبلغ", "خصم", "تم سحب", "سحب مبلغ", "سحب",
        "تم شراء", "عملية شراء", "مشتريات", "شراء",
        "تم تحويل", "تحويل مبلغ", "تحويل صادر", "تحويل إلى", "تحويل الى",
        "تم ارسال", "تم إرسال", "إرسال", "ارسال",
        "تم دفع", "تم سداد", "سداد", "دفع مبلغ", "مدفوعات",
        "debited", "debit", "spent", "purchase", "purchased",
        "payment", "paid", "withdrawn", "withdrawal",
        "sent", "outgoing", "deducted", "charged", "transferred to"
    )

    private val creditKeywords = listOf(
        "تم ايداع", "تم إيداع", "إيداع مبلغ", "ايداع مبلغ", "ايداع", "إيداع",
        "تم استلام", "استلام مبلغ", "استلام",
        "تحويل وارد", "تحويل لك", "مبلغ مستلم",
        "تم اضافة", "تم إضافة", "اضافة", "إضافة",
        "مرتب", "راتب", "استرداد", "مرتجع",
        "credited", "credit", "received", "deposit", "deposited",
        "refund", "incoming", "added to your account", "transferred from", "salary"
    )

    private val ignoreKeywords = listOf(
        "رمز التحقق", "كود التفعيل", "كلمة المرور", "الرقم السري",
        "otp", "verification code", "one time password", "passcode", "do not share", "لا تشارك"
    )

    private val amountWithCurrencyRegex = Regex(
        """(?i)(?:(?:egp|l\.e\.?|le)\s*([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)|([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)\s*(?:egp|l\.e\.?|le|جنيهًا|جنيهاً|جنيها|جنيه|ج\.م|جم))"""
    )

    private val labeledAmountRegex = Regex(
        """(?i)(?:مبلغ|بمبلغ|قيمة|بقيمة|amount|amt)\s*[:\-]?\s*([0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?)"""
    )

    private val merchantPatterns = listOf(
        Regex("""(?:لدى|عند|في|بـ|من|إلى|الى|لـ|لصالح)\s+([^\n.,؛،*]{2,40})"""),
        Regex("""(?i)(?:at|to|from|merchant|payee)\s*[:\-]?\s*([^\n.,;*]{2,40})""")
    )

    private val balanceClauseRegex = Regex(
        """(?i)(?:الرصيد\s*(?:المتاح|الحالي|الكلي|الجديد)?|رصيدك|available\s*balance|avail\s*bal|current\s*balance|balance|bal)\s*[:\-]?\s*(?:egp|l\.e\.?|le)?\s*[0-9]+(?:,[0-9]{3})*(?:\.[0-9]{1,2})?\s*(?:egp|l\.e\.?|le|جنيه|ج\.م|جم)?"""
    )

    private val knownPackageHints = mapOf(
        "com.egyptianbanks.instapay" to "إنستا باي (InstaPay)",
        "com.cib.mobile" to "البنك التجاري الدولي CIB",
        "com.nbe.alahly" to "البنك الأهلي المصري",
        "com.banquemisr" to "بنك مصر",
        "com.vodafone.cash" to "فودافون كاش",
        "com.fawry" to "فوري Fawry",
        "com.telda" to "تيلدا Telda"
    )

    fun parse(
        rawText: String,
        titleHint: String = "",
        packageName: String = "",
        dateKey: Int = DateUtils.todayKey()
    ): DetectedTransaction? {
        val combinedRaw = listOf(titleHint, rawText)
            .filter { it.isNotBlank() }
            .joinToString("\n")
            .trim()
        if (combinedRaw.length < 8) return null

        val normalized = normalizeDigits(combinedRaw)
        val lower = normalized.lowercase(Locale.US)

        // Never parse OTP / security messages
        if (ignoreKeywords.any { lower.contains(it) }) return null

        val sourceName = detectSource(lower, packageName)
        val isFromKnownApp = knownPackageHints.keys.any { packageName.contains(it, ignoreCase = true) }

        val hasDebit = debitKeywords.any { lower.contains(it) }
        val hasCredit = creditKeywords.any { lower.contains(it) }

        // Require either a bank/wallet keyword/package OR a clear transaction keyword + currency
        if (sourceName == null && !isFromKnownApp) {
            val hasCurrency = lower.contains("egp") || lower.contains("ج.م") || lower.contains("جنيه")
            if (!hasCurrency || (!hasDebit && !hasCredit)) return null
        }

        if (!hasDebit && !hasCredit) return null

        val type = when {
            hasCredit && !hasDebit -> DetectedTransactionType.INCOME
            hasDebit && !hasCredit -> DetectedTransactionType.EXPENSE
            // When both appear (e.g. "received transfer" vs "sent"), check whichever appears earliest
            else -> {
                val firstDebit = debitKeywords.mapNotNull { kw -> lower.indexOf(kw).takeIf { it >= 0 } }.minOrNull() ?: Int.MAX_VALUE
                val firstCredit = creditKeywords.mapNotNull { kw -> lower.indexOf(kw).takeIf { it >= 0 } }.minOrNull() ?: Int.MAX_VALUE
                if (firstCredit < firstDebit) DetectedTransactionType.INCOME else DetectedTransactionType.EXPENSE
            }
        }

        val amount = extractTransactionAmount(normalized) ?: return null
        if (amount <= 0.0) return null

        val resolvedSource = sourceName
            ?: knownPackageHints.entries.firstOrNull { packageName.contains(it.key, ignoreCase = true) }?.value
            ?: "معاملة بنكية"

        val merchant = extractMerchant(normalized)
        val txTitle = buildTitle(resolvedSource, merchant, type)
        val category = if (type == DetectedTransactionType.EXPENSE) {
            guessCategory("$lower ${merchant.lowercase(Locale.US)}")
        } else {
            ExpenseCategory.OTHER
        }
        val paymentMethod = guessPaymentMethod(lower, resolvedSource)
        val signature = buildSignature(resolvedSource, amount, type, dateKey, normalized)

        return DetectedTransaction(
            signatureHash = signature,
            sourceName = resolvedSource,
            title = txTitle,
            amount = amount,
            type = type,
            suggestedCategory = category,
            suggestedPaymentMethod = paymentMethod,
            dateKey = dateKey,
            rawMessage = combinedRaw.take(400)
        )
    }

    private fun detectSource(lowerText: String, packageName: String): String? {
        val pkgLower = packageName.lowercase(Locale.US)
        for ((name, keywords) in bankPatterns) {
            if (keywords.any { lowerText.contains(it) || pkgLower.contains(it) }) {
                return name
            }
        }
        return null
    }

    private fun extractTransactionAmount(normalized: String): Double? {
        // Strip balance sections first so we pick the transaction amount, not the remaining balance
        val withoutBalance = balanceClauseRegex.replace(normalized, " ")

        val labeledMatch = labeledAmountRegex.find(withoutBalance)
        if (labeledMatch != null) {
            val value = labeledMatch.groupValues[1].replace(",", "").toDoubleOrNull()
            if (value != null && value > 0.0) return value
        }

        val currencyMatch = amountWithCurrencyRegex.find(withoutBalance)
        if (currencyMatch != null) {
            val rawNum = currencyMatch.groupValues[1].ifBlank { currencyMatch.groupValues[2] }
            val value = rawNum.replace(",", "").toDoubleOrNull()
            if (value != null && value > 0.0) return value
        }

        // Fallback to original text if balance strip removed the only amount
        val fallback = amountWithCurrencyRegex.find(normalized)
        if (fallback != null) {
            val rawNum = fallback.groupValues[1].ifBlank { fallback.groupValues[2] }
            val value = rawNum.replace(",", "").toDoubleOrNull()
            if (value != null && value > 0.0) return value
        }
        return null
    }

    private fun extractMerchant(text: String): String {
        val cleaned = balanceClauseRegex.replace(text, " ")
        for (pattern in merchantPatterns) {
            val match = pattern.find(cleaned)
            if (match != null) {
                val candidate = match.groupValues[1]
                    .trim()
                    .replace(Regex("""\s+"""), " ")
                    .trimEnd(':', '-', '،', '.', ' ')
                val lowerCand = candidate.lowercase(Locale.US)
                val looksNoise = lowerCand.startsWith("حساب") ||
                    lowerCand.startsWith("بطاق") ||
                    lowerCand.startsWith("account") ||
                    lowerCand.startsWith("card") ||
                    lowerCand.startsWith("your ") ||
                    lowerCand.startsWith(" egp") ||
                    candidate.all { it.isDigit() || it == '*' || it == ' ' }
                if (!looksNoise && candidate.length in 2..36) {
                    return candidate
                }
            }
        }
        return ""
    }

    private fun buildTitle(source: String, merchant: String, type: DetectedTransactionType): String {
        return when {
            merchant.isNotBlank() && source.contains("إنستا باي") ->
                if (type == DetectedTransactionType.EXPENSE) "إنستا باي: $merchant" else "تحويل وارد: $merchant"
            merchant.isNotBlank() -> merchant
            source.contains("إنستا باي") ->
                if (type == DetectedTransactionType.EXPENSE) "تحويل إنستا باي صادر" else "تحويل إنستا باي وارد"
            type == DetectedTransactionType.EXPENSE -> "عملية من $source"
            else -> "إيداع في $source"
        }
    }

    private fun guessCategory(lower: String): ExpenseCategory = when {
        listOf("مطعم", "كافيه", "كافية", "سوبرماركت", "ماركت", "كارفور", "كازيون", "بيم", "طلبات", "talabat", "kfc", "mcdonald", "starbucks", "food", "grocery", "market", "restaurant", "cafe", "bakery")
            .any { lower.contains(it) } -> ExpenseCategory.FOOD
        listOf("أوبر", "اوبر", "كريم", "إندرايف", "اندرايف", "uber", "careem", "indrive", "بنزين", "وقود", "وطنية", "شيل", "موبيل", "fuel", "gas", "petrol", "taxi", "metro", "swvl", "train")
            .any { lower.contains(it) } -> ExpenseCategory.TRANSPORT
        listOf("كهرباء", "مياه", "غاز", "فوري", "fawry", "فاتورة", "انترنت", "إنترنت", "اتصالات", "فودافون", "أورانج", "اورانج", "we ", "telecom", "vodafone", "orange", "etisalat", "bill", "internet")
            .any { lower.contains(it) } -> ExpenseCategory.BILLS
        listOf("صيدلية", "صيدليه", "العزبي", "دواء", "مستشفى", "عيادة", "دكتور", "معمل", "pharmacy", "hospital", "clinic", "medical", "lab", "doctor")
            .any { lower.contains(it) } -> ExpenseCategory.HEALTH
        listOf("سينما", "نتفليكس", "netflix", "spotify", "شاهد", "shahid", "steam", "playstation", "cinema", "game", "تذاكر")
            .any { lower.contains(it) } -> ExpenseCategory.ENTERTAINMENT
        listOf("إيجار", "ايجار", "صيانة", "أثاث", "اثاث", "ايكيا", "ikea", "شقة", "منزل", "rent", "furniture", "home")
            .any { lower.contains(it) } -> ExpenseCategory.HOME
        else -> ExpenseCategory.OTHER
    }

    private fun guessPaymentMethod(lower: String, source: String): PaymentMethod = when {
        source.contains("إنستا باي") || lower.contains("instapay") || lower.contains("انستاباي") || lower.contains("إنستاباي") ->
            PaymentMethod.TRANSFER
        source.contains("كاش") || source.contains("WE Pay") || source.contains("فوري") || source.contains("تيلدا") ||
            lower.contains("wallet") || lower.contains("محفظة") ->
            PaymentMethod.WALLET
        lower.contains("تحويل") || lower.contains("transfer") ->
            PaymentMethod.TRANSFER
        lower.contains("سحب") || lower.contains("atm") || lower.contains("withdraw") ->
            PaymentMethod.CASH
        else -> PaymentMethod.CARD
    }

    private fun normalizeDigits(input: String): String {
        return input
            .replace('٠', '0')
            .replace('١', '1')
            .replace('٢', '2')
            .replace('٣', '3')
            .replace('٤', '4')
            .replace('٥', '5')
            .replace('٦', '6')
            .replace('٧', '7')
            .replace('٨', '8')
            .replace('٩', '9')
            .replace('٫', '.')
            .replace('٬', ',')
    }

    private fun buildSignature(
        source: String,
        amount: Double,
        type: DetectedTransactionType,
        dateKey: Int,
        normalized: String
    ): String {
        val raw = "$source|${String.format(Locale.US, "%.2f", amount)}|${type.name}|$dateKey|${normalized.take(120)}"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.take(16).joinToString("") { "%02x".format(it) }
    }
}
