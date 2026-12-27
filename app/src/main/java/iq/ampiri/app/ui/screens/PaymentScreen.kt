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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import iq.ampiri.app.model.Formatters
import iq.ampiri.app.model.PaymentRecord
import iq.ampiri.app.model.PaymentStatus
import iq.ampiri.app.model.SubscriberMonthSummary
import iq.ampiri.app.model.YearMonthKey
import iq.ampiri.app.ui.components.BigYellowButton
import iq.ampiri.app.ui.components.ConfirmDeleteDialog
import iq.ampiri.app.ui.components.EmptyStateCard
import iq.ampiri.app.ui.components.MonthSwitcherPill
import iq.ampiri.app.ui.components.PillTag
import iq.ampiri.app.ui.components.SectionHeader
import iq.ampiri.app.ui.components.StatusBadge
import iq.ampiri.app.ui.theme.AmpiriColors
import iq.ampiri.app.util.ShareHelper

@Composable
fun PaymentScreen(
    settings: AppSettings,
    monthKey: YearMonthKey,
    summaries: List<SubscriberMonthSummary>,
    monthPayments: List<PaymentRecord>,
    preselectedSubscriberId: Long?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSavePayment: (
        subscriberId: Long,
        amountPaid: Long,
        note: String
    ) -> PaymentRecord,
    onDeletePayment: (Long) -> Unit,
    onAddSubscriberClick: () -> Unit
) {
    val context = LocalContext.current
    val cur = settings.currencyLabel

    var selectedSubId by remember { mutableStateOf(preselectedSubscriberId ?: summaries.firstOrNull { it.status != PaymentStatus.PAID }?.subscriber?.id ?: summaries.firstOrNull()?.subscriber?.id) }
    LaunchedEffect(preselectedSubscriberId, summaries.size) {
        if (preselectedSubscriberId != null) {
            selectedSubId = preselectedSubscriberId
        } else if (selectedSubId == null || summaries.none { it.subscriber.id == selectedSubId }) {
            selectedSubId = summaries.firstOrNull { it.status != PaymentStatus.PAID }?.subscriber?.id
                ?: summaries.firstOrNull()?.subscriber?.id
        }
    }

    val selectedSummary = summaries.firstOrNull { it.subscriber.id == selectedSubId }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("نقداً") }
    var showPicker by remember { mutableStateOf(false) }
    var savedReceipt by remember { mutableStateOf<Pair<PaymentRecord, Long>?>(null) }
    var paymentToDelete by remember { mutableStateOf<PaymentRecord?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedSummary?.subscriber?.id, selectedSummary?.remainingAmount) {
        if (selectedSummary != null && savedReceipt == null) {
            val defaultAmt = if (selectedSummary.remainingAmount > 0L) selectedSummary.remainingAmount else selectedSummary.expectedAmount
            amountText = defaultAmt.toString()
        }
    }

    if (showPicker) {
        SubscriberPickerDialog(
            summaries = summaries,
            currency = cur,
            onSelect = {
                selectedSubId = it.subscriber.id
                savedReceipt = null
                errorMsg = null
                showPicker = false
            },
            onDismiss = { showPicker = false }
        )
    }

    if (paymentToDelete != null) {
        ConfirmDeleteDialog(
            title = "حذف الدفعة",
            message = "هل تريد حذف دفعة «${paymentToDelete!!.subscriberName}» بقيمة ${Formatters.formatCurrency(paymentToDelete!!.amountPaid, cur)}؟",
            onConfirm = {
                onDeletePayment(paymentToDelete!!.id)
                paymentToDelete = null
            },
            onDismiss = { paymentToDelete = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmpiriColors.BgCanvas)
    ) {
        // Navy Header
        Surface(
            color = AmpiriColors.NavyDeep,
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "تسجيل دفعة",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "حساب تلقائي وإصدار وصل عبر واتساب",
                            style = MaterialTheme.typography.labelMedium,
                            color = AmpiriColors.TextOnNavyMuted
                        )
                    }
                    MonthSwitcherPill(
                        monthKey = monthKey,
                        onPrevious = onPreviousMonth,
                        onNext = onNextMonth,
                        darkSurface = true
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (summaries.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Default.Payments,
                        title = "لا يوجد مشتركون بعد",
                        message = "أضف مشتركاً أولاً لتتمكن من تسجيل الدفعات وإصدار الوصولات.",
                        actionLabel = "إضافة مشترك",
                        onAction = onAddSubscriberClick
                    )
                }
            } else {
                // Receipt Preview after saving
                savedReceipt?.let { (receipt, totalPaidForMonth) ->
                    item {
                        ReceiptSuccessCard(
                            settings = settings,
                            payment = receipt,
                            totalPaidThisMonth = totalPaidForMonth,
                            onWhatsApp = {
                                val text = ShareHelper.buildPaymentReceiptText(settings, receipt, totalPaidForMonth)
                                ShareHelper.openWhatsApp(context, receipt.subscriberPhone, text)
                            },
                            onShare = {
                                val text = ShareHelper.buildPaymentReceiptText(settings, receipt, totalPaidForMonth)
                                ShareHelper.shareText(context, text, "مشاركة الوصل")
                            },
                            onNewPayment = {
                                savedReceipt = null
                                noteText = "نقداً"
                            }
                        )
                    }
                }

                // Payment Form Card
                item {
                    Surface(
                        color = AmpiriColors.CardWhite,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, AmpiriColors.BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "1. اختر المشترك",
                                style = MaterialTheme.typography.titleMedium,
                                color = AmpiriColors.NavyDeep
                            )

                            Surface(
                                color = AmpiriColors.BgCanvas,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, AmpiriColors.NavyDeep.copy(alpha = 0.16f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showPicker = true }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    if (selectedSummary != null) {
                                        val s = selectedSummary.subscriber
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = s.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = AmpiriColors.NavyDeep,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${s.amps} أمبير • ${s.lineType.labelAr}" +
                                                    if (s.breakerNumber.isNotBlank()) " • جوزة ${s.breakerNumber}" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmpiriColors.TextSecondary
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusBadge(status = selectedSummary.status)
                                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = null, tint = AmpiriColors.NavyDeep)
                                        }
                                    } else {
                                        Text("اضغط لاختيار مشترك", color = AmpiriColors.TextSecondary)
                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = null)
                                    }
                                }
                            }

                            // Auto-Calculation Breakdown Box
                            if (selectedSummary != null) {
                                val sub = selectedSummary.subscriber
                                val unitPrice = settings.priceFor(sub.lineType)
                                Surface(
                                    color = AmpiriColors.NavyDeep,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.ElectricBolt,
                                                contentDescription = null,
                                                tint = AmpiriColors.ElectricYellow,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "الحساب التلقائي للاشتراك",
                                                color = AmpiriColors.ElectricYellow,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                        Text(
                                            text = if (sub.customMonthlyAmount != null) {
                                                "مبلغ شهري خاص: ${Formatters.formatCurrency(selectedSummary.expectedAmount, cur)}"
                                            } else {
                                                "${sub.amps} أمبير × ${Formatters.formatAmount(unitPrice)} = ${Formatters.formatCurrency(selectedSummary.expectedAmount, cur)}"
                                            },
                                            color = Color.White,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text("المدفوع مسبقاً", color = AmpiriColors.TextOnNavyMuted, style = MaterialTheme.typography.labelSmall)
                                                Text(
                                                    Formatters.formatCurrency(selectedSummary.paidAmount, cur),
                                                    color = Color(0xFF34D399),
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("المتبقي المطلوب", color = AmpiriColors.TextOnNavyMuted, style = MaterialTheme.typography.labelSmall)
                                                Text(
                                                    Formatters.formatCurrency(selectedSummary.remainingAmount, cur),
                                                    color = AmpiriColors.ElectricYellow,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 16.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = "2. المبلغ المستلم ($cur)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AmpiriColors.NavyDeep
                                )

                                OutlinedTextField(
                                    value = amountText,
                                    onValueChange = {
                                        amountText = it.filter { c -> c.isDigit() }
                                        errorMsg = null
                                    },
                                    label = { Text("أدخل المبلغ") },
                                    suffix = { Text(cur, fontWeight = FontWeight.Bold) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = AmpiriColors.NavyDeep,
                                        focusedLabelColor = AmpiriColors.NavyDeep
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Quick fill chips
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val fullRem = selectedSummary.remainingAmount.takeIf { it > 0L } ?: selectedSummary.expectedAmount
                                    QuickAmountChip("كامل (${Formatters.formatAmount(fullRem)})") {
                                        amountText = fullRem.toString(); errorMsg = null
                                    }
                                    val half = (fullRem / 2L).coerceAtLeast(1000L)
                                    QuickAmountChip("نصف (${Formatters.formatAmount(half)})") {
                                        amountText = half.toString(); errorMsg = null
                                    }
                                    QuickAmountChip("25,000") { amountText = "25000"; errorMsg = null }
                                    QuickAmountChip("50,000") { amountText = "50000"; errorMsg = null }
                                }

                                OutlinedTextField(
                                    value = noteText,
                                    onValueChange = { noteText = it },
                                    label = { Text("ملاحظة الوصل (مثال: نقداً، زين كاش)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (errorMsg != null) {
                                    Text(text = errorMsg!!, color = AmpiriColors.StatusUnpaid, style = MaterialTheme.typography.bodyMedium)
                                }

                                BigYellowButton(
                                    text = "حفظ الدفعة وإصدار الوصل",
                                    icon = Icons.Default.Payments,
                                    onClick = {
                                        val amount = amountText.toLongOrNull() ?: 0L
                                        if (amount <= 0L) {
                                            errorMsg = "يرجى إدخال مبلغ صحيح أكبر من صفر"
                                            return@BigYellowButton
                                        }
                                        val previousPaid = selectedSummary.paidAmount
                                        val record = onSavePayment(selectedSummary.subscriber.id, amount, noteText.trim())
                                        savedReceipt = record to (previousPaid + amount)
                                        errorMsg = null
                                    }
                                )
                            }
                        }
                    }
                }

                // Payment History for Selected Month
                item {
                    SectionHeader(title = "سجل دفعات ${monthKey.shortLabelAr()} (${monthPayments.size})")
                }

                if (monthPayments.isEmpty()) {
                    item {
                        Surface(
                            color = AmpiriColors.CardWhite,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, AmpiriColors.BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "لم يتم تسجيل أي دفعات في هذا الشهر حتى الآن.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AmpiriColors.TextSecondary,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(monthPayments, key = { it.id }) { payment ->
                        val totalPaidForSub = monthPayments
                            .filter { it.subscriberId == payment.subscriberId }
                            .sumOf { it.amountPaid }

                        Surface(
                            color = AmpiriColors.CardWhite,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, AmpiriColors.BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(AmpiriColors.StatusPaidBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = AmpiriColors.StatusPaid,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = payment.subscriberName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AmpiriColors.NavyDeep,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${payment.receiptNumber} • ${Formatters.formatDateTime(payment.paidAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmpiriColors.TextSecondary
                                    )
                                    if (payment.note.isNotBlank()) {
                                        Text(
                                            text = payment.note,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmpiriColors.TextMuted
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = Formatters.formatCurrency(payment.amountPaid, cur),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AmpiriColors.StatusPaid,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Row {
                                        IconButton(
                                            onClick = {
                                                val txt = ShareHelper.buildPaymentReceiptText(settings, payment, totalPaidForSub)
                                                ShareHelper.openWhatsApp(context, payment.subscriberPhone, txt)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Chat,
                                                contentDescription = "إرسال واتساب",
                                                tint = AmpiriColors.WhatsAppGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { paymentToDelete = payment },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "حذف",
                                                tint = AmpiriColors.StatusUnpaid.copy(alpha = 0.75f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAmountChip(label: String, onClick: () -> Unit) {
    Surface(
        color = AmpiriColors.YellowSoftBg,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, AmpiriColors.YellowBorder),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = AmpiriColors.NavyDeep,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun ReceiptSuccessCard(
    settings: AppSettings,
    payment: PaymentRecord,
    totalPaidThisMonth: Long,
    onWhatsApp: () -> Unit,
    onShare: () -> Unit,
    onNewPayment: () -> Unit
) {
    val cur = settings.currencyLabel
    val remaining = (payment.expectedAmountSnapshot - totalPaidThisMonth).coerceAtLeast(0L)

    Surface(
        color = AmpiriColors.CardWhite,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(2.dp, AmpiriColors.StatusPaid),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AmpiriColors.StatusPaidBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = AmpiriColors.StatusPaid)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("تم حفظ الدفعة بنجاح!", style = MaterialTheme.typography.titleMedium, color = AmpiriColors.StatusPaid)
                    Text("وصل رقم: ${payment.receiptNumber}", style = MaterialTheme.typography.labelSmall, color = AmpiriColors.TextSecondary)
                }
                IconButton(onClick = onNewPayment) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق")
                }
            }

            Surface(
                color = AmpiriColors.BgCanvas,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ReceiptRow("المشترك", payment.subscriberName)
                    ReceiptRow("الاشتراك", "${payment.ampsSnapshot} أمبير (${payment.lineTypeSnapshot.labelAr})")
                    ReceiptRow("المدفوع الآن", Formatters.formatCurrency(payment.amountPaid, cur), AmpiriColors.StatusPaid)
                    ReceiptRow(
                        "المتبقي",
                        if (remaining > 0L) Formatters.formatCurrency(remaining, cur) else "مسدد بالكامل",
                        if (remaining > 0L) AmpiriColors.StatusPartial else AmpiriColors.StatusPaid
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onWhatsApp,
                    colors = ButtonDefaults.buttonColors(containerColor = AmpiriColors.WhatsAppGreen, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.4f).height(48.dp)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("إرسال بالواتساب", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onShare,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("مشاركة", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String, valueColor: Color = AmpiriColors.NavyDeep) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = AmpiriColors.TextSecondary)
        Text(value, style = MaterialTheme.typography.labelLarge, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SubscriberPickerDialog(
    summaries: List<SubscriberMonthSummary>,
    currency: String,
    onSelect: (SubscriberMonthSummary) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(summaries, query) {
        val q = query.trim().lowercase()
        summaries.filter {
            q.isEmpty() || it.subscriber.name.lowercase().contains(q) ||
                it.subscriber.phone.contains(q) ||
                it.subscriber.breakerNumber.lowercase().contains(q)
        }.sortedBy {
            when (it.status) {
                PaymentStatus.UNPAID -> 0
                PaymentStatus.PARTIAL -> 1
                PaymentStatus.PAID -> 2
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .height(520.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("اختر المشترك", style = MaterialTheme.typography.titleLarge, color = AmpiriColors.NavyDeep)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "إغلاق") }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث بالاسم أو رقم الجوزة...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    items(filtered, key = { it.subscriber.id }) { s ->
                        Surface(
                            color = AmpiriColors.BgCanvas,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(s) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.subscriber.name, style = MaterialTheme.typography.titleMedium, color = AmpiriColors.NavyDeep)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("${s.subscriber.amps} أمبير", style = MaterialTheme.typography.labelSmall, color = AmpiriColors.TextSecondary)
                                        if (s.remainingAmount > 0L) {
                                            PillTag(
                                                text = "متبقي ${Formatters.formatAmount(s.remainingAmount)} $currency",
                                                backgroundColor = AmpiriColors.StatusUnpaidBg,
                                                contentColor = AmpiriColors.StatusUnpaid
                                            )
                                        }
                                    }
                                }
                                StatusBadge(status = s.status)
                            }
                        }
                    }
                }
            }
        }
    }
}
