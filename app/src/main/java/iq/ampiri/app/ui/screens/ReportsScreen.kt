package iq.ampiri.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import iq.ampiri.app.model.AppSettings
import iq.ampiri.app.model.ExpenseCategory
import iq.ampiri.app.model.Formatters
import iq.ampiri.app.model.MonthStats
import iq.ampiri.app.model.PaymentStatus
import iq.ampiri.app.model.SubscriberMonthSummary
import iq.ampiri.app.model.YearMonthKey
import iq.ampiri.app.ui.components.BigYellowButton
import iq.ampiri.app.ui.components.MonthSwitcherPill
import iq.ampiri.app.ui.components.SectionHeader
import iq.ampiri.app.ui.components.StatusBadge
import iq.ampiri.app.ui.theme.AmpiriColors
import iq.ampiri.app.util.ShareHelper

@Composable
fun ReportsScreen(
    settings: AppSettings,
    monthKey: YearMonthKey,
    stats: MonthStats,
    summaries: List<SubscriberMonthSummary>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val context = LocalContext.current
    val cur = settings.currencyLabel
    val unpaidList = summaries.filter { it.status != PaymentStatus.PAID }
        .sortedByDescending { it.remainingAmount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmpiriColors.BgCanvas)
    ) {
        // Header
        Surface(
            color = AmpiriColors.NavyDeep,
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("التقارير والأرباح", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text("ملخص مالي شامل جاهز للمشاركة", style = MaterialTheme.typography.labelMedium, color = AmpiriColors.TextOnNavyMuted)
                }
                MonthSwitcherPill(
                    monthKey = monthKey,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth,
                    darkSurface = true
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Profit & Loss Summary Card
            item {
                val isProfit = stats.netProfit >= 0L
                Surface(
                    color = AmpiriColors.NavyDeep,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, AmpiriColors.ElectricYellow.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (isProfit) "صافي الربح" else "صافي الخسارة",
                                    color = AmpiriColors.TextOnNavyMuted,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = Formatters.formatCurrency(stats.netProfit, cur),
                                    color = if (isProfit) AmpiriColors.ElectricYellow else Color(0xFFFF8A80),
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Icon(
                                imageVector = if (isProfit) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                contentDescription = null,
                                tint = if (isProfit) AmpiriColors.ElectricYellow else Color(0xFFFF8A80),
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

                        ReportDarkRow("إجمالي الاشتراكات المتوقعة", Formatters.formatCurrency(stats.expectedTotal, cur), Color.White)
                        ReportDarkRow("المبالغ المحصلة فعلياً", Formatters.formatCurrency(stats.collectedTotal, cur), Color(0xFF34D399))
                        ReportDarkRow("المتبقي بذمة المشتركين", Formatters.formatCurrency(stats.remainingTotal, cur), Color(0xFFFBBF24))
                        ReportDarkRow("إجمالي المصاريف (كاز وصيانة)", Formatters.formatCurrency(stats.expensesTotal, cur), Color(0xFFF87171))
                    }
                }
            }

            // Visual Bar Comparison Card
            item {
                val maxVal = maxOf(stats.expectedTotal, stats.collectedTotal, stats.expensesTotal, 1L).toFloat()
                Surface(
                    color = AmpiriColors.CardWhite,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, AmpiriColors.BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("مقارنة التحصيل والمصاريف", style = MaterialTheme.typography.titleMedium, color = AmpiriColors.NavyDeep)
                        BarComparisonRow("المحصل", stats.collectedTotal, stats.collectedTotal / maxVal, AmpiriColors.StatusPaid, cur)
                        BarComparisonRow("المتبقي", stats.remainingTotal, stats.remainingTotal / maxVal, AmpiriColors.StatusPartial, cur)
                        BarComparisonRow("المصاريف", stats.expensesTotal, stats.expensesTotal / maxVal, AmpiriColors.StatusUnpaid, cur)
                    }
                }
            }

            // Expenses Breakdown by Category
            item {
                Surface(
                    color = AmpiriColors.CardWhite,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, AmpiriColors.BorderLight),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("تفصيل المصاريف", style = MaterialTheme.typography.titleMedium, color = AmpiriColors.NavyDeep)
                        if (stats.expensesTotal == 0L) {
                            Text("لا توجد مصاريف مسجلة في هذا الشهر.", style = MaterialTheme.typography.bodyMedium, color = AmpiriColors.TextSecondary)
                        } else {
                            ExpenseCategory.entries.forEach { cat ->
                                val amount = stats.expensesByCategory[cat] ?: 0L
                                if (amount > 0L) {
                                    val ratio = amount.toFloat() / stats.expensesTotal.toFloat()
                                    val barColor = when (cat) {
                                        ExpenseCategory.DIESEL -> AmpiriColors.NavyDeep
                                        ExpenseCategory.MAINTENANCE -> AmpiriColors.StatusPartial
                                        ExpenseCategory.OIL -> AmpiriColors.StatusInfo
                                        ExpenseCategory.SALARIES -> AmpiriColors.StatusPaid
                                        ExpenseCategory.OTHER -> Color(0xFF64748B)
                                    }
                                    BarComparisonRow(
                                        "${cat.labelAr} (${(ratio * 100).toInt()}%)",
                                        amount,
                                        ratio,
                                        barColor,
                                        cur
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Operational KPIs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiSmallBox("المشتركون", stats.activeSubscribers.toString(), Modifier.weight(1f))
                    KpiSmallBox("الأمبيرات", stats.totalAmps.toString(), Modifier.weight(1f))
                    KpiSmallBox("نسبة التحصيل", "${(stats.collectionRatio * 100).toInt()}%", Modifier.weight(1f))
                }
            }

            // Share Report Button
            item {
                BigYellowButton(
                    text = "مشاركة التقرير الشهري عبر واتساب",
                    icon = Icons.Default.Share,
                    onClick = {
                        val txt = ShareHelper.buildMonthlyReportText(settings, stats, unpaidList)
                        ShareHelper.shareText(context, txt, "مشاركة التقرير الشهري")
                    }
                )
            }

            // Unpaid Subscribers List
            item {
                SectionHeader(title = "قائمة المتأخرين (${unpaidList.size})")
            }

            if (unpaidList.isEmpty()) {
                item {
                    Surface(
                        color = AmpiriColors.StatusPaidBg,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "ممتاز! جميع المشتركين سددوا اشتراكات هذا الشهر بالكامل 🎉",
                            color = AmpiriColors.StatusPaid,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(unpaidList, key = { it.subscriber.id }) { s ->
                    Surface(
                        color = AmpiriColors.CardWhite,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, AmpiriColors.BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    s.subscriber.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AmpiriColors.NavyDeep,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${s.subscriber.amps} أمبير • ${s.subscriber.lineType.labelAr}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmpiriColors.TextSecondary
                                    )
                                    StatusBadge(s.status)
                                }
                            }
                            Text(
                                Formatters.formatCurrency(s.remainingAmount, cur),
                                style = MaterialTheme.typography.titleMedium,
                                color = AmpiriColors.StatusUnpaid,
                                fontWeight = FontWeight.ExtraBold
                            )
                            IconButton(
                                onClick = {
                                    val txt = ShareHelper.buildReminderText(settings, s, monthKey)
                                    ShareHelper.openWhatsApp(context, s.subscriber.phone, txt)
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Default.Chat, contentDescription = "تذكير واتساب", tint = AmpiriColors.WhatsAppGreen)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportDarkRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = AmpiriColors.TextOnNavyMuted, style = MaterialTheme.typography.bodyMedium)
        Text(value, color = valueColor, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BarComparisonRow(
    label: String,
    amount: Long,
    ratio: Float,
    color: Color,
    currency: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = AmpiriColors.NavyDeep)
            Text(Formatters.formatCurrency(amount, currency), style = MaterialTheme.typography.labelLarge, color = color, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { ratio.coerceIn(0f, 1f) },
            color = color,
            trackColor = color.copy(alpha = 0.14f),
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
        )
    }
}

@Composable
private fun KpiSmallBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = AmpiriColors.CardWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, AmpiriColors.BorderLight),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = AmpiriColors.NavyDeep)
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = AmpiriColors.TextSecondary)
        }
    }
}
