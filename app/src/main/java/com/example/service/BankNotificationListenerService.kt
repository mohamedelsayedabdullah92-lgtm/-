package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.local.MasroufiDatabase
import com.example.data.local.PreferencesStorage
import com.example.data.local.toEntity
import com.example.data.model.DetectedTransactionType
import com.example.data.model.Expense
import com.example.data.model.SyncStatus
import com.example.util.BankMessageParser
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Listens locally on-device for incoming bank, InstaPay, and SMS app notifications
 * ONLY after the user explicitly enables Notification Access in Android Settings.
 * All parsing happens 100% locally — no message content ever leaves the device.
 */
class BankNotificationListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val statusBarNotification = sbn ?: return
        val pkg = statusBarNotification.packageName ?: return
        if (pkg == packageName) return

        val extras = statusBarNotification.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val body = if (bigText.length > text.length) bigText else text
        if (body.isBlank() && title.isBlank()) return

        val parsed = BankMessageParser.parse(
            rawText = body,
            titleHint = title,
            packageName = pkg,
            dateKey = DateUtils.todayKey()
        ) ?: return

        scope.launch {
            val db = MasroufiDatabase.getInstance(applicationContext)
            val detectedDao = db.detectedTransactionDao()
            if (detectedDao.countBySignature(parsed.signatureHash) > 0) return@launch

            val autoAdd = PreferencesStorage(applicationContext).autoAddBankTransactions.first()
            val shouldAutoAddExpense = autoAdd && parsed.type == DetectedTransactionType.EXPENSE

            if (shouldAutoAddExpense) {
                val now = System.currentTimeMillis()
                db.expenseDao().insert(
                    Expense(
                        title = parsed.title,
                        amount = parsed.amount,
                        category = parsed.suggestedCategory,
                        dateKey = parsed.dateKey,
                        paymentMethod = parsed.suggestedPaymentMethod,
                        notes = "أُضيف تلقائيًا من ${parsed.sourceName}",
                        isRecurring = false,
                        recurringActive = false,
                        createdAt = now,
                        updatedAt = now,
                        syncStatus = SyncStatus.LOCAL_ONLY
                    ).toEntity()
                )
            }

            detectedDao.insert(
                parsed.copy(
                    isHandled = shouldAutoAddExpense,
                    isAutoAdded = shouldAutoAddExpense
                ).toEntity()
            )
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    companion object {
        fun isNotificationAccessEnabled(context: Context): Boolean {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners"
            ) ?: return false
            val componentName = ComponentName(context, BankNotificationListenerService::class.java)
            return enabledListeners.contains(componentName.flattenToString()) ||
                enabledListeners.contains(context.packageName)
        }
    }
}
