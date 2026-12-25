package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.DetectedTransaction
import com.example.data.model.DetectedTransactionType
import com.example.service.BankNotificationListenerService
import com.example.service.HistoricalSmsScanner
import com.example.service.SmsScanRange
import com.example.ui.theme.MasroufiThemeExtras
import com.example.util.CurrencyFormatter
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankImportSheet(
    initialSharedText: String,
    currencySymbol: String,
    autoAddEnabled: Boolean,
    isScanningSms: Boolean,
    detectedTransactions: List<DetectedTransaction>,
    onToggleAutoAdd: (Boolean) -> Unit,
    onScanOldSms: (SmsScanRange) -> Unit,
    onParsePreview: (String) -> DetectedTransaction?,
    onAddParsed: (DetectedTransaction) -> Unit,
    onApproveDetected: (DetectedTransaction) -> Unit,
    onApproveAllPending: () -> Unit,
    onDismissDetected: (DetectedTransaction) -> Unit,
    onClearHandled: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val semantic = MasroufiThemeExtras.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var notificationEnabled by remember {
        mutableStateOf(BankNotificationListenerService.isNotificationAccessEnabled(context))
    }
    var hasSmsPermission by remember {
        mutableStateOf(HistoricalSmsScanner.hasReadSmsPermission(context))
    }
    var smsPermissionDenied by remember { mutableStateOf(false) }
    var selectedScanRange by remember { mutableStateOf(SmsScanRange.LAST_90_DAYS) }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasSmsPermission = granted
        if (granted) {
            smsPermissionDenied = false
            onScanOldSms(selectedScanRange)
        } else {
            smsPermissionDenied = true
        }
    }

    // Refresh permission statuses when user returns from Android Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationEnabled = BankNotificationListenerService.isNotificationAccessEnabled(context)
                hasSmsPermission = HistoricalSmsScanner.hasReadSmsPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var messageText by remember(initialSharedText) { mutableStateOf(initialSharedText) }
    val preview = remember(messageText) {
        if (messageText.isBlank()) null else onParsePreview(messageText)
    }

    val pendingList = detectedTransactions.filter { !it.isHandled }
    val handledList = detectedTransactions.filter { it.isHandled }.take(6)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column {
                    Text(
                        text = "رسائل البنوك وإنستا باي",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "الأهلي، بنك مصر، CIB، QNB، إنستا باي، فودافون كاش وغيرها",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.mutedText
                    )
                }
            }

            // Notification Access Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = if (notificationEnabled) semantic.incomeContainer.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(
                    1.dp,
                    if (notificationEnabled) semantic.income.copy(alpha = 0.4f) else semantic.cardBorder
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (notificationEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                            contentDescription = null,
                            tint = if (notificationEnabled) semantic.income else semantic.mutedText
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (notificationEnabled) "القراءة التلقائية مفعّلة" else "القراءة التلقائية غير مفعّلة",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = if (notificationEnabled)
                                    "يتم التقاط إشعارات البنوك وإنستا باي ورسائل SMS تلقائيًا."
                                else
                                    "فعّل إذن الوصول للإشعارات لالتقاط المعاملات تلقائيًا عند وصولها.",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.mutedText
                            )
                        }
                    }

                    if (!notificationEnabled) {
                        Button(
                            onClick = { openNotificationAccessSettings(context) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("enable_notification_access_button")
                        ) {
                            Text("تفعيل قراءة الإشعارات")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("إضافة المصاريف تلقائيًا", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "عند إيقافها ستظهر المعاملات هنا للمراجعة قبل الإضافة",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.mutedText
                                )
                            }
                            Switch(
                                checked = autoAddEnabled,
                                onCheckedChange = onToggleAutoAdd,
                                modifier = Modifier.testTag("auto_add_bank_switch")
                            )
                        }
                    }
                }
            }

            // Privacy Note
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "خصوصيتك أولًا: يتم تحليل الرسائل محليًا على جهازك فقط ولا تغادر هاتفك أبدًا، كما يتم تجاهل رسائل OTP وأكواد التحقق تلقائيًا.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Historical Old SMS Scanner Card
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, semantic.cardBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "فحص رسائل SMS القديمة",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "استرجع معاملات البنوك وإنستا باي المحفوظة في صندوق الرسائل",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.mutedText
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SmsScanRange.entries.forEach { range ->
                            FilterChip(
                                selected = selectedScanRange == range,
                                onClick = { selectedScanRange = range },
                                label = { Text(range.labelAr) },
                                modifier = Modifier.testTag("sms_range_${range.name.lowercase()}")
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (HistoricalSmsScanner.hasReadSmsPermission(context)) {
                                hasSmsPermission = true
                                smsPermissionDenied = false
                                onScanOldSms(selectedScanRange)
                            } else {
                                smsPermissionLauncher.launch(Manifest.permission.READ_SMS)
                            }
                        },
                        enabled = !isScanningSms,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("scan_old_sms_button")
                    ) {
                        if (isScanningSms) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("جارٍ فحص الرسائل القديمة...")
                        } else {
                            Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (hasSmsPermission) "فحص رسائل ${selectedScanRange.labelAr}"
                                else "السماح وفحص الرسائل القديمة"
                            )
                        }
                    }

                    if (smsPermissionDenied) {
                        Text(
                            text = "تم رفض إذن قراءة الرسائل. يمكنك منحه لاحقًا أو استخدام لصق/مشاركة الرسالة بالأسفل.",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.warning
                        )
                    }
                }
            }

            HorizontalDivider()

            // Manual Paste / Quick Parse Section
            Text(
                text = "لصق رسالة بنك أو إنستا باي",
                style = MaterialTheme.typography.titleMedium
            )

            OutlinedTextField(
                value = messageText,
                onValueChange = { messageText = it },
                label = { Text("نص الرسالة أو الإشعار") },
                placeholder = { Text("مثال: تم خصم مبلغ 350.00 ج.م من بطاقتك لدى كارفور...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bank_message_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val pasted = clipboardManager.getText()?.text.orEmpty()
                        if (pasted.isNotBlank()) messageText = pasted
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("paste_clipboard_button")
                ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("لصق من الحافظة")
                }
                OutlinedButton(
                    onClick = {
                        messageText = "تم خصم مبلغ 450.00 EGP عبر إنستا باي إلى سوبرماركت كازيون. الرصيد المتاح 5,200 EGP"
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("try_sample_sms_button")
                ) {
                    Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تجربة مثال")
                }
            }

            // Live Parsed Preview
            if (messageText.isNotBlank()) {
                if (preview != null) {
                    val isExpense = preview.type == DetectedTransactionType.EXPENSE
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isExpense) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                        else semantic.incomeContainer.copy(alpha = 0.6f),
                        border = BorderStroke(
                            1.dp,
                            if (isExpense) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            else semantic.income.copy(alpha = 0.35f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "تم التعرف على المعاملة",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isExpense) MaterialTheme.colorScheme.primary else semantic.income
                                )
                                SmallInfoChip(
                                    label = preview.sourceName,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preview.title,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (isExpense)
                                            "${preview.suggestedCategory.labelAr} • ${preview.suggestedPaymentMethod.labelAr}"
                                        else
                                            "سيُضاف إلى دخل ${DateUtils.formatMonthYear(DateUtils.yearMonthOfDate(preview.dateKey))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.mutedText
                                    )
                                }
                                Text(
                                    text = CurrencyFormatter.formatAmount(preview.amount, currencySymbol),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isExpense) MaterialTheme.colorScheme.onSurface else semantic.income
                                )
                            }
                            Button(
                                onClick = {
                                    onAddParsed(preview)
                                    messageText = ""
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isExpense) MaterialTheme.colorScheme.primary else semantic.income
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("confirm_add_parsed_button")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isExpense) "إضافة كمصروف" else "إضافة كدخل شهري")
                            }
                        }
                    }
                } else {
                    Text(
                        text = "لم نتمكن من استخراج معاملة مالية واضحة من النص. تأكد أن الرسالة تحتوي على اسم بنك أو إنستا باي ومبلغ بالجنيه المصري.",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.warning
                    )
                }
            }

            // Pending Inbox
            if (pendingList.isNotEmpty()) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "معاملات بانتظار المراجعة (${pendingList.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (pendingList.size > 1) {
                        TextButton(
                            onClick = onApproveAllPending,
                            modifier = Modifier.testTag("approve_all_pending_button")
                        ) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("إضافة الكل")
                        }
                    }
                }
                pendingList.forEach { tx ->
                    DetectedTxRow(
                        tx = tx,
                        currencySymbol = currencySymbol,
                        onApprove = { onApproveDetected(tx) },
                        onDismiss = { onDismissDetected(tx) }
                    )
                }
            }

            // Recent Auto-Added Log
            if (handledList.isNotEmpty()) {
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "آخر المعاملات المستوردة",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = onClearHandled) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("مسح السجل")
                    }
                }
                handledList.forEach { tx ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${tx.sourceName} • ${DateUtils.formatDateArabic(tx.dateKey)}" +
                                        if (tx.isAutoAdded) " • تلقائي" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semantic.mutedText
                                )
                            }
                            Text(
                                text = CurrencyFormatter.formatAmount(tx.amount, currencySymbol),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetectedTxRow(
    tx: DetectedTransaction,
    currencySymbol: String,
    onApprove: () -> Unit,
    onDismiss: () -> Unit
) {
    val semantic = MasroufiThemeExtras.colors
    val isExpense = tx.type == DetectedTransactionType.EXPENSE
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (isExpense) MaterialTheme.colorScheme.primaryContainer else semantic.incomeContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalance,
                    contentDescription = null,
                    tint = if (isExpense) MaterialTheme.colorScheme.primary else semantic.income,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(tx.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${tx.sourceName} • ${CurrencyFormatter.formatAmount(tx.amount, currencySymbol)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.mutedText
                )
            }
            Button(
                onClick = onApprove,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(38.dp)
            ) {
                Text("إضافة", style = MaterialTheme.typography.labelSmall)
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "تجاهل",
                    tint = semantic.mutedText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private fun openNotificationAccessSettings(context: Context) {
    val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        // Fallback silently on devices missing this activity
    }
}
