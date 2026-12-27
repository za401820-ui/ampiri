package iq.ampiri.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import iq.ampiri.app.model.AppSettings
import iq.ampiri.app.model.FaultPriority
import iq.ampiri.app.model.FaultRecord
import iq.ampiri.app.model.FaultStatus
import iq.ampiri.app.model.Formatters
import iq.ampiri.app.model.NotificationRecord
import iq.ampiri.app.model.PaymentRecord
import iq.ampiri.app.model.PaymentStatus
import iq.ampiri.app.model.Subscriber
import iq.ampiri.app.model.YearMonthKey
import iq.ampiri.app.ui.components.AmpiriLogo
import iq.ampiri.app.ui.components.BigYellowButton
import iq.ampiri.app.ui.components.PillTag
import iq.ampiri.app.ui.components.SectionHeader
import iq.ampiri.app.ui.components.StatusBadge
import iq.ampiri.app.ui.theme.AmpiriColors
import iq.ampiri.app.util.ShareHelper

@Composable
fun SubscriberHomeScreen(
    settings: AppSettings,
    subscriber: Subscriber,
    payments: List<PaymentRecord>,
    faults: List<FaultRecord>,
    notifications: List<NotificationRecord>,
    onReportFault: (title: String, description: String, priority: FaultPriority) -> Unit,
    onSwitchToOwner: () -> Unit
) {
    val context = LocalContext.current
    val cur = settings.currencyLabel
    val monthKey = YearMonthKey.current()
    val expected = subscriber.expectedAmount(settings)
    val paidThisMonth = payments.filter { it.monthKey == monthKey.storageKey() }.sumOf { it.amountPaid }
    val remaining = (expected - paidThisMonth).coerceAtLeast(0L)
    val status = when {
        paidThisMonth >= expected && expected > 0L -> PaymentStatus.PAID
        paidThisMonth > 0L -> PaymentStatus.PARTIAL
        else -> PaymentStatus.UNPAID
    }

    var showReportDialog by remember { mutableStateOf(false) }

    if (showReportDialog) {
        SubscriberReportFaultDialog(
            onSubmit = { title, desc, priority ->
                onReportFault(title, desc, priority)
                showReportDialog = false
            },
            onDismiss = { showReportDialog = false }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AmpiriColors.BgCanvas),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Navy Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(AmpiriColors.NavyDark, AmpiriColors.NavyDeep, Color(0xFF15315E))),
                        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AmpiriLogo(size = 42.dp, showGlowRing = false)
                            Column {
                                Text("أمبيري • حساب المشترك", color = AmpiriColors.ElectricYellow, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                                Text(settings.generatorName, color = AmpiriColors.TextOnNavyMuted, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        IconButton(onClick = onSwitchToOwner) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "العودة لوضع صاحب المولدة", tint = Color.White)
                        }
                    }

                    // Subscriber Subscription Summary Card
                    Surface(
                        color = AmpiriColors.NavyCard,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, AmpiriColors.ElectricYellow.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column {
                                    Text("أهلاً بك، ${subscriber.name}", color = Color.White, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = "${subscriber.lineType.labelAr}" + if (subscriber.breakerNumber.isNotBlank()) " • جوزة ${subscriber.breakerNumber}" else "",
                                        color = AmpiriColors.TextOnNavyMuted,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                StatusBadge(status = status)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(AmpiriColors.ElectricYellow),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.ElectricBolt, contentDescription = null, tint = AmpiriColors.NavyDeep, modifier = Modifier.size(28.dp))
                                    }
                                    Column {
                                        Text("${subscriber.amps} أمبير", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = AmpiriColors.ElectricYellow)
                                        Text("اشتراك ${monthKey.shortLabelAr()}", color = AmpiriColors.TextOnNavyMuted, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("المبلغ المطلوب شهرياً", color = AmpiriColors.TextOnNavyMuted, style = MaterialTheme.typography.labelSmall)
                                    Text(Formatters.formatCurrency(expected, cur), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(color = Color.White.copy(alpha = 0.08f), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("المدفوع", color = AmpiriColors.TextOnNavyMuted, style = MaterialTheme.typography.labelSmall)
                                        Text(Formatters.formatCurrency(paidThisMonth, cur), color = Color(0xFF34D399), fontWeight = FontWeight.Bold)
                                    }
                                }
                                Surface(color = Color.White.copy(alpha = 0.08f), shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
                                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("المتبقي", color = AmpiriColors.TextOnNavyMuted, style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            Formatters.formatCurrency(remaining, cur),
                                            color = if (remaining > 0L) AmpiriColors.ElectricYellow else Color(0xFF34D399),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Actions Row: Report Fault + Contact Owner
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BigYellowButton(
                    text = "تبليغ عن عطل الآن",
                    icon = Icons.Default.Build,
                    onClick = { showReportDialog = true }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { ShareHelper.dialPhone(context, settings.ownerPhone) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("اتصال بالمولدة", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            ShareHelper.openWhatsApp(
                                context,
                                settings.ownerPhone,
                                "السلام عليكم، أنا المشترك ${subscriber.name} (${subscriber.amps} أمبير) - ${settings.generatorName}"
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, AmpiriColors.WhatsAppGreen),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = null, tint = AmpiriColors.WhatsAppGreen, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("واتساب", color = AmpiriColors.WhatsAppGreen, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Notifications Section
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(title = "إشعارات الإطفاء والصيانة (${notifications.size})")
            }
        }
        if (notifications.isEmpty()) {
            item {
                Text(
                    text = "لا توجد إشعارات حالياً.",
                    color = AmpiriColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            items(notifications, key = { it.id }) { n ->
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    NotificationItemCard(notification = n)
                }
            }
        }

        // Faults Reported Section
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(title = "بلاغات الأعطال الخاصة بك (${faults.size})")
            }
        }
        if (faults.isEmpty()) {
            item {
                Text(
                    text = "لم تقم بالإبلاغ عن أي أعطال.",
                    color = AmpiriColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            items(faults, key = { it.id }) { f ->
                val (bg, fg) = when (f.status) {
                    FaultStatus.OPEN -> AmpiriColors.StatusUnpaidBg to AmpiriColors.StatusUnpaid
                    FaultStatus.IN_PROGRESS -> AmpiriColors.StatusPartialBg to AmpiriColors.StatusPartial
                    FaultStatus.RESOLVED -> AmpiriColors.StatusPaidBg to AmpiriColors.StatusPaid
                }
                Surface(
                    color = AmpiriColors.CardWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AmpiriColors.BorderLight),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (f.status == FaultStatus.RESOLVED) Icons.Default.CheckCircle else Icons.Default.ReportProblem,
                            contentDescription = null,
                            tint = fg
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(f.title, style = MaterialTheme.typography.titleMedium, color = AmpiriColors.NavyDeep)
                            Text(Formatters.formatDateTime(f.reportedAt), style = MaterialTheme.typography.labelSmall, color = AmpiriColors.TextMuted)
                        }
                        PillTag(f.status.labelAr, bg, fg)
                    }
                }
            }
        }

        // Payment History Section
        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SectionHeader(title = "سجل دفعاتك (${payments.size})")
            }
        }
        if (payments.isEmpty()) {
            item {
                Text(
                    text = "لا توجد دفعات مسجلة بعد.",
                    color = AmpiriColors.TextSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else {
            items(payments, key = { it.id }) { p ->
                Surface(
                    color = AmpiriColors.CardWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AmpiriColors.BorderLight),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(YearMonthKey.parse(p.monthKey).shortLabelAr(), style = MaterialTheme.typography.titleMedium, color = AmpiriColors.NavyDeep)
                            Text(
                                "${p.receiptNumber} • ${Formatters.formatDateTime(p.paidAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmpiriColors.TextSecondary
                            )
                        }
                        Text(
                            Formatters.formatCurrency(p.amountPaid, cur),
                            color = AmpiriColors.StatusPaid,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubscriberReportFaultDialog(
    onSubmit: (title: String, description: String, priority: FaultPriority) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf(FaultPriority.URGENT) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(color = Color.White, shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth(0.94f)) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تبليغ عن عطل", style = MaterialTheme.typography.titleLarge, color = AmpiriColors.NavyDeep)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "إغلاق") }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; errorMsg = null },
                    label = { Text("نوع العطل * (مثال: الجوزة تفصل)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("وصف مختصر للمشكلة") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FaultPriority.entries.forEach { p ->
                        val selected = priority == p
                        Surface(
                            color = if (selected) AmpiriColors.NavyDeep else AmpiriColors.BgCanvas,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).clickable { priority = p }
                        ) {
                            Text(
                                text = p.labelAr,
                                color = if (selected) AmpiriColors.ElectricYellow else AmpiriColors.NavyDeep,
                                fontWeight = FontWeight.Bold,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
                if (errorMsg != null) {
                    Text(errorMsg!!, color = AmpiriColors.StatusUnpaid, style = MaterialTheme.typography.bodyMedium)
                }
                BigYellowButton(
                    text = "إرسال التبليغ",
                    icon = Icons.Default.Build,
                    onClick = {
                        if (title.trim().isEmpty()) {
                            errorMsg = "يرجى كتابة وصف مختصر للعطل"
                            return@BigYellowButton
                        }
                        onSubmit(title.trim(), desc.trim(), priority)
                    }
                )
            }
        }
    }
}
