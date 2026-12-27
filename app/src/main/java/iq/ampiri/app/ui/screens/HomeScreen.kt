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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import iq.ampiri.app.model.AppSettings
import iq.ampiri.app.model.FaultRecord
import iq.ampiri.app.model.FaultStatus
import iq.ampiri.app.model.Formatters
import iq.ampiri.app.model.MonthStats
import iq.ampiri.app.model.PaymentRecord
import iq.ampiri.app.model.PaymentStatus
import iq.ampiri.app.model.YearMonthKey
import iq.ampiri.app.ui.components.AmpiriLogo
import iq.ampiri.app.ui.components.MonthSwitcherPill
import iq.ampiri.app.ui.components.PillTag
import iq.ampiri.app.ui.components.QuickActionTile
import iq.ampiri.app.ui.components.SectionHeader
import iq.ampiri.app.ui.theme.AmpiriColors

@Composable
fun HomeScreen(
    settings: AppSettings,
    monthKey: YearMonthKey,
    stats: MonthStats,
    recentPayments: List<PaymentRecord>,
    openFaults: List<FaultRecord>,
    unsyncedCount: Int,
    isSyncing: Boolean = false,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit = {},
    onSyncNow: () -> Unit = {},
    onLockApp: () -> Unit,
    onFilterSubscribers: (PaymentStatus?) -> Unit,
    onQuickRecordPayment: () -> Unit,
    onQuickAddSubscriber: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onQuickAddFault: () -> Unit,
    onOpenPaymentsTab: () -> Unit,
    onOpenFaultsTab: () -> Unit
) {
    val cur = settings.currencyLabel

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AmpiriColors.BgCanvas),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Navy Hero Top Header + Net Profit Summary Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(AmpiriColors.NavyDark, AmpiriColors.NavyDeep, Color(0xFF142E57))
                        ),
                        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Brand Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            AmpiriLogo(size = 44.dp, showGlowRing = false)
                            Column {
                                Text(
                                    text = "أمبيري",
                                    color = AmpiriColors.ElectricYellow,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = settings.generatorName,
                                    color = AmpiriColors.TextOnNavyMuted,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onOpenNotifications) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "إشعارات الإطفاء والصيانة",
                                    tint = AmpiriColors.ElectricYellow
                                )
                            }
                            if (settings.hasPin) {
                                IconButton(onClick = onLockApp) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "قفل التطبيق",
                                        tint = AmpiriColors.TextOnNavyMuted
                                    )
                                }
                            }
                            IconButton(onClick = onOpenSettings) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "الإعدادات",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    // Month Selector + Interactive Cloud Sync pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MonthSwitcherPill(
                            monthKey = monthKey,
                            onPrevious = onPreviousMonth,
                            onNext = onNextMonth,
                            darkSurface = true
                        )
                        Surface(
                            color = if (settings.isSignedInCloud) AmpiriColors.ElectricYellow.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.09f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.clickable(onClick = onSyncNow)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        isSyncing -> Icons.Default.Sync
                                        settings.isSignedInCloud && unsyncedCount == 0 -> Icons.Default.CloudDone
                                        settings.isSignedInCloud -> Icons.Default.Sync
                                        else -> Icons.Default.WifiOff
                                    },
                                    contentDescription = null,
                                    tint = AmpiriColors.ElectricYellow,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = when {
                                        isSyncing -> "يزامن..."
                                        settings.isSignedInCloud && unsyncedCount == 0 -> "متزامن"
                                        settings.isSignedInCloud -> "مزامنة ($unsyncedCount)"
                                        else -> "محلي (${unsyncedCount})"
                                    },
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    // Main Financial Hero Card
                    Surface(
                        color = AmpiriColors.NavyCard,
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, AmpiriColors.ElectricYellow.copy(alpha = 0.30f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column {
                                    Text(
                                        text = "صافي الربح هذا الشهر",
                                        color = AmpiriColors.TextOnNavyMuted,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Text(
                                        text = Formatters.formatCurrency(stats.netProfit, cur),
                                        color = if (stats.netProfit >= 0) AmpiriColors.ElectricYellow else Color(0xFFFF8A80),
                                        fontSize = 27.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Surface(
                                    color = AmpiriColors.ElectricYellow.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ElectricBolt,
                                            contentDescription = null,
                                            tint = AmpiriColors.ElectricYellow,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "${stats.totalAmps} أمبير",
                                            color = AmpiriColors.ElectricYellow,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Collection Progress
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "نسبة التحصيل: ${(stats.collectionRatio * 100).toInt()}%",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                    Text(
                                        text = "المتوقع: ${Formatters.formatCurrency(stats.expectedTotal, cur)}",
                                        color = AmpiriColors.TextOnNavyMuted,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { stats.collectionRatio.coerceIn(0f, 1f) },
                                    color = AmpiriColors.ElectricYellow,
                                    trackColor = Color.White.copy(alpha = 0.14f),
                                    strokeCap = StrokeCap.Round,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(9.dp)
                                )
                            }

                            // 3 Metrics Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HeroMiniMetric(
                                    label = "المحصل",
                                    value = Formatters.formatAmount(stats.collectedTotal),
                                    valueColor = Color(0xFF34D399),
                                    modifier = Modifier.weight(1f)
                                )
                                HeroMiniMetric(
                                    label = "المتبقي",
                                    value = Formatters.formatAmount(stats.remainingTotal),
                                    valueColor = Color(0xFFFBBF24),
                                    modifier = Modifier.weight(1f)
                                )
                                HeroMiniMetric(
                                    label = "المصاريف",
                                    value = Formatters.formatAmount(stats.expensesTotal),
                                    valueColor = Color(0xFFF87171),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Paid / Partial / Unpaid Status Jump Cards
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatusCountCard(
                    title = "دفع",
                    count = stats.paidCount,
                    bg = AmpiriColors.StatusPaidBg,
                    fg = AmpiriColors.StatusPaid,
                    icon = Icons.Default.CheckCircle,
                    onClick = { onFilterSubscribers(PaymentStatus.PAID) },
                    modifier = Modifier.weight(1f)
                )
                StatusCountCard(
                    title = "جزئي",
                    count = stats.partialCount,
                    bg = AmpiriColors.StatusPartialBg,
                    fg = AmpiriColors.StatusPartial,
                    icon = Icons.Default.HourglassTop,
                    onClick = { onFilterSubscribers(PaymentStatus.PARTIAL) },
                    modifier = Modifier.weight(1f)
                )
                StatusCountCard(
                    title = "لم يدفع",
                    count = stats.unpaidCount,
                    bg = AmpiriColors.StatusUnpaidBg,
                    fg = AmpiriColors.StatusUnpaid,
                    icon = Icons.Default.ReportProblem,
                    onClick = { onFilterSubscribers(PaymentStatus.UNPAID) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Actions Grid (Large Clear Buttons)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SectionHeader(title = "إجراءات سريعة")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = "تسجيل دفعة",
                        subtitle = "حساب تلقائي + وصل واتساب",
                        icon = Icons.Default.Payments,
                        highlighted = true,
                        onClick = onQuickRecordPayment,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "إضافة مشترك",
                        subtitle = "${stats.activeSubscribers} مشترك نشط",
                        icon = Icons.Default.PersonAdd,
                        onClick = onQuickAddSubscriber,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = "إضافة مصروف",
                        subtitle = "كاز، دهن، صيانة",
                        icon = Icons.Default.LocalGasStation,
                        onClick = onQuickAddExpense,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "تسجيل عطل",
                        subtitle = "${stats.openFaultsCount} أعطال مفتوحة",
                        icon = Icons.Default.Build,
                        onClick = onQuickAddFault,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Active Line Prices strip
        item {
            Surface(
                color = AmpiriColors.CardWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, AmpiriColors.BorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onOpenSettings)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Default.ElectricBolt,
                            contentDescription = null,
                            tint = AmpiriColors.StatusPartial,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "أسعار الأمبير:",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmpiriColors.NavyDeep
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillTag(
                            text = "عادي: ${Formatters.formatAmount(settings.standardPricePerAmp)}",
                            backgroundColor = AmpiriColors.StatusInfoBg,
                            contentColor = AmpiriColors.StatusInfo
                        )
                        PillTag(
                            text = "ذهبي: ${Formatters.formatAmount(settings.goldPricePerAmp)}",
                            backgroundColor = AmpiriColors.YellowSoftBg,
                            contentColor = AmpiriColors.NavyDeep
                        )
                    }
                }
            }
        }

        // Open Faults Highlight (if any)
        if (openFaults.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeader(
                        title = "أعطال بحاجة للمتابعة (${openFaults.size})",
                        actionText = "عرض الكل",
                        onActionClick = onOpenFaultsTab
                    )
                    openFaults.take(2).forEach { fault ->
                        Surface(
                            color = AmpiriColors.CardWhite,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, AmpiriColors.StatusUnpaid.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenFaultsTab)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(AmpiriColors.StatusUnpaidBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ReportProblem,
                                        contentDescription = null,
                                        tint = AmpiriColors.StatusUnpaid,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = fault.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AmpiriColors.NavyDeep,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${fault.subscriberName.ifBlank { "الخط العام" }} • ${Formatters.formatDateTime(fault.reportedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmpiriColors.TextSecondary
                                    )
                                }
                                PillTag(
                                    text = fault.status.labelAr,
                                    backgroundColor = if (fault.status == FaultStatus.OPEN) AmpiriColors.StatusUnpaidBg else AmpiriColors.StatusPartialBg,
                                    contentColor = if (fault.status == FaultStatus.OPEN) AmpiriColors.StatusUnpaid else AmpiriColors.StatusPartial
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Payments
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeader(
                    title = "آخر الدفعات المسجلة",
                    actionText = "سجل الدفعات",
                    onActionClick = onOpenPaymentsTab
                )
            }
        }

        if (recentPayments.isEmpty()) {
            item {
                Surface(
                    color = AmpiriColors.CardWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AmpiriColors.BorderLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "لا توجد دفعات مسجلة في هذا الشهر بعد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmpiriColors.TextSecondary,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(recentPayments.take(4), key = { it.id }) { payment ->
                Surface(
                    color = AmpiriColors.CardWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AmpiriColors.BorderLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(AmpiriColors.StatusPaidBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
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
                                text = "${payment.ampsSnapshot} أمبير • ${Formatters.formatDateTime(payment.paidAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmpiriColors.TextSecondary
                            )
                        }
                        Text(
                            text = Formatters.formatCurrency(payment.amountPaid, cur),
                            style = MaterialTheme.typography.titleMedium,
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
private fun HeroMiniMetric(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.06f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                color = AmpiriColors.TextOnNavyMuted,
                style = MaterialTheme.typography.labelSmall
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                color = valueColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatusCountCard(
    title: String,
    count: Int,
    bg: Color,
    fg: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = AmpiriColors.CardWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, AmpiriColors.BorderLight),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            }
            Text(
                text = count.toString(),
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = AmpiriColors.NavyDeep
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = fg
            )
        }
    }
}
