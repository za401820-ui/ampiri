package iq.ampiri.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PowerOff
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import iq.ampiri.app.model.AppSettings
import iq.ampiri.app.model.Formatters
import iq.ampiri.app.model.NotificationRecord
import iq.ampiri.app.model.NotificationType
import iq.ampiri.app.model.Subscriber
import iq.ampiri.app.ui.components.BigYellowButton
import iq.ampiri.app.ui.components.PillTag
import iq.ampiri.app.ui.theme.AmpiriColors
import iq.ampiri.app.util.ShareHelper

@Composable
fun NotificationsManagerDialog(
    settings: AppSettings,
    notifications: List<NotificationRecord>,
    subscribers: List<Subscriber>,
    onSendNotification: (NotificationRecord) -> Unit,
    onDeleteNotification: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf(NotificationType.OUTAGE) }
    var title by remember { mutableStateOf("إطفاء مؤقت للصيانة") }
    var body by remember { mutableStateOf("سيتم إطفاء المولدة لمدة ساعة لأعمال صيانة ضرورية. نعتذر عن الإزعاج.") }
    var selectedTarget by remember { mutableStateOf<Subscriber?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 18.dp)
        ) {
            LazyColumn(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = AmpiriColors.NavyDeep)
                            Text("إشعارات الإطفاء والصيانة", style = MaterialTheme.typography.titleLarge, color = AmpiriColors.NavyDeep)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق")
                        }
                    }
                }

                // Template Type Chips
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NotificationType.entries.forEach { nt ->
                            FilterChip(
                                selected = type == nt,
                                onClick = {
                                    type = nt
                                    when (nt) {
                                        NotificationType.OUTAGE -> {
                                            title = "إطفاء مؤقت للخط"
                                            body = "سيتم إطفاء المولدة مؤقتاً بسبب عطل أو حمل زائد. سنعود للتشغيل بأقرب وقت."
                                        }
                                        NotificationType.MAINTENANCE -> {
                                            title = "صيانة دورية للمولدة"
                                            body = "سيتم إطفاء المولدة غداً صباحاً لإجراء صيانة دورية وتبديل الفلاتر والدهن."
                                        }
                                        NotificationType.PAYMENT_REMINDER -> {
                                            title = "تذكير بتسديد الاشتراك"
                                            body = "الأخوة المشتركون، يرجى تسديد اشتراك الشهر الحالي مع الشكر والتقدير."
                                        }
                                        NotificationType.GENERAL -> {
                                            title = ""
                                            body = ""
                                        }
                                    }
                                },
                                label = { Text(nt.labelAr) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmpiriColors.NavyDeep,
                                    selectedLabelColor = AmpiriColors.ElectricYellow
                                )
                            )
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it; errorMsg = null },
                            label = { Text("عنوان الإشعار *") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = body,
                            onValueChange = { body = it },
                            label = { Text("نص الإشعار") },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Target audience selector
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedTarget == null,
                                onClick = { selectedTarget = null },
                                label = { Text("جميع المشتركين") }
                            )
                            subscribers.take(10).forEach { s ->
                                FilterChip(
                                    selected = selectedTarget?.id == s.id,
                                    onClick = { selectedTarget = s },
                                    label = { Text(s.name) }
                                )
                            }
                        }

                        if (errorMsg != null) {
                            Text(errorMsg!!, color = AmpiriColors.StatusUnpaid, style = MaterialTheme.typography.bodyMedium)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            BigYellowButton(
                                text = "حفظ وإرسال",
                                icon = Icons.Default.Send,
                                onClick = {
                                    if (title.trim().isEmpty()) {
                                        errorMsg = "يرجى إدخال عنوان الإشعار"
                                        return@BigYellowButton
                                    }
                                    onSendNotification(
                                        NotificationRecord(
                                            targetSubscriberId = selectedTarget?.id,
                                            targetSubscriberName = selectedTarget?.name ?: "جميع المشتركين",
                                            title = title.trim(),
                                            body = body.trim(),
                                            type = type,
                                            isRead = false,
                                            synced = false
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1.3f)
                            )
                            OutlinedButton(
                                onClick = {
                                    val msg = buildString {
                                        appendLine("⚡ *تنبيه - ${settings.generatorName}*")
                                        appendLine("*${title.trim()}*")
                                        if (body.isNotBlank()) appendLine(body.trim())
                                        if (settings.ownerPhone.isNotBlank()) appendLine("للتواصل: ${settings.ownerPhone}")
                                    }
                                    ShareHelper.openWhatsApp(context, selectedTarget?.phone ?: "", msg)
                                },
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, AmpiriColors.WhatsAppGreen),
                                modifier = Modifier.height(54.dp)
                            ) {
                                Icon(Icons.Default.Chat, contentDescription = "واتساب", tint = AmpiriColors.WhatsAppGreen)
                            }
                        }
                    }
                }

                item {
                    HorizontalDivider(color = AmpiriColors.DividerLight)
                    Spacer(Modifier.height(4.dp))
                    Text("الإشعارات المرسلة (${notifications.size})", style = MaterialTheme.typography.titleMedium, color = AmpiriColors.NavyDeep)
                }

                if (notifications.isEmpty()) {
                    item {
                        Text("لا توجد إشعارات مرسلة بعد.", color = AmpiriColors.TextSecondary, style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    items(notifications, key = { it.id }) { n ->
                        NotificationItemCard(
                            notification = n,
                            showDelete = true,
                            onDelete = { onDeleteNotification(n.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationItemCard(
    notification: NotificationRecord,
    showDelete: Boolean = false,
    onDelete: (() -> Unit)? = null
) {
    val (icon, bg, fg) = when (notification.type) {
        NotificationType.OUTAGE -> Triple(Icons.Default.PowerOff, AmpiriColors.StatusUnpaidBg, AmpiriColors.StatusUnpaid)
        NotificationType.MAINTENANCE -> Triple(Icons.Default.Build, AmpiriColors.StatusPartialBg, AmpiriColors.StatusPartial)
        NotificationType.PAYMENT_REMINDER -> Triple(Icons.Default.Payments, AmpiriColors.YellowSoftBg, AmpiriColors.NavyDeep)
        NotificationType.GENERAL -> Triple(Icons.Default.Campaign, AmpiriColors.StatusInfoBg, AmpiriColors.StatusInfo)
    }

    Surface(
        color = AmpiriColors.BgCanvas,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, AmpiriColors.BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(notification.title, style = MaterialTheme.typography.titleMedium, color = AmpiriColors.NavyDeep, modifier = Modifier.weight(1f))
                    PillTag(notification.type.labelAr, bg, fg)
                }
                if (notification.body.isNotBlank()) {
                    Text(notification.body, style = MaterialTheme.typography.bodyMedium, color = AmpiriColors.TextPrimary)
                }
                Text(
                    text = "${notification.targetSubscriberName.ifBlank { "جميع المشتركين" }} • ${Formatters.formatDateTime(notification.createdAt)}" +
                        if (notification.synced) " • ✓ تمت المزامنة" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmpiriColors.TextMuted
                )
            }
            if (showDelete && onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "حذف", tint = AmpiriColors.StatusUnpaid.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
