package com.example.service

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import com.example.data.model.DetectedTransaction
import com.example.util.BankMessageParser
import com.example.util.DateUtils

enum class SmsScanRange(val labelAr: String, val daysBack: Int?) {
    LAST_30_DAYS("آخر 30 يوم", 30),
    LAST_90_DAYS("آخر 3 أشهر", 90),
    LAST_180_DAYS("آخر 6 أشهر", 180),
    ALL("كل الرسائل", null)
}

data class SmsScanResult(
    val scannedMessagesCount: Int,
    val foundTransactions: List<DetectedTransaction>
)

/**
 * On-demand local scanner for historical SMS messages in the user's inbox.
 * Requires runtime READ_SMS permission granted explicitly by the user.
 * All processing runs 100% locally on the device; no SMS text leaves the phone.
 */
object HistoricalSmsScanner {

    fun hasReadSmsPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun scanInbox(
        context: Context,
        range: SmsScanRange,
        maxMessages: Int = 1000
    ): SmsScanResult {
        if (!hasReadSmsPermission(context)) {
            return SmsScanResult(0, emptyList())
        }

        val nowMs = System.currentTimeMillis()
        val cutoffMs = range.daysBack?.let { days ->
            nowMs - days.toLong() * 86_400_000L
        }

        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )

        val selection = if (cutoffMs != null) "${Telephony.Sms.DATE} >= ?" else null
        val selectionArgs = if (cutoffMs != null) arrayOf(cutoffMs.toString()) else null
        val sortOrder = "${Telephony.Sms.DATE} DESC"

        val results = mutableListOf<DetectedTransaction>()
        val seenHashes = HashSet<String>()
        var scannedCount = 0

        try {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val addressIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)

                while (cursor.moveToNext() && scannedCount < maxMessages) {
                    scannedCount++
                    val sender = if (addressIdx >= 0) cursor.getString(addressIdx).orEmpty() else ""
                    val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else ""
                    val dateMs = if (dateIdx >= 0) cursor.getLong(dateIdx) else nowMs
                    if (body.isBlank()) continue

                    val dateKey = DateUtils.dateKeyFromLocalMillis(dateMs)
                    val parsed = BankMessageParser.parse(
                        rawText = body,
                        titleHint = sender,
                        packageName = sender,
                        dateKey = dateKey
                    ) ?: continue

                    if (seenHashes.add(parsed.signatureHash)) {
                        results.add(parsed.copy(createdAt = dateMs))
                    }
                }
            }
        } catch (_: SecurityException) {
            return SmsScanResult(scannedCount, emptyList())
        } catch (_: Exception) {
            return SmsScanResult(scannedCount, results)
        }

        return SmsScanResult(
            scannedMessagesCount = scannedCount,
            foundTransactions = results
        )
    }
}
