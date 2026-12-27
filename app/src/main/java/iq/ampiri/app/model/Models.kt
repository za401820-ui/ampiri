package iq.ampiri.app.model

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale

enum class LineType(val code: String, val labelAr: String) {
    STANDARD("standard", "خط عادي"),
    GOLD("gold", "خط ذهبي");

    companion object {
        fun fromCode(code: String?): LineType =
            entries.firstOrNull { it.code == code } ?: STANDARD
    }
}

enum class PaymentStatus(val labelAr: String) {
    PAID("دفع"),
    PARTIAL("جزئي"),
    UNPAID("لم يدفع")
}

enum class ExpenseCategory(val code: String, val labelAr: String) {
    DIESEL("diesel", "كاز"),
    OIL("oil", "دهن وفلاتر"),
    MAINTENANCE("maintenance", "صيانة"),
    SALARIES("salaries", "رواتب"),
    OTHER("other", "أخرى");

    companion object {
        fun fromCode(code: String?): ExpenseCategory =
            entries.firstOrNull { it.code == code } ?: OTHER
    }
}

enum class FaultStatus(val code: String, val labelAr: String) {
    OPEN("open", "مفتوح"),
    IN_PROGRESS("in_progress", "قيد الإصلاح"),
    RESOLVED("resolved", "تم الإصلاح");

    companion object {
        fun fromCode(code: String?): FaultStatus =
            entries.firstOrNull { it.code == code } ?: OPEN
    }
}

enum class FaultPriority(val code: String, val labelAr: String) {
    URGENT("urgent", "عاجل"),
    NORMAL("normal", "عادي");

    companion object {
        fun fromCode(code: String?): FaultPriority =
            entries.firstOrNull { it.code == code } ?: NORMAL
    }
}

enum class UserRole(val code: String, val labelAr: String) {
    OWNER("owner", "صاحب المولدة"),
    SUBSCRIBER("subscriber", "مشترك");

    companion object {
        fun fromCode(code: String?): UserRole =
            entries.firstOrNull { it.code == code } ?: OWNER
    }
}

enum class NotificationType(val code: String, val labelAr: String) {
    OUTAGE("outage", "انقطاع / إطفاء"),
    MAINTENANCE("maintenance", "صيانة"),
    PAYMENT_REMINDER("payment_reminder", "تذكير دفع"),
    GENERAL("general", "إعلان عام");

    companion object {
        fun fromCode(code: String?): NotificationType =
            entries.firstOrNull { it.code == code } ?: GENERAL
    }
}

data class YearMonthKey(val year: Int, val month: Int) : Comparable<YearMonthKey> {
    fun storageKey(): String = String.format(Locale.US, "%04d-%02d", year, month)

    fun labelAr(): String {
        val names = listOf(
            "كانون الثاني", "شباط", "آذار", "نيسان",
            "أيار", "حزيران", "تموز", "آب",
            "أيلول", "تشرين الأول", "تشرين الثاني", "كانون الأول"
        )
        val monthName = names.getOrElse(month - 1) { month.toString() }
        return "$monthName $year"
    }

    fun shortLabelAr(): String {
        val names = listOf(
            "يناير", "فبراير", "مارس", "أبريل",
            "مايو", "يونيو", "يوليو", "أغسطس",
            "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
        )
        return "${names.getOrElse(month - 1) { month.toString() }} $year"
    }

    fun previous(): YearMonthKey =
        if (month == 1) YearMonthKey(year - 1, 12) else YearMonthKey(year, month - 1)

    fun next(): YearMonthKey =
        if (month == 12) YearMonthKey(year + 1, 1) else YearMonthKey(year, month + 1)

    override fun compareTo(other: YearMonthKey): Int =
        compareValuesBy(this, other, { it.year }, { it.month })

    companion object {
        fun current(): YearMonthKey {
            val cal = Calendar.getInstance()
            return YearMonthKey(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
        }

        fun parse(key: String): YearMonthKey {
            val parts = key.split("-")
            return if (parts.size == 2) {
                YearMonthKey(
                    parts[0].toIntOrNull() ?: current().year,
                    (parts[1].toIntOrNull() ?: current().month).coerceIn(1, 12)
                )
            } else {
                current()
            }
        }
    }
}

data class AppSettings(
    val generatorName: String = "مولدة أمبيري الأهلية",
    val ownerPhone: String = "",
    val standardPricePerAmp: Long = 10_000L,
    val goldPricePerAmp: Long = 15_000L,
    val currencyLabel: String = "د.ع",
    val pinCode: String = "",
    val setupCompleted: Boolean = false,
    val userRole: UserRole = UserRole.OWNER,
    val supabaseUrl: String = "",
    val supabaseAnonKey: String = "",
    val authToken: String = "",
    val authRefreshToken: String = "",
    val authUserId: String = "",
    val authEmail: String = "",
    val generatorCloudId: String = "",
    val joinCode: String = "AMP482",
    val lastSyncAt: Long = 0L,
    val linkedSubscriberId: Long? = null,
    val linkedSubscriberCloudId: String = ""
) {
    val hasPin: Boolean get() = pinCode.length == 4
    val isSupabaseConfigured: Boolean get() = supabaseUrl.startsWith("https://") && supabaseAnonKey.length > 20
    val isSignedInCloud: Boolean get() = isSupabaseConfigured && authToken.isNotBlank() && authUserId.isNotBlank()

    fun priceFor(lineType: LineType): Long =
        when (lineType) {
            LineType.STANDARD -> standardPricePerAmp
            LineType.GOLD -> goldPricePerAmp
        }
}

data class Subscriber(
    val id: Long = 0L,
    val name: String,
    val phone: String,
    val amps: Int,
    val lineType: LineType = LineType.STANDARD,
    val breakerNumber: String = "",
    val address: String = "",
    val notes: String = "",
    val customMonthlyAmount: Long? = null,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun expectedAmount(settings: AppSettings): Long =
        customMonthlyAmount ?: (amps.toLong() * settings.priceFor(lineType))
}

data class PaymentRecord(
    val id: Long = 0L,
    val subscriberId: Long,
    val subscriberName: String,
    val subscriberPhone: String,
    val monthKey: String,
    val amountPaid: Long,
    val expectedAmountSnapshot: Long,
    val ampsSnapshot: Int,
    val lineTypeSnapshot: LineType,
    val unitPriceSnapshot: Long,
    val paidAt: Long = System.currentTimeMillis(),
    val note: String = "",
    val receiptNumber: String = "",
    val synced: Boolean = false
)

data class ExpenseRecord(
    val id: Long = 0L,
    val monthKey: String,
    val category: ExpenseCategory,
    val title: String,
    val amount: Long,
    val liters: Double? = null,
    val expenseAt: Long = System.currentTimeMillis(),
    val note: String = "",
    val synced: Boolean = false
)

data class FaultRecord(
    val id: Long = 0L,
    val subscriberId: Long? = null,
    val subscriberName: String = "",
    val subscriberPhone: String = "",
    val title: String,
    val description: String = "",
    val priority: FaultPriority = FaultPriority.NORMAL,
    val status: FaultStatus = FaultStatus.OPEN,
    val reportedAt: Long = System.currentTimeMillis(),
    val resolvedAt: Long? = null,
    val synced: Boolean = false
)

data class NotificationRecord(
    val id: Long = 0L,
    val cloudId: String = "",
    val targetSubscriberId: Long? = null,
    val targetSubscriberName: String = "",
    val title: String,
    val body: String = "",
    val type: NotificationType = NotificationType.GENERAL,
    val scheduledAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val synced: Boolean = false
)

data class SubscriberMonthSummary(
    val subscriber: Subscriber,
    val expectedAmount: Long,
    val paidAmount: Long,
    val remainingAmount: Long,
    val status: PaymentStatus
)

data class MonthStats(
    val monthKey: YearMonthKey,
    val activeSubscribers: Int,
    val totalAmps: Int,
    val expectedTotal: Long,
    val collectedTotal: Long,
    val remainingTotal: Long,
    val expensesTotal: Long,
    val netProfit: Long,
    val paidCount: Int,
    val partialCount: Int,
    val unpaidCount: Int,
    val openFaultsCount: Int,
    val collectionRatio: Float,
    val expensesByCategory: Map<ExpenseCategory, Long>
)

object Formatters {
    private val symbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
    }
    private val moneyFormat = DecimalFormat("#,##0", symbols)

    fun formatAmount(amount: Long): String = moneyFormat.format(amount)

    fun formatCurrency(amount: Long, currency: String = "د.ع"): String =
        "${moneyFormat.format(amount)} $currency"

    fun formatDate(timestampMs: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMs }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        return String.format(Locale.US, "%04d/%02d/%02d", year, month, day)
    }

    fun formatDateTime(timestampMs: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMs }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH) + 1
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val period = if (hour24 < 12) "ص" else "م"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.US, "%02d/%02d - %02d:%02d %s", day, month, hour12, minute, period)
    }

    fun buildReceiptNumber(id: Long, monthKey: String): String {
        val compact = monthKey.replace("-", "")
        return "AM-$compact-${String.format(Locale.US, "%04d", id)}"
    }
}
