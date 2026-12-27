package iq.ampiri.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import iq.ampiri.app.model.AppSettings
import iq.ampiri.app.model.ExpenseCategory
import iq.ampiri.app.model.Formatters
import iq.ampiri.app.model.MonthStats
import iq.ampiri.app.model.PaymentRecord
import iq.ampiri.app.model.SubscriberMonthSummary
import iq.ampiri.app.model.YearMonthKey

object ShareHelper {

    fun normalizeIraqPhone(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return when {
            digits.startsWith("00") -> digits.removePrefix("00")
            digits.startsWith("964") -> digits
            digits.startsWith("0") && digits.length >= 10 -> "964${digits.substring(1)}"
            digits.startsWith("7") && digits.length == 10 -> "964$digits"
            else -> digits
        }
    }

    fun buildPaymentReceiptText(
        settings: AppSettings,
        payment: PaymentRecord,
        totalPaidThisMonth: Long
    ): String {
        val remaining = (payment.expectedAmountSnapshot - totalPaidThisMonth).coerceAtLeast(0L)
        val monthLabel = YearMonthKey.parse(payment.monthKey).shortLabelAr()
        val cur = settings.currencyLabel
        return buildString {
            appendLine("⚡ *وصل قبض - ${settings.generatorName}*")
            appendLine("━━━━━━━━━━━━━━━━")
            if (payment.receiptNumber.isNotBlank()) {
                appendLine("رقم الوصل: ${payment.receiptNumber}")
            }
            appendLine("المشترك: ${payment.subscriberName}")
            appendLine("الشهر: $monthLabel")
            appendLine("الاشتراك: ${payment.ampsSnapshot} أمبير (${payment.lineTypeSnapshot.labelAr})")
            appendLine("سعر الأمبير: ${Formatters.formatCurrency(payment.unitPriceSnapshot, cur)}")
            appendLine("المبلغ الشهري: ${Formatters.formatCurrency(payment.expectedAmountSnapshot, cur)}")
            appendLine("━━━━━━━━━━━━━━━━")
            appendLine("✅ المبلغ المدفوع الآن: *${Formatters.formatCurrency(payment.amountPaid, cur)}*")
            appendLine("إجمالي المدفوع للشهر: ${Formatters.formatCurrency(totalPaidThisMonth, cur)}")
            if (remaining > 0L) {
                appendLine("⏳ المتبقي بذمة المشترك: ${Formatters.formatCurrency(remaining, cur)}")
            } else {
                appendLine("الحالة: مدفوع بالكامل شكراً لكم")
            }
            appendLine("التاريخ: ${Formatters.formatDateTime(payment.paidAt)}")
            if (payment.note.isNotBlank()) {
                appendLine("ملاحظة: ${payment.note}")
            }
            if (settings.ownerPhone.isNotBlank()) {
                appendLine("للاستفسار: ${settings.ownerPhone}")
            }
            appendLine("━━━━━━━━━━━━━━━━")
            append("تم الإصدار عبر تطبيق أمبيري ⚡")
        }
    }

    fun buildReminderText(
        settings: AppSettings,
        summary: SubscriberMonthSummary,
        monthKey: YearMonthKey
    ): String {
        val cur = settings.currencyLabel
        val sub = summary.subscriber
        return buildString {
            appendLine("السلام عليكم ${sub.name}،")
            appendLine("تذكير لطيف باشتراك *${settings.generatorName}* لشهر ${monthKey.shortLabelAr()}:")
            appendLine("• عدد الأمبيرات: ${sub.amps} أمبير (${sub.lineType.labelAr})")
            if (sub.breakerNumber.isNotBlank()) {
                appendLine("• رقم الجوزة: ${sub.breakerNumber}")
            }
            appendLine("• المبلغ الشهري: ${Formatters.formatCurrency(summary.expectedAmount, cur)}")
            if (summary.paidAmount > 0L) {
                appendLine("• المدفوع سابقاً: ${Formatters.formatCurrency(summary.paidAmount, cur)}")
            }
            appendLine("• *المتبقي المطلوب: ${Formatters.formatCurrency(summary.remainingAmount, cur)}*")
            if (settings.ownerPhone.isNotBlank()) {
                appendLine("للتواصل: ${settings.ownerPhone}")
            }
            append("شكراً لتعاونكم ⚡")
        }
    }

    fun buildMonthlyReportText(
        settings: AppSettings,
        stats: MonthStats,
        unpaidList: List<SubscriberMonthSummary>
    ): String {
        val cur = settings.currencyLabel
        return buildString {
            appendLine("📊 *التقرير الشهري - ${settings.generatorName}*")
            appendLine("الشهر: ${stats.monthKey.shortLabelAr()}")
            appendLine("━━━━━━━━━━━━━━━━")
            appendLine("👥 عدد المشتركين: ${stats.activeSubscribers} (${stats.totalAmps} أمبير)")
            appendLine("💰 إجمالي المتوقع: ${Formatters.formatCurrency(stats.expectedTotal, cur)}")
            appendLine("✅ المحصل: ${Formatters.formatCurrency(stats.collectedTotal, cur)} (${(stats.collectionRatio * 100).toInt()}%)")
            appendLine("⏳ المتبقي: ${Formatters.formatCurrency(stats.remainingTotal, cur)}")
            appendLine("━━━━━━━━━━━━━━━━")
            appendLine("🧾 المصاريف: ${Formatters.formatCurrency(stats.expensesTotal, cur)}")
            ExpenseCategory.entries.forEach { cat ->
                val amt = stats.expensesByCategory[cat] ?: 0L
                if (amt > 0L) {
                    appendLine("  - ${cat.labelAr}: ${Formatters.formatCurrency(amt, cur)}")
                }
            }
            appendLine("━━━━━━━━━━━━━━━━")
            val profitLabel = if (stats.netProfit >= 0L) "📈 صافي الربح" else "📉 صافي الخسارة"
            appendLine("$profitLabel: *${Formatters.formatCurrency(stats.netProfit, cur)}*")
            appendLine("الحالة: دفع (${stats.paidCount}) | جزئي (${stats.partialCount}) | لم يدفع (${stats.unpaidCount})")
            if (unpaidList.isNotEmpty()) {
                appendLine()
                appendLine("قائمة المتأخرين:")
                unpaidList.take(25).forEach { s ->
                    appendLine("• ${s.subscriber.name} (${s.subscriber.amps}A): ${Formatters.formatCurrency(s.remainingAmount, cur)}")
                }
            }
            appendLine("━━━━━━━━━━━━━━━━")
            append("تقرير تطبيق أمبيري ⚡")
        }
    }

    fun openWhatsApp(context: Context, rawPhone: String, message: String) {
        val normalized = normalizeIraqPhone(rawPhone)
        val encoded = Uri.encode(message)
        val uri = if (normalized.isNotEmpty()) {
            Uri.parse("https://wa.me/$normalized?text=$encoded")
        } else {
            Uri.parse("https://api.whatsapp.com/send?text=$encoded")
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            shareText(context, message, "إرسال عبر")
        }
    }

    fun shareText(context: Context, text: String, chooserTitle: String = "مشاركة") {
        try {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, "تعذر فتح تطبيق المشاركة", Toast.LENGTH_SHORT).show()
        }
    }

    fun dialPhone(context: Context, rawPhone: String) {
        val clean = rawPhone.trim()
        if (clean.isEmpty()) {
            Toast.makeText(context, "لا يوجد رقم هاتف مسجل", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "تعذر فتح تطبيق الاتصال", Toast.LENGTH_SHORT).show()
        }
    }
}
