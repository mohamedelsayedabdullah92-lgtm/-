package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppDestination
import com.example.data.model.Expense
import com.example.data.model.Installment
import com.example.data.model.InstallmentPayment
import com.example.data.model.ThemeModeOption
import com.example.di.AppContainer
import com.example.ui.MasroufiViewModel
import com.example.ui.components.BankImportSheet
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EditIncomeDialog
import com.example.ui.components.ExpenseFormSheet
import com.example.ui.components.InstallmentFormSheet
import com.example.ui.components.QuickAddChooserSheet
import com.example.ui.components.RecordPaymentDialog
import com.example.ui.components.SettingsSheet
import com.example.ui.components.TopBrandBar
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InstallmentsScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.theme.MasroufiTheme
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    private var incomingSharedText = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        incomingSharedText.value = extractSharedText(intent)
        val container = AppContainer(applicationContext)
        setContent {
            val viewModel: MasroufiViewModel = viewModel(
                factory = MasroufiViewModel.Factory(container)
            )
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDark = when (uiState.themeMode) {
                ThemeModeOption.LIGHT -> false
                ThemeModeOption.DARK -> true
                ThemeModeOption.SYSTEM -> systemDark
            }
            MasroufiTheme(darkTheme = isDark) {
                MasroufiApp(
                    viewModel = viewModel,
                    isDarkTheme = isDark,
                    sharedText = incomingSharedText.value,
                    onConsumeSharedText = { incomingSharedText.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedText(intent)?.let { incomingSharedText.value = it }
    }

    private fun extractSharedText(intent: Intent?): String? {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            return intent.getStringExtra(Intent.EXTRA_TEXT)?.takeIf { it.isNotBlank() }
        }
        return null
    }
}

private data class NavItemSpec(
    val destination: AppDestination,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavItemSpec(AppDestination.HOME, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavItemSpec(AppDestination.EXPENSES, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, "nav_expenses"),
    NavItemSpec(AppDestination.INSTALLMENTS, Icons.Rounded.EventRepeat, Icons.Outlined.EventRepeat, "nav_installments"),
    NavItemSpec(AppDestination.REPORTS, Icons.Rounded.Assessment, Icons.Outlined.Assessment, "nav_reports")
)

@Composable
private fun MasroufiApp(
    viewModel: MasroufiViewModel,
    isDarkTheme: Boolean,
    sharedText: String?,
    onConsumeSharedText: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = uiState.currentDestination != AppDestination.HOME) {
        viewModel.navigateTo(AppDestination.HOME)
    }

    var showQuickAddChooser by remember { mutableStateOf(false) }
    var showExpenseForm by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var showInstallmentForm by remember { mutableStateOf(false) }
    var showEditIncome by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showBankImport by remember { mutableStateOf(false) }
    var bankImportPrefill by remember { mutableStateOf("") }

    // Automatically open Bank Import Sheet when user shares a bank/InstaPay SMS to مصروفي
    LaunchedEffect(sharedText) {
        if (!sharedText.isNullOrBlank()) {
            bankImportPrefill = sharedText
            showBankImport = true
            onConsumeSharedText()
        }
    }

    var pendingDeleteExpense by remember { mutableStateOf<Expense?>(null) }
    var pendingDeleteInstallment by remember { mutableStateOf<Installment?>(null) }
    var pendingDeleteExamples by remember { mutableStateOf(false) }
    var pendingPaymentRecord by remember { mutableStateOf<Pair<String, InstallmentPayment>?>(null) }

    val csvCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val csv = viewModel.generateCsvReport()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csv.toByteArray(Charsets.UTF_8))
                        }
                    }
                    viewModel.showMessage("تم حفظ ملف CSV بنجاح")
                } catch (_: Exception) {
                    viewModel.showMessage("تعذّر حفظ ملف CSV")
                }
            }
        }
    }

    fun shareCsv() {
        scope.launch {
            try {
                val csv = viewModel.generateCsvReport()
                val uri = withContext(Dispatchers.IO) {
                    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                    val file = File(dir, "masroufi_${DateUtils.todayKey()}.csv")
                    file.writeText(csv, Charsets.UTF_8)
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "تقرير مصروفي")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "مشاركة ملف CSV"))
            } catch (_: Exception) {
                viewModel.showMessage("تعذّرت مشاركة ملف CSV")
            }
        }
    }

    fun defaultDateForSelectedMonth(): Int {
        val today = DateUtils.todayKey()
        return if (DateUtils.yearMonthOfDate(today) == uiState.selectedYearMonth) {
            today
        } else {
            DateUtils.makeDateKey(
                DateUtils.yearOfYm(uiState.selectedYearMonth),
                DateUtils.monthOfYm(uiState.selectedYearMonth),
                1
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    navItems.forEach { spec ->
                        val selected = uiState.currentDestination == spec.destination
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.navigateTo(spec.destination) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                                    contentDescription = spec.destination.labelAr
                                )
                            },
                            label = { Text(spec.destination.labelAr) },
                            modifier = Modifier.testTag(spec.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    )
                },
                topBar = {
                    TopBrandBar(
                        yearMonth = uiState.selectedYearMonth,
                        isDarkTheme = isDarkTheme,
                        pendingBankCount = uiState.pendingDetectedCount,
                        onOpenBankImport = {
                            bankImportPrefill = ""
                            showBankImport = true
                        },
                        onToggleTheme = { viewModel.toggleQuickThemeMode(isDarkTheme) },
                        onPrevMonth = { viewModel.changeMonth(-1) },
                        onNextMonth = { viewModel.changeMonth(1) },
                        onOpenSettings = { showSettings = true },
                        modifier = Modifier.statusBarsPadding()
                    )
                },
                floatingActionButton = {
                    if (uiState.currentDestination != AppDestination.REPORTS) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                when (uiState.currentDestination) {
                                    AppDestination.EXPENSES -> {
                                        editingExpense = null
                                        showExpenseForm = true
                                    }
                                    AppDestination.INSTALLMENTS -> showInstallmentForm = true
                                    else -> showQuickAddChooser = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "إضافة"
                                )
                            },
                            text = {
                                Text(
                                    when (uiState.currentDestination) {
                                        AppDestination.EXPENSES -> "إضافة مصروف"
                                        AppDestination.INSTALLMENTS -> "إضافة قسط"
                                        else -> "إضافة"
                                    }
                                )
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("main_fab")
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 2.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navItems.forEach { spec ->
                                val selected = uiState.currentDestination == spec.destination
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(spec.destination) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                                            contentDescription = spec.destination.labelAr
                                        )
                                    },
                                    label = { Text(spec.destination.labelAr) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag(spec.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (uiState.currentDestination) {
                            AppDestination.HOME -> HomeScreen(
                                uiState = uiState,
                                onEditIncome = { showEditIncome = true },
                                onQuickAdd = { showQuickAddChooser = true },
                                onNavigate = { viewModel.navigateTo(it) },
                                onRecordPayment = { upcoming ->
                                    pendingPaymentRecord = upcoming.installmentTitle to upcoming.payment
                                },
                                onOpenBankImport = {
                                    bankImportPrefill = ""
                                    showBankImport = true
                                },
                                onLoadExamples = { viewModel.loadOptionalExamples() },
                                onRemoveExamples = { pendingDeleteExamples = true }
                            )

                            AppDestination.EXPENSES -> ExpensesScreen(
                                uiState = uiState,
                                onSearchChange = viewModel::updateSearchQuery,
                                onCategoryFilterChange = viewModel::updateCategoryFilter,
                                onAddExpense = {
                                    editingExpense = null
                                    showExpenseForm = true
                                },
                                onEditExpense = { expense ->
                                    editingExpense = expense
                                    showExpenseForm = true
                                },
                                onDeleteExpense = { pendingDeleteExpense = it },
                                onToggleRecurring = viewModel::toggleExpenseRecurring,
                                onLoadExamples = { viewModel.loadOptionalExamples() },
                                onRemoveExamples = { pendingDeleteExamples = true }
                            )

                            AppDestination.INSTALLMENTS -> InstallmentsScreen(
                                uiState = uiState,
                                onAddInstallment = { showInstallmentForm = true },
                                onDeleteInstallment = { pendingDeleteInstallment = it },
                                onRecordPayment = { title, payment ->
                                    pendingPaymentRecord = title to payment
                                },
                                onUndoPayment = viewModel::undoInstallmentPayment,
                                onLoadExamples = { viewModel.loadOptionalExamples() },
                                onRemoveExamples = { pendingDeleteExamples = true }
                            )

                            AppDestination.REPORTS -> ReportsScreen(
                                uiState = uiState,
                                onExportCsv = {
                                    csvCreateLauncher.launch("masroufi_${DateUtils.todayKey()}.csv")
                                },
                                onShareCsv = { shareCsv() },
                                onQuickAdd = { showQuickAddChooser = true },
                                onLoadExamples = { viewModel.loadOptionalExamples() }
                            )
                        }
                    }
                }
            }
        }
    }

    // Sheets & Dialogs
    if (showQuickAddChooser) {
        QuickAddChooserSheet(
            onAddExpense = {
                showQuickAddChooser = false
                editingExpense = null
                showExpenseForm = true
            },
            onAddInstallment = {
                showQuickAddChooser = false
                showInstallmentForm = true
            },
            onImportBankMessage = {
                showQuickAddChooser = false
                bankImportPrefill = ""
                showBankImport = true
            },
            onDismiss = { showQuickAddChooser = false }
        )
    }

    if (showBankImport) {
        val isScanningSms by viewModel.isScanningSms.collectAsStateWithLifecycle()
        BankImportSheet(
            initialSharedText = bankImportPrefill,
            currencySymbol = uiState.currency.symbolAr,
            autoAddEnabled = uiState.autoAddBankTransactions,
            isScanningSms = isScanningSms,
            detectedTransactions = uiState.detectedTransactions,
            onToggleAutoAdd = viewModel::setAutoAddBankTransactions,
            onScanOldSms = { range -> viewModel.scanOldBankSms(context, range) },
            onParsePreview = viewModel::parseMessagePreview,
            onAddParsed = viewModel::addParsedBankTransaction,
            onApproveDetected = viewModel::approveDetectedTransaction,
            onApproveAllPending = viewModel::approveAllPendingDetected,
            onDismissDetected = viewModel::dismissDetectedTransaction,
            onClearHandled = viewModel::clearHandledDetectedTransactions,
            onDismiss = {
                showBankImport = false
                bankImportPrefill = ""
            }
        )
    }

    if (showExpenseForm) {
        ExpenseFormSheet(
            initialExpense = editingExpense,
            defaultDateKey = defaultDateForSelectedMonth(),
            currencySymbol = uiState.currency.symbolAr,
            onSave = { title, amount, category, dateKey, paymentMethod, notes, isRecurring ->
                viewModel.saveExpense(
                    existing = editingExpense,
                    title = title,
                    amount = amount,
                    category = category,
                    dateKey = dateKey,
                    paymentMethod = paymentMethod,
                    notes = notes,
                    isRecurring = isRecurring
                )
                showExpenseForm = false
                editingExpense = null
            },
            onDismiss = {
                showExpenseForm = false
                editingExpense = null
            }
        )
    }

    if (showInstallmentForm) {
        InstallmentFormSheet(
            defaultDateKey = defaultDateForSelectedMonth(),
            currencySymbol = uiState.currency.symbolAr,
            onSave = { title, totalAmount, installmentAmount, totalCount, firstDueDateKey, frequency, notes ->
                viewModel.saveInstallment(
                    title = title,
                    totalAmount = totalAmount,
                    installmentAmount = installmentAmount,
                    totalCount = totalCount,
                    firstDueDateKey = firstDueDateKey,
                    frequency = frequency,
                    notes = notes
                )
                showInstallmentForm = false
            },
            onDismiss = { showInstallmentForm = false }
        )
    }

    if (showEditIncome) {
        EditIncomeDialog(
            yearMonth = uiState.selectedYearMonth,
            currentAmount = uiState.selectedMonthIncome,
            currencySymbol = uiState.currency.symbolAr,
            onSave = { amount ->
                viewModel.saveMonthlyIncome(amount)
                showEditIncome = false
            },
            onDismiss = { showEditIncome = false }
        )
    }

    if (showSettings) {
        SettingsSheet(
            currentCurrency = uiState.currency,
            currentThemeMode = uiState.themeMode,
            developerProfile = uiState.developerProfile,
            pendingBankCount = uiState.pendingDetectedCount,
            storageStatusLabel = uiState.storageStatusLabel,
            hasExamples = uiState.hasAnyExampleData,
            onSelectCurrency = viewModel::setCurrency,
            onSelectThemeMode = viewModel::setThemeMode,
            onSaveDeveloperProfile = viewModel::saveDeveloperProfile,
            onOpenBankImport = {
                bankImportPrefill = ""
                showBankImport = true
            },
            onLoadExamples = { viewModel.loadOptionalExamples() },
            onRequestRemoveExamples = { pendingDeleteExamples = true },
            onShowMessage = viewModel::showMessage,
            onDismiss = { showSettings = false }
        )
    }

    pendingPaymentRecord?.let { (title, payment) ->
        RecordPaymentDialog(
            installmentTitle = title,
            payment = payment,
            currencySymbol = uiState.currency.symbolAr,
            onConfirm = { paidDate, amount, notes ->
                viewModel.recordInstallmentPayment(payment, paidDate, amount, notes)
                pendingPaymentRecord = null
            },
            onDismiss = { pendingPaymentRecord = null }
        )
    }

    pendingDeleteExpense?.let { expense ->
        ConfirmDeleteDialog(
            title = "حذف المصروف",
            body = "هل أنت متأكد من حذف \"${expense.title}\"؟ لا يمكن التراجع عن هذا الإجراء.",
            onConfirm = {
                viewModel.deleteExpense(expense)
                pendingDeleteExpense = null
            },
            onDismiss = { pendingDeleteExpense = null }
        )
    }

    pendingDeleteInstallment?.let { inst ->
        ConfirmDeleteDialog(
            title = "حذف القسط",
            body = "سيتم حذف \"${inst.title}\" وجميع مواعيد دفعاته المسجلة. هل تريد المتابعة؟",
            onConfirm = {
                viewModel.deleteInstallment(inst)
                pendingDeleteInstallment = null
            },
            onDismiss = { pendingDeleteInstallment = null }
        )
    }

    if (pendingDeleteExamples) {
        ConfirmDeleteDialog(
            title = "حذف جميع الأمثلة",
            body = "سيتم حذف المصروفات والأقساط المضافة كأمثلة فقط، وستبقى بياناتك الحقيقية محفوظة.",
            confirmText = "حذف الأمثلة",
            onConfirm = {
                viewModel.removeAllExamples()
                pendingDeleteExamples = false
            },
            onDismiss = { pendingDeleteExamples = false }
        )
    }
}
