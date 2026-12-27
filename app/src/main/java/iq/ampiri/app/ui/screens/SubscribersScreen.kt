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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import iq.ampiri.app.model.LineType
import iq.ampiri.app.model.PaymentRecord
import iq.ampiri.app.model.PaymentStatus
import iq.ampiri.app.model.Subscriber
import iq.ampiri.app.model.SubscriberMonthSummary
import iq.ampiri.app.model.YearMonthKey
import iq.ampiri.app.ui.components.BigYellowButton
import iq.ampiri.app.ui.components.ConfirmDeleteDialog
import iq.ampiri.app.ui.components.EmptyStateCard
import iq.ampiri.app.ui.components.PillTag
import iq.ampiri.app.ui.components.StatusBadge
import iq.ampiri.app.ui.theme.AmpiriColors
import iq.ampiri.app.util.ShareHelper

@Composable
fun SubscribersScreen(
    settings: AppSettings,
    monthKey: YearMonthKey,
    summaries: List<SubscriberMonthSummary>,
    monthPayments: List<PaymentRecord>,
    selectedFilter: PaymentStatus?,
    onFilterChange: (PaymentStatus?) -> Unit,
    onAddSubscriberClick: () -> Unit,
    onEditSubscriber: (Subscriber) -> Unit,
    onRecordPaymentFor: (Subscriber) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    val cur = settings.currencyLabel

    val filtered = remember(summaries, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        summaries.filter { s ->
            val matchStatus = selectedFilter == null || s.status == selectedFilter
            val matchSearch = q.isEmpty() ||
                s.subscriber.name.lowercase().contains(q) ||
                s.subscriber.phone.contains(q) ||
                s.subscriber.breakerNumber.lowercase().contains(q) ||
                s.subscriber.address.lowercase().contains(q)
            matchStatus && matchSearch
        }
    }

    val totalCount = summaries.size
    val paidCount = summaries.count { it.status == PaymentStatus.PAID }
    val partialCount = summaries.count { it.status == PaymentStatus.PARTIAL }
    val unpaidCount = summaries.count { it.status == PaymentStatus.UNPAID }
    val filteredAmps = filtered.sumOf { it.subscriber.amps }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmpiriColors.BgCanvas)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Navy Bar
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
                                text = "المشتركون",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "${monthKey.shortLabelAr()} • $totalCount مشترك • $filteredAmps أمبير معروض",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmpiriColors.TextOnNavyMuted
                            )
                        }
                        Surface(
                            color = AmpiriColors.ElectricYellow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.clickable(onClick = onAddSubscriberClick)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    tint = AmpiriColors.NavyDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "جديد",
                                    color = AmpiriColors.NavyDeep,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("ابحث بالاسم أو الهاتف أو رقم الجوزة...", color = Color(0xFF8EA3C0)) },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null, tint = AmpiriColors.ElectricYellow)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "مسح", tint = Color.White)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = AmpiriColors.NavyCard,
                            unfocusedContainerColor = AmpiriColors.NavyCard,
                            focusedBorderColor = AmpiriColors.ElectricYellow,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            cursorColor = AmpiriColors.ElectricYellow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusFilterChip("الكل ($totalCount)", selectedFilter == null) { onFilterChange(null) }
                StatusFilterChip("لم يدفع ($unpaidCount)", selectedFilter == PaymentStatus.UNPAID, AmpiriColors.StatusUnpaid) {
                    onFilterChange(PaymentStatus.UNPAID)
                }
                StatusFilterChip("جزئي ($partialCount)", selectedFilter == PaymentStatus.PARTIAL, AmpiriColors.StatusPartial) {
                    onFilterChange(PaymentStatus.PARTIAL)
                }
                StatusFilterChip("دفع ($paidCount)", selectedFilter == PaymentStatus.PAID, AmpiriColors.StatusPaid) {
                    onFilterChange(PaymentStatus.PAID)
                }
            }

            if (filtered.isEmpty()) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStateCard(
                        icon = Icons.Default.People,
                        title = "لا يوجد مشتركون مطابقون",
                        message = if (totalCount == 0) {
                            "ابدأ بإضافة أول مشترك في مولدتك ليتم حساب الاشتراك تلقائياً."
                        } else {
                            "جرّب تغيير البحث أو إزالة الفلتر."
                        },
                        actionLabel = if (totalCount == 0) "إضافة مشترك جديد" else null,
                        onAction = if (totalCount == 0) onAddSubscriberClick else null
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.subscriber.id }) { summary ->
                        val sub = summary.subscriber
                        val latestPayment = monthPayments.firstOrNull { it.subscriberId == sub.id }

                        SubscriberCard(
                            summary = summary,
                            currency = cur,
                            onPayClick = { onRecordPaymentFor(sub) },
                            onEditClick = { onEditSubscriber(sub) },
                            onCallClick = { ShareHelper.dialPhone(context, sub.phone) },
                            onWhatsAppClick = {
                                val text = if (summary.status == PaymentStatus.PAID && latestPayment != null) {
                                    ShareHelper.buildPaymentReceiptText(settings, latestPayment, summary.paidAmount)
                                } else {
                                    ShareHelper.buildReminderText(settings, summary, monthKey)
                                }
                                ShareHelper.openWhatsApp(context, sub.phone, text)
                            }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddSubscriberClick,
            containerColor = AmpiriColors.ElectricYellow,
            contentColor = AmpiriColors.NavyDeep,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "إضافة مشترك", modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun StatusFilterChip(
    label: String,
    selected: Boolean,
    activeColor: Color = AmpiriColors.NavyDeep,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = activeColor,
            selectedLabelColor = Color.White,
            containerColor = Color.White,
            labelColor = AmpiriColors.TextPrimary
        )
    )
}

@Composable
private fun SubscriberCard(
    summary: SubscriberMonthSummary,
    currency: String,
    onPayClick: () -> Unit,
    onEditClick: () -> Unit,
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit
) {
    val sub = summary.subscriber
    Surface(
        color = AmpiriColors.CardWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, AmpiriColors.BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (sub.lineType == LineType.GOLD) AmpiriColors.YellowSoftBg else AmpiriColors.NavyDeep.copy(alpha = 0.08f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = sub.amps.toString(),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AmpiriColors.NavyDeep
                            )
                            Text(
                                text = "أمبير",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = AmpiriColors.TextSecondary
                            )
                        }
                    }
                    Column {
                        Text(
                            text = sub.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = AmpiriColors.NavyDeep,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PillTag(
                                text = sub.lineType.labelAr,
                                backgroundColor = if (sub.lineType == LineType.GOLD) AmpiriColors.YellowSoftBg else AmpiriColors.StatusInfoBg,
                                contentColor = if (sub.lineType == LineType.GOLD) AmpiriColors.NavyDeep else AmpiriColors.StatusInfo
                            )
                            if (sub.breakerNumber.isNotBlank()) {
                                PillTag(
                                    text = "جوزة ${sub.breakerNumber}",
                                    backgroundColor = Color(0xFFF1F5F9),
                                    contentColor = AmpiriColors.TextSecondary
                                )
                            }
                        }
                    }
                }
                StatusBadge(status = summary.status)
            }

            if (sub.phone.isNotBlank() || sub.address.isNotBlank()) {
                Text(
                    text = listOfNotNull(
                        sub.phone.takeIf { it.isNotBlank() },
                        sub.address.takeIf { it.isNotBlank() }
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AmpiriColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Money Strip
            Surface(
                color = AmpiriColors.BgCanvas,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MoneyMiniCol("المطلوب", Formatters.formatAmount(summary.expectedAmount), AmpiriColors.NavyDeep)
                    MoneyMiniCol("المدفوع", Formatters.formatAmount(summary.paidAmount), AmpiriColors.StatusPaid)
                    MoneyMiniCol(
                        "المتبقي",
                        "${Formatters.formatAmount(summary.remainingAmount)} $currency",
                        if (summary.remainingAmount > 0L) AmpiriColors.StatusUnpaid else AmpiriColors.StatusPaid
                    )
                }
            }

            HorizontalDivider(color = AmpiriColors.DividerLight)

            // Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPayClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (summary.status == PaymentStatus.PAID) AmpiriColors.NavyDeep else AmpiriColors.ElectricYellow,
                        contentColor = if (summary.status == PaymentStatus.PAID) Color.White else AmpiriColors.NavyDeep
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1.3f)
                ) {
                    Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (summary.status == PaymentStatus.PAID) "إضافة دفعة" else "تسجيل دفع",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onWhatsAppClick,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AmpiriColors.WhatsAppGreen.copy(alpha = 0.4f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.Chat,
                        contentDescription = null,
                        tint = AmpiriColors.WhatsAppGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (summary.status == PaymentStatus.PAID) "وصل" else "تذكير",
                        color = AmpiriColors.WhatsAppGreen,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = onCallClick,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(AmpiriColors.StatusInfoBg)
                ) {
                    Icon(
                        Icons.Default.Call,
                        contentDescription = "اتصال",
                        tint = AmpiriColors.StatusInfo,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF1F5F9))
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "تعديل",
                        tint = AmpiriColors.NavyDeep,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MoneyMiniCol(label: String, value: String, color: Color) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = AmpiriColors.TextMuted)
        Text(text = value, style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
fun SubscriberEditorDialog(
    settings: AppSettings,
    existing: Subscriber?,
    onSave: (Subscriber) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var amps by remember { mutableIntStateOf(existing?.amps ?: 5) }
    var lineType by remember { mutableStateOf(existing?.lineType ?: LineType.STANDARD) }
    var breaker by remember { mutableStateOf(existing?.breakerNumber ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var customAmountText by remember { mutableStateOf(existing?.customMonthlyAmount?.toString() ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val autoCalc = amps.toLong() * settings.priceFor(lineType)
    val customOverride = customAmountText.toLongOrNull()?.takeIf { it > 0L }
    val previewMonthly = customOverride ?: autoCalc

    if (showDeleteConfirm && existing != null) {
        ConfirmDeleteDialog(
            title = "حذف المشترك",
            message = "هل تريد حذف «${existing.name}» من قائمة المشتركين؟ ستبقى دفعاته السابقة محفوظة في التقارير.",
            onConfirm = {
                onDelete(existing.id)
                showDeleteConfirm = false
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (existing == null) "إضافة مشترك جديد" else "تعديل بيانات المشترك",
                        style = MaterialTheme.typography.titleLarge,
                        color = AmpiriColors.NavyDeep
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "إغلاق")
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("اسم المشترك *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' } },
                    label = { Text("رقم الهاتف (للواتساب والاتصال)") },
                    placeholder = { Text("07701234567") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Line Tier Picker
                Text(
                    text = "نوع الخط",
                    style = MaterialTheme.typography.labelLarge,
                    color = AmpiriColors.NavyDeep
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LineType.entries.forEach { tier ->
                        val selected = lineType == tier
                        Surface(
                            color = if (selected) AmpiriColors.NavyDeep else AmpiriColors.BgCanvas,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.5.dp,
                                if (selected) AmpiriColors.ElectricYellow else AmpiriColors.BorderLight
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { lineType = tier }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = tier.labelAr,
                                    color = if (selected) AmpiriColors.ElectricYellow else AmpiriColors.NavyDeep,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${Formatters.formatAmount(settings.priceFor(tier))} / أمبير",
                                    color = if (selected) Color.White else AmpiriColors.TextSecondary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                // Amps Stepper
                Surface(
                    color = AmpiriColors.BgCanvas,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "عدد الأمبيرات",
                                style = MaterialTheme.typography.labelLarge,
                                color = AmpiriColors.NavyDeep
                            )
                            Text(
                                text = "الحساب التلقائي: ${Formatters.formatCurrency(previewMonthly, settings.currencyLabel)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmpiriColors.StatusPaid,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = { if (amps > 1) amps-- },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "نقص")
                            }
                            Text(
                                text = "$amps",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = AmpiriColors.NavyDeep
                            )
                            IconButton(
                                onClick = { if (amps < 100) amps++ },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(AmpiriColors.ElectricYellow)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "زيادة", tint = AmpiriColors.NavyDeep)
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = breaker,
                        onValueChange = { breaker = it },
                        label = { Text("رقم الجوزة") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customAmountText,
                        onValueChange = { customAmountText = it.filter { c -> c.isDigit() } },
                        label = { Text("سعر خاص (اختياري)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.2f)
                    )
                }

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("العنوان / الفرع (اختياري)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات (اختياري)") },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMsg != null) {
                    Text(text = errorMsg!!, color = AmpiriColors.StatusUnpaid, style = MaterialTheme.typography.bodyMedium)
                }

                BigYellowButton(
                    text = if (existing == null) "حفظ المشترك" else "حفظ التعديلات",
                    icon = Icons.Default.ElectricBolt,
                    onClick = {
                        if (name.trim().isEmpty()) {
                            errorMsg = "يرجى كتابة اسم المشترك"
                            return@BigYellowButton
                        }
                        onSave(
                            Subscriber(
                                id = existing?.id ?: 0L,
                                name = name.trim(),
                                phone = phone.trim(),
                                amps = amps,
                                lineType = lineType,
                                breakerNumber = breaker.trim(),
                                address = address.trim(),
                                notes = notes.trim(),
                                customMonthlyAmount = customOverride
                            )
                        )
                    }
                )

                if (existing != null) {
                    TextButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null,
                            tint = AmpiriColors.StatusUnpaid,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("حذف المشترك", color = AmpiriColors.StatusUnpaid, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
