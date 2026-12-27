package iq.ampiri.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import iq.ampiri.app.model.AppSettings
import iq.ampiri.app.model.ExpenseCategory
import iq.ampiri.app.model.ExpenseRecord
import iq.ampiri.app.model.FaultPriority
import iq.ampiri.app.model.FaultRecord
import iq.ampiri.app.model.FaultStatus
import iq.ampiri.app.model.Formatters
import iq.ampiri.app.model.Subscriber
import iq.ampiri.app.model.YearMonthKey
import iq.ampiri.app.ui.components.BigYellowButton
import iq.ampiri.app.ui.components.ConfirmDeleteDialog
import iq.ampiri.app.ui.components.EmptyStateCard
import iq.ampiri.app.ui.components.MonthSwitcherPill
import iq.ampiri.app.ui.components.PillTag
import iq.ampiri.app.ui.theme.AmpiriColors
import iq.ampiri.app.util.ShareHelper

@Composable
fun FaultsExpensesScreen(
    settings: AppSettings,
    monthKey: YearMonthKey,
    faults: List<FaultRecord>,
    expenses: List<ExpenseRecord>,
    subscribers: List<Subscriber>,
    initialTab: Int = 0,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onAddFaultClick: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onUpdateFaultStatus: (Long, FaultStatus) -> Unit,
    onDeleteFault: (Long) -> Unit,
    onDeleteExpense: (Long) -> Unit
) {
    val context = LocalContext.current
    val cur = settings.currencyLabel
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) } // 0 = Faults, 1 = Expenses
    var faultFilter by remember { mutableStateOf<FaultStatus?>(null) }
    var faultToDelete by remember { mutableStateOf<FaultRecord?>(null) }
    var expenseToDelete by remember { mutableStateOf<ExpenseRecord?>(null) }

    val openFaultsCount = faults.count { it.status != FaultStatus.RESOLVED }
    val expensesTotal = expenses.sumOf { it.amount }

    if (faultToDelete != null) {
        ConfirmDeleteDialog(
            title = "حذف العطل",
            message = "هل تريد حذف سجل العطل «${faultToDelete!!.title}»؟",
            onConfirm = { onDeleteFault(faultToDelete!!.id); faultToDelete = null },
            onDismiss = { faultToDelete = null }
        )
    }

    if (expenseToDelete != null) {
        ConfirmDeleteDialog(
            title = "حذف المصروف",
            message = "هل تريد حذف «${expenseToDelete!!.title}» بقيمة ${Formatters.formatCurrency(expenseToDelete!!.amount, cur)}؟",
            onConfirm = { onDeleteExpense(expenseToDelete!!.id); expenseToDelete = null },
            onDismiss = { expenseToDelete = null }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmpiriColors.BgCanvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Navy Header + Segmented Tabs
            Surface(
                color = AmpiriColors.NavyDeep,
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "الأعطال والمصاريف",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = if (activeTab == 0) "$openFaultsCount أعطال قيد المتابعة" else "إجمالي الشهر: ${Formatters.formatCurrency(expensesTotal, cur)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmpiriColors.TextOnNavyMuted
                            )
                        }
                        if (activeTab == 1) {
                            MonthSwitcherPill(
                                monthKey = monthKey,
                                onPrevious = onPreviousMonth,
                                onNext = onNextMonth,
                                darkSurface = true
                            )
                        }
                    }

                    // Segmented Tab Control
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(AmpiriColors.NavyCard)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SegmentTabButton(
                            label = "الأعطال ($openFaultsCount)",
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        SegmentTabButton(
                            label = "المصاريف والكاز",
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (activeTab == 0) {
                // Fault Filters
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FaultFilterChip("الكل (${faults.size})", faultFilter == null) { faultFilter = null }
                    FaultFilterChip("مفتوح", faultFilter == FaultStatus.OPEN, AmpiriColors.StatusUnpaid) { faultFilter = FaultStatus.OPEN }
                    FaultFilterChip("قيد الإصلاح", faultFilter == FaultStatus.IN_PROGRESS, AmpiriColors.StatusPartial) { faultFilter = FaultStatus.IN_PROGRESS }
                    FaultFilterChip("تم الإصلاح", faultFilter == FaultStatus.RESOLVED, AmpiriColors.StatusPaid) { faultFilter = FaultStatus.RESOLVED }
                }

                val filteredFaults = faults.filter { faultFilter == null || it.status == faultFilter }

                if (filteredFaults.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyStateCard(
                            icon = Icons.Default.Build,
                            title = "لا توجد أعطال مسجلة",
                            message = "كل شيء يعمل بشكل ممتاز! يمكنك تسجيل أي عطل جوزة أو خط هنا لمتابعته.",
                            actionLabel = "تسجيل عطل جديد",
                            onAction = onAddFaultClick
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 2.dp, 16.dp, 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredFaults, key = { it.id }) { fault ->
                            FaultCard(
                                fault = fault,
                                onUpdateStatus = { onUpdateFaultStatus(fault.id, it) },
                                onCall = { ShareHelper.dialPhone(context, fault.subscriberPhone) },
                                onDelete = { faultToDelete = fault }
                            )
                        }
                    }
                }
            } else {
                // Expenses Tab
                val dieselLiters = expenses.filter { it.category == ExpenseCategory.DIESEL }.sumOf { it.liters ?: 0.0 }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            color = AmpiriColors.NavyDeep,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("مجموع مصاريف الشهر", color = AmpiriColors.TextOnNavyMuted, style = MaterialTheme.typography.labelMedium)
                                    Text(
                                        Formatters.formatCurrency(expensesTotal, cur),
                                        color = AmpiriColors.ElectricYellow,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                if (dieselLiters > 0.0) {
                                    Surface(
                                        color = Color.White.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.LocalGasStation, contentDescription = null, tint = AmpiriColors.ElectricYellow, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "${dieselLiters.toInt()} لتر كاز",
                                                color = Color.White,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (expenses.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Default.LocalGasStation,
                                title = "لا توجد مصاريف في هذا الشهر",
                                message = "سجّل مصاريف الكاز، الدهن، الفلاتر، الصيانة، والرواتب ليتم حساب صافي الربح تلقائياً.",
                                actionLabel = "إضافة مصروف",
                                onAction = onAddExpenseClick
                            )
                        }
                    } else {
                        items(expenses, key = { it.id }) { exp ->
                            ExpenseCard(
                                expense = exp,
                                currency = cur,
                                onDelete = { expenseToDelete = exp }
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = if (activeTab == 0) onAddFaultClick else onAddExpenseClick,
            containerColor = AmpiriColors.ElectricYellow,
            contentColor = AmpiriColors.NavyDeep,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "إضافة", modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun SegmentTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) AmpiriColors.ElectricYellow else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) AmpiriColors.NavyDeep else Color.White,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun FaultFilterChip(
    label: String,
    selected: Boolean,
    activeColor: Color = AmpiriColors.NavyDeep,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = activeColor,
            selectedLabelColor = Color.White,
            containerColor = Color.White
        )
    )
}

@Composable
private fun FaultCard(
    fault: FaultRecord,
    onUpdateStatus: (FaultStatus) -> Unit,
    onCall: () -> Unit,
    onDelete: () -> Unit
) {
    val (statusBg, statusFg) = when (fault.status) {
        FaultStatus.OPEN -> AmpiriColors.StatusUnpaidBg to AmpiriColors.StatusUnpaid
        FaultStatus.IN_PROGRESS -> AmpiriColors.StatusPartialBg to AmpiriColors.StatusPartial
        FaultStatus.RESOLVED -> AmpiriColors.StatusPaidBg to AmpiriColors.StatusPaid
    }

    Surface(
        color = AmpiriColors.CardWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            if (fault.priority == FaultPriority.URGENT && fault.status != FaultStatus.RESOLVED) {
                AmpiriColors.StatusUnpaid.copy(alpha = 0.45f)
            } else {
                AmpiriColors.BorderLight
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(statusBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (fault.status == FaultStatus.RESOLVED) Icons.Default.CheckCircle else Icons.Default.ReportProblem,
                            contentDescription = null,
                            tint = statusFg,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(fault.title, style = MaterialTheme.typography.titleMedium, color = AmpiriColors.NavyDeep)
                        Text(
                            text = "${fault.subscriberName.ifBlank { "الخط العام" }} • ${Formatters.formatDateTime(fault.reportedAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmpiriColors.TextSecondary
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (fault.priority == FaultPriority.URGENT && fault.status != FaultStatus.RESOLVED) {
                        PillTag("عاجل", AmpiriColors.StatusUnpaid, Color.White)
                    }
                    PillTag(fault.status.labelAr, statusBg, statusFg)
                }
            }

            if (fault.description.isNotBlank()) {
                Text(fault.description, style = MaterialTheme.typography.bodyMedium, color = AmpiriColors.TextPrimary)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (fault.status) {
                    FaultStatus.OPEN -> {
                        Button(
                            onClick = { onUpdateStatus(FaultStatus.IN_PROGRESS) },
                            colors = ButtonDefaults.buttonColors(containerColor = AmpiriColors.StatusPartial, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("قيد الإصلاح", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onUpdateStatus(FaultStatus.RESOLVED) },
                            colors = ButtonDefaults.buttonColors(containerColor = AmpiriColors.StatusPaid, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("تم الإصلاح", fontWeight = FontWeight.Bold)
                        }
                    }
                    FaultStatus.IN_PROGRESS -> {
                        Button(
                            onClick = { onUpdateStatus(FaultStatus.RESOLVED) },
                            colors = ButtonDefaults.buttonColors(containerColor = AmpiriColors.StatusPaid, contentColor = Color.White),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("تأكيد الإصلاح", fontWeight = FontWeight.Bold)
                        }
                    }
                    FaultStatus.RESOLVED -> {
                        Text(
                            text = if (fault.resolvedAt != null) "تم الإصلاح في ${Formatters.formatDate(fault.resolvedAt)}" else "تم الإصلاح",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmpiriColors.StatusPaid,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (fault.subscriberPhone.isNotBlank()) {
                    IconButton(
                        onClick = onCall,
                        modifier = Modifier.size(36.dp).clip(CircleShape).background(AmpiriColors.StatusInfoBg)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = "اتصال", tint = AmpiriColors.StatusInfo, modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = AmpiriColors.StatusUnpaid.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ExpenseCard(
    expense: ExpenseRecord,
    currency: String,
    onDelete: () -> Unit
) {
    val (icon, bg, fg) = when (expense.category) {
        ExpenseCategory.DIESEL -> Triple(Icons.Default.LocalGasStation, AmpiriColors.YellowSoftBg, AmpiriColors.NavyDeep)
        ExpenseCategory.OIL -> Triple(Icons.Default.WaterDrop, AmpiriColors.StatusInfoBg, AmpiriColors.StatusInfo)
        ExpenseCategory.MAINTENANCE -> Triple(Icons.Default.Build, AmpiriColors.StatusPartialBg, AmpiriColors.StatusPartial)
        ExpenseCategory.SALARIES -> Triple(Icons.Default.Groups, AmpiriColors.StatusPaidBg, AmpiriColors.StatusPaid)
        ExpenseCategory.OTHER -> Triple(Icons.Default.ReceiptLong, Color(0xFFF1F5F9), AmpiriColors.NavyDeep)
    }

    Surface(
        color = AmpiriColors.CardWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, AmpiriColors.BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(expense.title, style = MaterialTheme.typography.titleMedium, color = AmpiriColors.NavyDeep, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    PillTag(expense.category.labelAr, bg, fg)
                    if (expense.liters != null && expense.liters > 0.0) {
                        Text("${expense.liters.toInt()} لتر", style = MaterialTheme.typography.labelSmall, color = AmpiriColors.TextSecondary)
                    }
                    Text(Formatters.formatDate(expense.expenseAt), style = MaterialTheme.typography.labelSmall, color = AmpiriColors.TextMuted)
                }
                if (expense.note.isNotBlank()) {
                    Text(expense.note, style = MaterialTheme.typography.labelSmall, color = AmpiriColors.TextSecondary)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    Formatters.formatCurrency(expense.amount, currency),
                    style = MaterialTheme.typography.titleMedium,
                    color = AmpiriColors.StatusUnpaid,
                    fontWeight = FontWeight.ExtraBold
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = AmpiriColors.TextMuted, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun AddFaultDialog(
    subscribers: List<Subscriber>,
    onSave: (FaultRecord) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(FaultPriority.NORMAL) }
    var selectedSub by remember { mutableStateOf<Subscriber?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val quickTitles = listOf("عطل جوزة", "انقطاع خط", "هبوط فولتية", "تبديل كيبل", "صيانة مولدة")

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(color = Color.White, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth(0.94f)) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تسجيل عطل جديد", style = MaterialTheme.typography.titleLarge, color = AmpiriColors.NavyDeep)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "إغلاق") }
                }

                // Quick titles
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    quickTitles.forEach { qt ->
                        FilterChip(
                            selected = title == qt,
                            onClick = { title = qt; errorMsg = null },
                            label = { Text(qt) }
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("عنوان العطل *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("المشترك المعني (اختياري):", style = MaterialTheme.typography.labelLarge, color = AmpiriColors.NavyDeep)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedSub == null,
                        onClick = { selectedSub = null },
                        label = { Text("الخط العام / المولدة") }
                    )
                    subscribers.forEach { sub ->
                        FilterChip(
                            selected = selectedSub?.id == sub.id,
                            onClick = { selectedSub = sub },
                            label = { Text(sub.name) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FaultPriority.entries.forEach { p ->
                        val selected = priority == p
                        Surface(
                            color = if (selected) {
                                if (p == FaultPriority.URGENT) AmpiriColors.StatusUnpaid else AmpiriColors.NavyDeep
                            } else AmpiriColors.BgCanvas,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).clickable { priority = p }
                        ) {
                            Text(
                                text = p.labelAr,
                                color = if (selected) Color.White else AmpiriColors.NavyDeep,
                                fontWeight = FontWeight.Bold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("التفاصيل أو رقم الجوزة (اختياري)") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(errorMsg!!, color = AmpiriColors.StatusUnpaid, style = MaterialTheme.typography.bodyMedium)
                }

                BigYellowButton(
                    text = "حفظ العطل",
                    icon = Icons.Default.Build,
                    onClick = {
                        if (title.trim().isEmpty()) {
                            errorMsg = "يرجى كتابة عنوان العطل"
                            return@BigYellowButton
                        }
                        onSave(
                            FaultRecord(
                                subscriberId = selectedSub?.id,
                                subscriberName = selectedSub?.name ?: "الخط العام",
                                subscriberPhone = selectedSub?.phone ?: "",
                                title = title.trim(),
                                description = description.trim(),
                                priority = priority,
                                status = FaultStatus.OPEN
                            )
                        )
                    }
                )
            }
        }
    }
}

@Composable
fun AddExpenseDialog(
    settings: AppSettings,
    monthKey: YearMonthKey,
    onSave: (ExpenseRecord) -> Unit,
    onDismiss: () -> Unit
) {
    var category by remember { mutableStateOf(ExpenseCategory.DIESEL) }
    var title by remember { mutableStateOf("تجهيز كاز") }
    var amountText by remember { mutableStateOf("") }
    var litersText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(color = Color.White, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth(0.94f)) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("إضافة مصروف (${monthKey.shortLabelAr()})", style = MaterialTheme.typography.titleLarge, color = AmpiriColors.NavyDeep)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "إغلاق") }
                }

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                title = when (cat) {
                                    ExpenseCategory.DIESEL -> "تجهيز كاز"
                                    ExpenseCategory.OIL -> "دهن وفلاتر"
                                    ExpenseCategory.MAINTENANCE -> "صيانة مولدة"
                                    ExpenseCategory.SALARIES -> "راتب عامل"
                                    ExpenseCategory.OTHER -> ""
                                }
                            },
                            label = { Text(cat.labelAr) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmpiriColors.NavyDeep,
                                selectedLabelColor = AmpiriColors.ElectricYellow
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("البيان / الوصف *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() }; errorMsg = null },
                    label = { Text("المبلغ (${settings.currencyLabel}) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (category == ExpenseCategory.DIESEL) {
                    OutlinedTextField(
                        value = litersText,
                        onValueChange = { litersText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("الكمية باللتر (اختياري)") },
                        placeholder = { Text("مثال: 200") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("ملاحظة (اختياري)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(errorMsg!!, color = AmpiriColors.StatusUnpaid, style = MaterialTheme.typography.bodyMedium)
                }

                BigYellowButton(
                    text = "حفظ المصروف",
                    icon = Icons.Default.LocalGasStation,
                    onClick = {
                        val amt = amountText.toLongOrNull() ?: 0L
                        if (title.trim().isEmpty()) {
                            errorMsg = "يرجى كتابة وصف المصروف"
                            return@BigYellowButton
                        }
                        if (amt <= 0L) {
                            errorMsg = "يرجى إدخال مبلغ صحيح"
                            return@BigYellowButton
                        }
                        onSave(
                            ExpenseRecord(
                                monthKey = monthKey.storageKey(),
                                category = category,
                                title = title.trim(),
                                amount = amt,
                                liters = if (category == ExpenseCategory.DIESEL) litersText.toDoubleOrNull() else null,
                                note = note.trim()
                            )
                        )
                    }
                )
            }
        }
    }
}
