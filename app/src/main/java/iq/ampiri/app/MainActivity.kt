package iq.ampiri.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import iq.ampiri.app.data.AmpiriDatabase
import iq.ampiri.app.model.ExpenseCategory
import iq.ampiri.app.model.FaultStatus
import iq.ampiri.app.model.MonthStats
import iq.ampiri.app.model.PaymentRecord
import iq.ampiri.app.model.PaymentStatus
import iq.ampiri.app.model.Subscriber
import iq.ampiri.app.model.SubscriberMonthSummary
import iq.ampiri.app.model.YearMonthKey
import iq.ampiri.app.ui.screens.AddExpenseDialog
import iq.ampiri.app.ui.screens.AddFaultDialog
import iq.ampiri.app.ui.screens.FaultsExpensesScreen
import iq.ampiri.app.ui.screens.HomeScreen
import iq.ampiri.app.ui.screens.LoginScreen
import iq.ampiri.app.ui.screens.PaymentScreen
import iq.ampiri.app.ui.screens.ReportsScreen
import iq.ampiri.app.ui.screens.SettingsDialog
import iq.ampiri.app.ui.screens.SubscriberEditorDialog
import iq.ampiri.app.ui.screens.SubscribersScreen
import iq.ampiri.app.ui.theme.AmpiriColors
import iq.ampiri.app.ui.theme.AmpiriTheme
import kotlinx.coroutines.launch

private enum class AmpiriRoute(val labelAr: String, val icon: ImageVector) {
    HOME("الرئيسية", Icons.Default.Home),
    SUBSCRIBERS("المشتركون", Icons.Default.People),
    PAYMENT("دفعة", Icons.Default.Payments),
    FAULTS("الأعطال", Icons.Default.Build),
    REPORTS("التقارير", Icons.Default.BarChart)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#0B1D3A")),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#0B1D3A"))
        )
        val db = AmpiriDatabase(applicationContext)
        setContent {
            AmpiriTheme {
                // Force full Arabic RTL direction regardless of device locale
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AmpiriApp(db = db)
                }
            }
        }
    }
}

@Composable
private fun AmpiriApp(db: AmpiriDatabase) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var settings by remember { mutableStateOf(db.getSettings()) }
    var unlocked by remember { mutableStateOf(false) }
    var currentRoute by remember { mutableStateOf(AmpiriRoute.HOME) }
    var selectedMonth by remember { mutableStateOf(YearMonthKey.current()) }

    // Reactive trigger counter after any local SQLite write
    var refreshTick by remember { mutableIntStateOf(0) }
    fun refresh() { refreshTick++ }

    fun notify(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    val subscribers = remember(refreshTick) { db.getAllSubscribers() }
    val monthPayments = remember(refreshTick, selectedMonth) { db.getPaymentsForMonth(selectedMonth.storageKey()) }
    val monthExpenses = remember(refreshTick, selectedMonth) { db.getExpensesForMonth(selectedMonth.storageKey()) }
    val allFaults = remember(refreshTick) { db.getAllFaults() }
    val unsyncedCount = remember(refreshTick) { db.getUnsyncedCount() }

    val summaries = remember(subscribers, monthPayments, settings) {
        val paidMap = monthPayments.groupBy { it.subscriberId }.mapValues { (_, list) -> list.sumOf { it.amountPaid } }
        subscribers.map { sub ->
            val expected = sub.expectedAmount(settings)
            val paid = paidMap[sub.id] ?: 0L
            val remaining = (expected - paid).coerceAtLeast(0L)
            val status = when {
                paid >= expected && expected > 0L -> PaymentStatus.PAID
                paid > 0L -> PaymentStatus.PARTIAL
                else -> PaymentStatus.UNPAID
            }
            SubscriberMonthSummary(sub, expected, paid, remaining, status)
        }.sortedBy {
            when (it.status) {
                PaymentStatus.UNPAID -> 0
                PaymentStatus.PARTIAL -> 1
                PaymentStatus.PAID -> 2
            }
        }
    }

    val stats = remember(selectedMonth, summaries, monthPayments, monthExpenses, allFaults) {
        val expectedTotal = summaries.sumOf { it.expectedAmount }
        val collectedTotal = monthPayments.sumOf { it.amountPaid }
        val remainingTotal = summaries.sumOf { it.remainingAmount }
        val expensesTotal = monthExpenses.sumOf { it.amount }
        val netProfit = collectedTotal - expensesTotal
        val expByCat = ExpenseCategory.entries.associateWith { cat ->
            monthExpenses.filter { it.category == cat }.sumOf { it.amount }
        }
        val ratio = if (expectedTotal > 0L) (collectedTotal.toFloat() / expectedTotal.toFloat()).coerceIn(0f, 1f) else 0f
        MonthStats(
            monthKey = selectedMonth,
            activeSubscribers = subscribers.size,
            totalAmps = subscribers.sumOf { it.amps },
            expectedTotal = expectedTotal,
            collectedTotal = collectedTotal,
            remainingTotal = remainingTotal,
            expensesTotal = expensesTotal,
            netProfit = netProfit,
            paidCount = summaries.count { it.status == PaymentStatus.PAID },
            partialCount = summaries.count { it.status == PaymentStatus.PARTIAL },
            unpaidCount = summaries.count { it.status == PaymentStatus.UNPAID },
            openFaultsCount = allFaults.count { it.status != FaultStatus.RESOLVED },
            collectionRatio = ratio,
            expensesByCategory = expByCat
        )
    }

    // Navigation & Modal states
    var subscriberFilter by remember { mutableStateOf<PaymentStatus?>(null) }
    var preselectedPaySubId by remember { mutableStateOf<Long?>(null) }
    var faultsInitialTab by remember { mutableIntStateOf(0) }

    var showSubscriberDialog by remember { mutableStateOf(false) }
    var editingSubscriber by remember { mutableStateOf<Subscriber?>(null) }
    var showFaultDialog by remember { mutableStateOf(false) }
    var showExpenseDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    if (!unlocked) {
        LoginScreen(
            settings = settings,
            onCompleteSetup = { name, phone, pin ->
                val updated = settings.copy(
                    generatorName = name,
                    ownerPhone = phone,
                    pinCode = pin,
                    setupCompleted = true
                )
                db.saveSettings(updated)
                settings = updated
                unlocked = true
                notify("أهلاً بك في أمبيري! بياناتك محفوظة محلياً")
            },
            onUnlockSuccess = { unlocked = true }
        )
        return
    }

    // Modals
    if (showSubscriberDialog) {
        SubscriberEditorDialog(
            settings = settings,
            existing = editingSubscriber,
            onSave = { sub ->
                db.upsertSubscriber(sub)
                showSubscriberDialog = false
                editingSubscriber = null
                refresh()
                notify(if (sub.id == 0L) "تمت إضافة المشترك بنجاح" else "تم تحديث بيانات المشترك")
            },
            onDelete = { id ->
                db.deleteSubscriber(id)
                showSubscriberDialog = false
                editingSubscriber = null
                refresh()
                notify("تم حذف المشترك")
            },
            onDismiss = {
                showSubscriberDialog = false
                editingSubscriber = null
            }
        )
    }

    if (showFaultDialog) {
        AddFaultDialog(
            subscribers = subscribers,
            onSave = { fault ->
                db.addFault(fault)
                showFaultDialog = false
                refresh()
                notify("تم تسجيل العطل")
            },
            onDismiss = { showFaultDialog = false }
        )
    }

    if (showExpenseDialog) {
        AddExpenseDialog(
            settings = settings,
            monthKey = selectedMonth,
            onSave = { exp ->
                db.addExpense(exp)
                showExpenseDialog = false
                refresh()
                notify("تم تسجيل المصروف")
            },
            onDismiss = { showExpenseDialog = false }
        )
    }

    if (showSettingsDialog) {
        SettingsDialog(
            settings = settings,
            unsyncedCount = unsyncedCount,
            onSaveSettings = { updated ->
                db.saveSettings(updated)
                settings = updated
                refresh()
                notify("تم حفظ الإعدادات")
            },
            onResetDemoData = {
                db.resetToDemoData()
                refresh()
                notify("تم تحميل البيانات التجريبية")
            },
            onClearAllData = {
                db.clearAllBusinessData()
                refresh()
                notify("تم مسح جميع البيانات")
            },
            onDismiss = { showSettingsDialog = false }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmpiriColors.NavyDark)
            .statusBarsPadding()
    ) {
    Scaffold(
        containerColor = AmpiriColors.BgCanvas,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(
                containerColor = AmpiriColors.NavyDeep,
                contentColor = Color.White,
                tonalElevation = 6.dp,
                modifier = Modifier.navigationBarsPadding()
            ) {
                AmpiriRoute.entries.forEach { route ->
                    val selected = currentRoute == route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            if (route != AmpiriRoute.PAYMENT) preselectedPaySubId = null
                            currentRoute = route
                        },
                        icon = {
                            Icon(
                                imageVector = route.icon,
                                contentDescription = route.labelAr,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        label = {
                            Text(
                                text = route.labelAr,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AmpiriColors.NavyDeep,
                            selectedTextColor = AmpiriColors.ElectricYellow,
                            indicatorColor = AmpiriColors.ElectricYellow,
                            unselectedIconColor = AmpiriColors.TextOnNavyMuted,
                            unselectedTextColor = AmpiriColors.TextOnNavyMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (currentRoute) {
                AmpiriRoute.HOME -> HomeScreen(
                    settings = settings,
                    monthKey = selectedMonth,
                    stats = stats,
                    recentPayments = monthPayments,
                    openFaults = allFaults.filter { it.status != FaultStatus.RESOLVED },
                    unsyncedCount = unsyncedCount,
                    onPreviousMonth = { selectedMonth = selectedMonth.previous() },
                    onNextMonth = { selectedMonth = selectedMonth.next() },
                    onOpenSettings = { showSettingsDialog = true },
                    onLockApp = { unlocked = false },
                    onFilterSubscribers = { status ->
                        subscriberFilter = status
                        currentRoute = AmpiriRoute.SUBSCRIBERS
                    },
                    onQuickRecordPayment = {
                        preselectedPaySubId = null
                        currentRoute = AmpiriRoute.PAYMENT
                    },
                    onQuickAddSubscriber = {
                        editingSubscriber = null
                        showSubscriberDialog = true
                    },
                    onQuickAddExpense = {
                        faultsInitialTab = 1
                        currentRoute = AmpiriRoute.FAULTS
                        showExpenseDialog = true
                    },
                    onQuickAddFault = {
                        faultsInitialTab = 0
                        currentRoute = AmpiriRoute.FAULTS
                        showFaultDialog = true
                    },
                    onOpenPaymentsTab = {
                        preselectedPaySubId = null
                        currentRoute = AmpiriRoute.PAYMENT
                    },
                    onOpenFaultsTab = {
                        faultsInitialTab = 0
                        currentRoute = AmpiriRoute.FAULTS
                    }
                )

                AmpiriRoute.SUBSCRIBERS -> SubscribersScreen(
                    settings = settings,
                    monthKey = selectedMonth,
                    summaries = summaries,
                    monthPayments = monthPayments,
                    selectedFilter = subscriberFilter,
                    onFilterChange = { subscriberFilter = it },
                    onAddSubscriberClick = {
                        editingSubscriber = null
                        showSubscriberDialog = true
                    },
                    onEditSubscriber = { sub ->
                        editingSubscriber = sub
                        showSubscriberDialog = true
                    },
                    onRecordPaymentFor = { sub ->
                        preselectedPaySubId = sub.id
                        currentRoute = AmpiriRoute.PAYMENT
                    }
                )

                AmpiriRoute.PAYMENT -> PaymentScreen(
                    settings = settings,
                    monthKey = selectedMonth,
                    summaries = summaries,
                    monthPayments = monthPayments,
                    preselectedSubscriberId = preselectedPaySubId,
                    onPreviousMonth = { selectedMonth = selectedMonth.previous() },
                    onNextMonth = { selectedMonth = selectedMonth.next() },
                    onSavePayment = { subId, amountPaid, note ->
                        val sub = subscribers.first { it.id == subId }
                        val saved = db.addPayment(
                            PaymentRecord(
                                subscriberId = sub.id,
                                subscriberName = sub.name,
                                subscriberPhone = sub.phone,
                                monthKey = selectedMonth.storageKey(),
                                amountPaid = amountPaid,
                                expectedAmountSnapshot = sub.expectedAmount(settings),
                                ampsSnapshot = sub.amps,
                                lineTypeSnapshot = sub.lineType,
                                unitPriceSnapshot = settings.priceFor(sub.lineType),
                                note = note
                            )
                        )
                        refresh()
                        notify("تم حفظ الدفعة وإصدار وصل ${saved.receiptNumber}")
                        saved
                    },
                    onDeletePayment = { id ->
                        db.deletePayment(id)
                        refresh()
                        notify("تم حذف الدفعة")
                    },
                    onAddSubscriberClick = {
                        editingSubscriber = null
                        showSubscriberDialog = true
                    }
                )

                AmpiriRoute.FAULTS -> FaultsExpensesScreen(
                    settings = settings,
                    monthKey = selectedMonth,
                    faults = allFaults,
                    expenses = monthExpenses,
                    subscribers = subscribers,
                    initialTab = faultsInitialTab,
                    onPreviousMonth = { selectedMonth = selectedMonth.previous() },
                    onNextMonth = { selectedMonth = selectedMonth.next() },
                    onAddFaultClick = { showFaultDialog = true },
                    onAddExpenseClick = { showExpenseDialog = true },
                    onUpdateFaultStatus = { id, status ->
                        db.updateFaultStatus(id, status)
                        refresh()
                        notify("تم تحديث حالة العطل إلى: ${status.labelAr}")
                    },
                    onDeleteFault = { id ->
                        db.deleteFault(id)
                        refresh()
                        notify("تم حذف العطل")
                    },
                    onDeleteExpense = { id ->
                        db.deleteExpense(id)
                        refresh()
                        notify("تم حذف المصروف")
                    }
                )

                AmpiriRoute.REPORTS -> ReportsScreen(
                    settings = settings,
                    monthKey = selectedMonth,
                    stats = stats,
                    summaries = summaries,
                    onPreviousMonth = { selectedMonth = selectedMonth.previous() },
                    onNextMonth = { selectedMonth = selectedMonth.next() }
                )
            }
        }
    }
    }
}
