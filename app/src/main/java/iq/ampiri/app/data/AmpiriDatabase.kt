package iq.ampiri.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import iq.ampiri.app.model.AppSettings
import iq.ampiri.app.model.ExpenseCategory
import iq.ampiri.app.model.ExpenseRecord
import iq.ampiri.app.model.FaultPriority
import iq.ampiri.app.model.FaultRecord
import iq.ampiri.app.model.FaultStatus
import iq.ampiri.app.model.Formatters
import iq.ampiri.app.model.LineType
import iq.ampiri.app.model.NotificationRecord
import iq.ampiri.app.model.NotificationType
import iq.ampiri.app.model.PaymentRecord
import iq.ampiri.app.model.Subscriber
import iq.ampiri.app.model.UserRole
import iq.ampiri.app.model.YearMonthKey

class AmpiriDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE settings (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                generator_name TEXT NOT NULL,
                owner_phone TEXT NOT NULL DEFAULT '',
                standard_price INTEGER NOT NULL DEFAULT 10000,
                gold_price INTEGER NOT NULL DEFAULT 15000,
                currency_label TEXT NOT NULL DEFAULT 'د.ع',
                pin_code TEXT NOT NULL DEFAULT '',
                setup_completed INTEGER NOT NULL DEFAULT 0,
                user_role TEXT NOT NULL DEFAULT 'owner',
                supabase_url TEXT NOT NULL DEFAULT '',
                supabase_anon_key TEXT NOT NULL DEFAULT '',
                auth_token TEXT NOT NULL DEFAULT '',
                auth_refresh_token TEXT NOT NULL DEFAULT '',
                auth_user_id TEXT NOT NULL DEFAULT '',
                auth_email TEXT NOT NULL DEFAULT '',
                generator_cloud_id TEXT NOT NULL DEFAULT '',
                join_code TEXT NOT NULL DEFAULT 'AMP482',
                last_sync_at INTEGER NOT NULL DEFAULT 0,
                linked_subscriber_id INTEGER,
                linked_subscriber_cloud_id TEXT NOT NULL DEFAULT '',
                updated_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE subscribers (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                cloud_id TEXT NOT NULL DEFAULT '',
                name TEXT NOT NULL,
                phone TEXT NOT NULL DEFAULT '',
                amps INTEGER NOT NULL DEFAULT 5,
                line_type TEXT NOT NULL DEFAULT 'standard',
                breaker_number TEXT NOT NULL DEFAULT '',
                address TEXT NOT NULL DEFAULT '',
                notes TEXT NOT NULL DEFAULT '',
                custom_monthly_amount INTEGER,
                is_active INTEGER NOT NULL DEFAULT 1,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                synced INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE payments (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                cloud_id TEXT NOT NULL DEFAULT '',
                subscriber_id INTEGER NOT NULL,
                subscriber_name TEXT NOT NULL,
                subscriber_phone TEXT NOT NULL DEFAULT '',
                month_key TEXT NOT NULL,
                amount_paid INTEGER NOT NULL,
                expected_amount_snapshot INTEGER NOT NULL,
                amps_snapshot INTEGER NOT NULL,
                line_type_snapshot TEXT NOT NULL,
                unit_price_snapshot INTEGER NOT NULL,
                paid_at INTEGER NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                receipt_number TEXT NOT NULL DEFAULT '',
                updated_at INTEGER NOT NULL,
                synced INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_payments_month ON payments(month_key)")
        db.execSQL("CREATE INDEX idx_payments_sub ON payments(subscriber_id, month_key)")

        db.execSQL(
            """
            CREATE TABLE expenses (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                cloud_id TEXT NOT NULL DEFAULT '',
                month_key TEXT NOT NULL,
                category TEXT NOT NULL,
                title TEXT NOT NULL,
                amount INTEGER NOT NULL,
                liters REAL,
                expense_at INTEGER NOT NULL,
                note TEXT NOT NULL DEFAULT '',
                updated_at INTEGER NOT NULL,
                synced INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_expenses_month ON expenses(month_key)")

        db.execSQL(
            """
            CREATE TABLE faults (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                cloud_id TEXT NOT NULL DEFAULT '',
                subscriber_id INTEGER,
                subscriber_name TEXT NOT NULL DEFAULT '',
                subscriber_phone TEXT NOT NULL DEFAULT '',
                title TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                priority TEXT NOT NULL DEFAULT 'normal',
                status TEXT NOT NULL DEFAULT 'open',
                reported_at INTEGER NOT NULL,
                resolved_at INTEGER,
                updated_at INTEGER NOT NULL,
                synced INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        createNotificationsTable(db)
        insertDefaultSettings(db)
        seedDemoData(db)
    }

    private fun createNotificationsTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS notifications (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                cloud_id TEXT NOT NULL DEFAULT '',
                target_subscriber_id INTEGER,
                target_subscriber_name TEXT NOT NULL DEFAULT '',
                title TEXT NOT NULL,
                body TEXT NOT NULL DEFAULT '',
                type TEXT NOT NULL DEFAULT 'general',
                scheduled_at INTEGER,
                created_at INTEGER NOT NULL,
                is_read INTEGER NOT NULL DEFAULT 0,
                synced INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            val settingsCols = listOf(
                "user_role TEXT NOT NULL DEFAULT 'owner'",
                "supabase_url TEXT NOT NULL DEFAULT ''",
                "supabase_anon_key TEXT NOT NULL DEFAULT ''",
                "auth_token TEXT NOT NULL DEFAULT ''",
                "auth_refresh_token TEXT NOT NULL DEFAULT ''",
                "auth_user_id TEXT NOT NULL DEFAULT ''",
                "auth_email TEXT NOT NULL DEFAULT ''",
                "generator_cloud_id TEXT NOT NULL DEFAULT ''",
                "join_code TEXT NOT NULL DEFAULT 'AMP482'",
                "last_sync_at INTEGER NOT NULL DEFAULT 0",
                "linked_subscriber_id INTEGER",
                "linked_subscriber_cloud_id TEXT NOT NULL DEFAULT ''"
            )
            settingsCols.forEach { def ->
                try { db.execSQL("ALTER TABLE settings ADD COLUMN $def") } catch (_: Exception) {}
            }
            listOf("subscribers", "payments", "expenses", "faults").forEach { table ->
                try { db.execSQL("ALTER TABLE $table ADD COLUMN cloud_id TEXT NOT NULL DEFAULT ''") } catch (_: Exception) {}
            }
            createNotificationsTable(db)
            seedDemoNotifications(db)
        }
    }

    private fun insertDefaultSettings(db: SQLiteDatabase) {
        val values = ContentValues().apply {
            put("id", 1)
            put("generator_name", "مولدة النور الأهلية")
            put("owner_phone", "")
            put("standard_price", 10_000L)
            put("gold_price", 15_000L)
            put("currency_label", "د.ع")
            put("pin_code", "")
            put("setup_completed", 0)
            put("user_role", UserRole.OWNER.code)
            put("join_code", generateLocalJoinCode())
            put("updated_at", System.currentTimeMillis())
        }
        db.insertWithOnConflict("settings", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun generateLocalJoinCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString {
            repeat(6) { append(chars.random()) }
        }
    }

    fun getSettings(): AppSettings {
        val db = readableDatabase
        db.rawQuery("SELECT * FROM settings WHERE id = 1", null).use { c ->
            if (c.moveToFirst()) {
                val linkedSubIdx = c.getColumnIndex("linked_subscriber_id")
                return AppSettings(
                    generatorName = c.getString(c.getColumnIndexOrThrow("generator_name")),
                    ownerPhone = c.getString(c.getColumnIndexOrThrow("owner_phone")),
                    standardPricePerAmp = c.getLong(c.getColumnIndexOrThrow("standard_price")),
                    goldPricePerAmp = c.getLong(c.getColumnIndexOrThrow("gold_price")),
                    currencyLabel = c.getString(c.getColumnIndexOrThrow("currency_label")),
                    pinCode = c.getString(c.getColumnIndexOrThrow("pin_code")),
                    setupCompleted = c.getInt(c.getColumnIndexOrThrow("setup_completed")) == 1,
                    userRole = UserRole.fromCode(c.getStringOrDefault("user_role", "owner")),
                    supabaseUrl = c.getStringOrDefault("supabase_url", ""),
                    supabaseAnonKey = c.getStringOrDefault("supabase_anon_key", ""),
                    authToken = c.getStringOrDefault("auth_token", ""),
                    authRefreshToken = c.getStringOrDefault("auth_refresh_token", ""),
                    authUserId = c.getStringOrDefault("auth_user_id", ""),
                    authEmail = c.getStringOrDefault("auth_email", ""),
                    generatorCloudId = c.getStringOrDefault("generator_cloud_id", ""),
                    joinCode = c.getStringOrDefault("join_code", "AMP482").ifBlank { "AMP482" },
                    lastSyncAt = c.getLongOrDefault("last_sync_at", 0L),
                    linkedSubscriberId = if (linkedSubIdx >= 0 && !c.isNull(linkedSubIdx)) c.getLong(linkedSubIdx) else null,
                    linkedSubscriberCloudId = c.getStringOrDefault("linked_subscriber_cloud_id", "")
                )
            }
        }
        return AppSettings()
    }

    fun saveSettings(settings: AppSettings) {
        val values = ContentValues().apply {
            put("id", 1)
            put("generator_name", settings.generatorName.trim().ifEmpty { "مولدة أمبيري الأهلية" })
            put("owner_phone", settings.ownerPhone.trim())
            put("standard_price", settings.standardPricePerAmp.coerceAtLeast(500L))
            put("gold_price", settings.goldPricePerAmp.coerceAtLeast(500L))
            put("currency_label", settings.currencyLabel.trim().ifEmpty { "د.ع" })
            put("pin_code", settings.pinCode.trim())
            put("setup_completed", if (settings.setupCompleted) 1 else 0)
            put("user_role", settings.userRole.code)
            put("supabase_url", settings.supabaseUrl.trim().trimEnd('/'))
            put("supabase_anon_key", settings.supabaseAnonKey.trim())
            put("auth_token", settings.authToken)
            put("auth_refresh_token", settings.authRefreshToken)
            put("auth_user_id", settings.authUserId)
            put("auth_email", settings.authEmail.trim())
            put("generator_cloud_id", settings.generatorCloudId)
            put("join_code", settings.joinCode.trim().uppercase().ifBlank { generateLocalJoinCode() })
            put("last_sync_at", settings.lastSyncAt)
            if (settings.linkedSubscriberId != null) put("linked_subscriber_id", settings.linkedSubscriberId) else putNull("linked_subscriber_id")
            put("linked_subscriber_cloud_id", settings.linkedSubscriberCloudId)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("settings", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getAllSubscribers(): List<Subscriber> {
        val list = mutableListOf<Subscriber>()
        readableDatabase.rawQuery(
            "SELECT * FROM subscribers WHERE is_active = 1 ORDER BY name COLLATE NOCASE ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val customIdx = c.getColumnIndexOrThrow("custom_monthly_amount")
                list.add(
                    Subscriber(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        name = c.getString(c.getColumnIndexOrThrow("name")),
                        phone = c.getString(c.getColumnIndexOrThrow("phone")),
                        amps = c.getInt(c.getColumnIndexOrThrow("amps")),
                        lineType = LineType.fromCode(c.getString(c.getColumnIndexOrThrow("line_type"))),
                        breakerNumber = c.getString(c.getColumnIndexOrThrow("breaker_number")),
                        address = c.getString(c.getColumnIndexOrThrow("address")),
                        notes = c.getString(c.getColumnIndexOrThrow("notes")),
                        customMonthlyAmount = if (c.isNull(customIdx)) null else c.getLong(customIdx),
                        isActive = c.getInt(c.getColumnIndexOrThrow("is_active")) == 1,
                        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
                    )
                )
            }
        }
        return list
    }

    fun getAllSubscribersIncludingInactive(): List<Subscriber> {
        val list = mutableListOf<Subscriber>()
        readableDatabase.rawQuery("SELECT * FROM subscribers ORDER BY id ASC", null).use { c ->
            while (c.moveToNext()) {
                val customIdx = c.getColumnIndexOrThrow("custom_monthly_amount")
                list.add(
                    Subscriber(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        name = c.getString(c.getColumnIndexOrThrow("name")),
                        phone = c.getString(c.getColumnIndexOrThrow("phone")),
                        amps = c.getInt(c.getColumnIndexOrThrow("amps")),
                        lineType = LineType.fromCode(c.getString(c.getColumnIndexOrThrow("line_type"))),
                        breakerNumber = c.getString(c.getColumnIndexOrThrow("breaker_number")),
                        address = c.getString(c.getColumnIndexOrThrow("address")),
                        notes = c.getString(c.getColumnIndexOrThrow("notes")),
                        customMonthlyAmount = if (c.isNull(customIdx)) null else c.getLong(customIdx),
                        isActive = c.getInt(c.getColumnIndexOrThrow("is_active")) == 1,
                        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"))
                    )
                )
            }
        }
        return list
    }

    fun findSubscriberByPhone(rawPhone: String): Subscriber? {
        val clean = rawPhone.filter { it.isDigit() }
        if (clean.length < 7) return null
        val tail = clean.takeLast(9)
        return getAllSubscribers().firstOrNull { sub ->
            val subClean = sub.phone.filter { it.isDigit() }
            subClean.isNotEmpty() && subClean.takeLast(9) == tail
        }
    }

    fun upsertSubscriber(subscriber: Subscriber): Long {
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("name", subscriber.name.trim())
            put("phone", subscriber.phone.trim())
            put("amps", subscriber.amps.coerceAtLeast(1))
            put("line_type", subscriber.lineType.code)
            put("breaker_number", subscriber.breakerNumber.trim())
            put("address", subscriber.address.trim())
            put("notes", subscriber.notes.trim())
            if (subscriber.customMonthlyAmount != null && subscriber.customMonthlyAmount > 0L) {
                put("custom_monthly_amount", subscriber.customMonthlyAmount)
            } else {
                putNull("custom_monthly_amount")
            }
            put("is_active", if (subscriber.isActive) 1 else 0)
            put("updated_at", now)
            put("synced", 0)
        }
        return if (subscriber.id == 0L) {
            values.put("created_at", now)
            writableDatabase.insert("subscribers", null, values)
        } else {
            writableDatabase.update("subscribers", values, "id = ?", arrayOf(subscriber.id.toString()))
            subscriber.id
        }
    }

    fun deleteSubscriber(id: Long) {
        val values = ContentValues().apply {
            put("is_active", 0)
            put("updated_at", System.currentTimeMillis())
            put("synced", 0)
        }
        writableDatabase.update("subscribers", values, "id = ?", arrayOf(id.toString()))
    }

    fun getPaymentsForMonth(monthKey: String): List<PaymentRecord> {
        val list = mutableListOf<PaymentRecord>()
        readableDatabase.rawQuery(
            "SELECT * FROM payments WHERE month_key = ? ORDER BY paid_at DESC, id DESC",
            arrayOf(monthKey)
        ).use { c ->
            while (c.moveToNext()) list.add(c.toPaymentRecord())
        }
        return list
    }

    fun getAllPayments(): List<PaymentRecord> {
        val list = mutableListOf<PaymentRecord>()
        readableDatabase.rawQuery("SELECT * FROM payments ORDER BY paid_at DESC, id DESC", null).use { c ->
            while (c.moveToNext()) list.add(c.toPaymentRecord())
        }
        return list
    }

    fun getPaymentsForSubscriber(subscriberId: Long): List<PaymentRecord> {
        val list = mutableListOf<PaymentRecord>()
        readableDatabase.rawQuery(
            "SELECT * FROM payments WHERE subscriber_id = ? ORDER BY paid_at DESC, id DESC",
            arrayOf(subscriberId.toString())
        ).use { c ->
            while (c.moveToNext()) list.add(c.toPaymentRecord())
        }
        return list
    }

    fun addPayment(record: PaymentRecord): PaymentRecord {
        val now = System.currentTimeMillis()
        val db = writableDatabase
        val values = ContentValues().apply {
            put("subscriber_id", record.subscriberId)
            put("subscriber_name", record.subscriberName)
            put("subscriber_phone", record.subscriberPhone)
            put("month_key", record.monthKey)
            put("amount_paid", record.amountPaid)
            put("expected_amount_snapshot", record.expectedAmountSnapshot)
            put("amps_snapshot", record.ampsSnapshot)
            put("line_type_snapshot", record.lineTypeSnapshot.code)
            put("unit_price_snapshot", record.unitPriceSnapshot)
            put("paid_at", record.paidAt)
            put("note", record.note.trim())
            put("receipt_number", "")
            put("updated_at", now)
            put("synced", 0)
        }
        val id = db.insert("payments", null, values)
        val receiptNo = Formatters.buildReceiptNumber(id, record.monthKey)
        val updateValues = ContentValues().apply { put("receipt_number", receiptNo) }
        db.update("payments", updateValues, "id = ?", arrayOf(id.toString()))
        return record.copy(id = id, receiptNumber = receiptNo)
    }

    fun deletePayment(id: Long) {
        writableDatabase.delete("payments", "id = ?", arrayOf(id.toString()))
    }

    fun getExpensesForMonth(monthKey: String): List<ExpenseRecord> {
        val list = mutableListOf<ExpenseRecord>()
        readableDatabase.rawQuery(
            "SELECT * FROM expenses WHERE month_key = ? ORDER BY expense_at DESC, id DESC",
            arrayOf(monthKey)
        ).use { c ->
            while (c.moveToNext()) list.add(c.toExpenseRecord())
        }
        return list
    }

    fun getAllExpenses(): List<ExpenseRecord> {
        val list = mutableListOf<ExpenseRecord>()
        readableDatabase.rawQuery("SELECT * FROM expenses ORDER BY expense_at DESC, id DESC", null).use { c ->
            while (c.moveToNext()) list.add(c.toExpenseRecord())
        }
        return list
    }

    fun addExpense(expense: ExpenseRecord): Long {
        val values = ContentValues().apply {
            put("month_key", expense.monthKey)
            put("category", expense.category.code)
            put("title", expense.title.trim())
            put("amount", expense.amount)
            if (expense.liters != null && expense.liters > 0.0) put("liters", expense.liters) else putNull("liters")
            put("expense_at", expense.expenseAt)
            put("note", expense.note.trim())
            put("updated_at", System.currentTimeMillis())
            put("synced", 0)
        }
        return writableDatabase.insert("expenses", null, values)
    }

    fun deleteExpense(id: Long) {
        writableDatabase.delete("expenses", "id = ?", arrayOf(id.toString()))
    }

    fun getAllFaults(): List<FaultRecord> {
        val list = mutableListOf<FaultRecord>()
        readableDatabase.rawQuery(
            "SELECT * FROM faults ORDER BY CASE status WHEN 'open' THEN 0 WHEN 'in_progress' THEN 1 ELSE 2 END, reported_at DESC, id DESC",
            null
        ).use { c ->
            while (c.moveToNext()) list.add(c.toFaultRecord())
        }
        return list
    }

    fun getFaultsForSubscriber(subscriberId: Long): List<FaultRecord> {
        val list = mutableListOf<FaultRecord>()
        readableDatabase.rawQuery(
            "SELECT * FROM faults WHERE subscriber_id = ? ORDER BY reported_at DESC, id DESC",
            arrayOf(subscriberId.toString())
        ).use { c ->
            while (c.moveToNext()) list.add(c.toFaultRecord())
        }
        return list
    }

    fun addFault(fault: FaultRecord): Long {
        val values = ContentValues().apply {
            if (fault.subscriberId != null && fault.subscriberId > 0L) put("subscriber_id", fault.subscriberId) else putNull("subscriber_id")
            put("subscriber_name", fault.subscriberName.trim())
            put("subscriber_phone", fault.subscriberPhone.trim())
            put("title", fault.title.trim())
            put("description", fault.description.trim())
            put("priority", fault.priority.code)
            put("status", fault.status.code)
            put("reported_at", fault.reportedAt)
            if (fault.resolvedAt != null) put("resolved_at", fault.resolvedAt) else putNull("resolved_at")
            put("updated_at", System.currentTimeMillis())
            put("synced", 0)
        }
        return writableDatabase.insert("faults", null, values)
    }

    fun updateFaultStatus(id: Long, status: FaultStatus) {
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("status", status.code)
            if (status == FaultStatus.RESOLVED) put("resolved_at", now) else putNull("resolved_at")
            put("updated_at", now)
            put("synced", 0)
        }
        writableDatabase.update("faults", values, "id = ?", arrayOf(id.toString()))
    }

    fun deleteFault(id: Long) {
        writableDatabase.delete("faults", "id = ?", arrayOf(id.toString()))
    }

    fun getAllNotifications(): List<NotificationRecord> {
        val list = mutableListOf<NotificationRecord>()
        readableDatabase.rawQuery(
            "SELECT * FROM notifications ORDER BY created_at DESC, id DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val targetIdIdx = c.getColumnIndexOrThrow("target_subscriber_id")
                val schedIdx = c.getColumnIndexOrThrow("scheduled_at")
                list.add(
                    NotificationRecord(
                        id = c.getLong(c.getColumnIndexOrThrow("id")),
                        cloudId = c.getStringOrDefault("cloud_id", ""),
                        targetSubscriberId = if (c.isNull(targetIdIdx)) null else c.getLong(targetIdIdx),
                        targetSubscriberName = c.getStringOrDefault("target_subscriber_name", ""),
                        title = c.getString(c.getColumnIndexOrThrow("title")),
                        body = c.getStringOrDefault("body", ""),
                        type = NotificationType.fromCode(c.getStringOrDefault("type", "general")),
                        scheduledAt = if (c.isNull(schedIdx)) null else c.getLong(schedIdx),
                        createdAt = c.getLong(c.getColumnIndexOrThrow("created_at")),
                        isRead = c.getInt(c.getColumnIndexOrThrow("is_read")) == 1,
                        synced = c.getInt(c.getColumnIndexOrThrow("synced")) == 1
                    )
                )
            }
        }
        return list
    }

    fun getNotificationsForSubscriber(subscriberId: Long): List<NotificationRecord> =
        getAllNotifications().filter { it.targetSubscriberId == null || it.targetSubscriberId == subscriberId }

    fun addNotification(notification: NotificationRecord): Long {
        val values = ContentValues().apply {
            put("cloud_id", notification.cloudId)
            if (notification.targetSubscriberId != null) put("target_subscriber_id", notification.targetSubscriberId) else putNull("target_subscriber_id")
            put("target_subscriber_name", notification.targetSubscriberName.trim())
            put("title", notification.title.trim())
            put("body", notification.body.trim())
            put("type", notification.type.code)
            if (notification.scheduledAt != null) put("scheduled_at", notification.scheduledAt) else putNull("scheduled_at")
            put("created_at", notification.createdAt)
            put("is_read", if (notification.isRead) 1 else 0)
            put("synced", if (notification.synced) 1 else 0)
        }
        return writableDatabase.insert("notifications", null, values)
    }

    fun markAllNotificationsRead() {
        val values = ContentValues().apply { put("is_read", 1) }
        writableDatabase.update("notifications", values, "is_read = 0", null)
    }

    fun deleteNotification(id: Long) {
        writableDatabase.delete("notifications", "id = ?", arrayOf(id.toString()))
    }

    fun getUnsyncedCount(): Int {
        val db = readableDatabase
        var total = 0
        listOf("subscribers", "payments", "expenses", "faults", "notifications").forEach { table ->
            db.rawQuery("SELECT COUNT(*) FROM $table WHERE synced = 0", null).use { c ->
                if (c.moveToFirst()) total += c.getInt(0)
            }
        }
        return total
    }

    fun markTableSynced(table: String, ids: List<Long>) {
        if (ids.isEmpty()) return
        val db = writableDatabase
        val values = ContentValues().apply { put("synced", 1) }
        ids.forEach { id ->
            db.update(table, values, "id = ?", arrayOf(id.toString()))
        }
    }

    fun upsertSubscriberFromCloud(sub: Subscriber) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put("name", sub.name)
            put("phone", sub.phone)
            put("amps", sub.amps)
            put("line_type", sub.lineType.code)
            put("breaker_number", sub.breakerNumber)
            put("address", sub.address)
            put("notes", sub.notes)
            if (sub.customMonthlyAmount != null) put("custom_monthly_amount", sub.customMonthlyAmount) else putNull("custom_monthly_amount")
            put("is_active", if (sub.isActive) 1 else 0)
            put("updated_at", System.currentTimeMillis())
            put("synced", 1)
        }
        val exists = db.rawQuery("SELECT id FROM subscribers WHERE id = ?", arrayOf(sub.id.toString())).use { it.moveToFirst() }
        if (exists) {
            db.update("subscribers", values, "id = ?", arrayOf(sub.id.toString()))
        } else {
            values.put("created_at", sub.createdAt)
            db.insert("subscribers", null, values)
        }
    }

    fun clearAllBusinessData() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("payments", null, null)
            db.delete("expenses", null, null)
            db.delete("faults", null, null)
            db.delete("notifications", null, null)
            db.delete("subscribers", null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun resetToDemoData() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("payments", null, null)
            db.delete("expenses", null, null)
            db.delete("faults", null, null)
            db.delete("notifications", null, null)
            db.delete("subscribers", null, null)
            seedDemoData(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun seedDemoNotifications(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        val hour = 3_600_000L
        val n1 = ContentValues().apply {
            put("cloud_id", "")
            putNull("target_subscriber_id")
            put("target_subscriber_name", "جميع المشتركين")
            put("title", "صيانة دورية للمولدة غداً")
            put("body", "سيتم إطفاء المولدة من الساعة 9:00 صباحاً حتى 10:30 صباحاً لتبديل الدهن والفلاتر. شكراً لتعاونكم.")
            put("type", NotificationType.MAINTENANCE.code)
            put("scheduled_at", now + 18 * hour)
            put("created_at", now - 2 * hour)
            put("is_read", 0)
            put("synced", 0)
        }
        db.insert("notifications", null, n1)

        val n2 = ContentValues().apply {
            put("cloud_id", "")
            putNull("target_subscriber_id")
            put("target_subscriber_name", "جميع المشتركين")
            put("title", "موعد جباية اشتراك الشهر الجديد")
            put("body", "يرجى تسديد الاشتراك قبل يوم 5 من الشهر، أو التواصل عبر الواتساب لاستلام الوصل الإلكتروني.")
            put("type", NotificationType.PAYMENT_REMINDER.code)
            putNull("scheduled_at")
            put("created_at", now - 26 * hour)
            put("is_read", 1)
            put("synced", 0)
        }
        db.insert("notifications", null, n2)
    }

    private fun seedDemoData(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        val monthKey = YearMonthKey.current().storageKey()

        data class DemoSub(
            val name: String,
            val phone: String,
            val amps: Int,
            val line: LineType,
            val breaker: String,
            val address: String,
            val paid: Long,
            val note: String
        )

        val demos = listOf(
            DemoSub("أبو علي الجبوري", "07701234501", 10, LineType.GOLD, "12", "شارع المدرسة - بيت 14", 150_000L, "دفع نقداً"),
            DemoSub("حسين كريم العزاوي", "07801234502", 6, LineType.STANDARD, "15", "الفرع الثاني", 60_000L, "دفع كامل"),
            DemoSub("محمد جاسم الدليمي", "07711234503", 8, LineType.GOLD, "18", "قرب الجامع", 70_000L, "دفعة أولى - الباقي نهاية الأسبوع"),
            DemoSub("أم سيف الشمري", "07501234504", 5, LineType.STANDARD, "21", "شارع السوق", 0L, ""),
            DemoSub("علي حسن العبيدي", "07721234505", 10, LineType.STANDARD, "24", "الفرع الثالث", 100_000L, "دفع نقداً"),
            DemoSub("سعدون طه التميمي", "07811234506", 12, LineType.GOLD, "07", "الركن الرئيسي - محل", 0L, ""),
            DemoSub("كرار فاضل السعدي", "07731234507", 4, LineType.STANDARD, "31", "زقاق 5", 20_000L, "دفع نصف الاشتراك")
        )

        demos.forEachIndexed { idx, d ->
            val unitPrice = if (d.line == LineType.GOLD) 15_000L else 10_000L
            val expected = d.amps * unitPrice
            val subValues = ContentValues().apply {
                put("name", d.name)
                put("phone", d.phone)
                put("amps", d.amps)
                put("line_type", d.line.code)
                put("breaker_number", d.breaker)
                put("address", d.address)
                put("notes", "")
                put("is_active", 1)
                put("created_at", now - (15 - idx) * day)
                put("updated_at", now)
                put("synced", 0)
            }
            val subId = db.insert("subscribers", null, subValues)

            if (d.paid > 0L) {
                val pValues = ContentValues().apply {
                    put("subscriber_id", subId)
                    put("subscriber_name", d.name)
                    put("subscriber_phone", d.phone)
                    put("month_key", monthKey)
                    put("amount_paid", d.paid)
                    put("expected_amount_snapshot", expected)
                    put("amps_snapshot", d.amps)
                    put("line_type_snapshot", d.line.code)
                    put("unit_price_snapshot", unitPrice)
                    put("paid_at", now - (idx + 1) * day / 2)
                    put("note", d.note)
                    put("receipt_number", "")
                    put("updated_at", now)
                    put("synced", 0)
                }
                val pid = db.insert("payments", null, pValues)
                val rv = ContentValues().apply {
                    put("receipt_number", Formatters.buildReceiptNumber(pid, monthKey))
                }
                db.update("payments", rv, "id = ?", arrayOf(pid.toString()))
            }

            if (idx == 3) {
                val fValues = ContentValues().apply {
                    put("subscriber_id", subId)
                    put("subscriber_name", d.name)
                    put("subscriber_phone", d.phone)
                    put("title", "عطل جوزة رقم 21")
                    put("description", "الجوزة تفصل عند تشغيل السبلت - تحتاج فحص أو تبديل.")
                    put("priority", FaultPriority.URGENT.code)
                    put("status", FaultStatus.OPEN.code)
                    put("reported_at", now - 3_600_000L * 4)
                    put("updated_at", now)
                    put("synced", 0)
                }
                db.insert("faults", null, fValues)
            }
        }

        val f2 = ContentValues().apply {
            putNull("subscriber_id")
            put("subscriber_name", "الخط الرئيسي")
            put("subscriber_phone", "")
            put("title", "رخاوة في كيبل الفرع الثاني")
            put("description", "هبوط خفيف في الفولتية وقت الذروة، قيد المتابعة.")
            put("priority", FaultPriority.NORMAL.code)
            put("status", FaultStatus.IN_PROGRESS.code)
            put("reported_at", now - day)
            put("updated_at", now)
            put("synced", 0)
        }
        db.insert("faults", null, f2)

        val exp1 = ContentValues().apply {
            put("month_key", monthKey)
            put("category", ExpenseCategory.DIESEL.code)
            put("title", "تجهيز كاز - برميلين")
            put("amount", 150_000L)
            put("liters", 400.0)
            put("expense_at", now - 2 * day)
            put("note", "كاز صافي")
            put("updated_at", now)
            put("synced", 0)
        }
        db.insert("expenses", null, exp1)

        val exp2 = ContentValues().apply {
            put("month_key", monthKey)
            put("category", ExpenseCategory.MAINTENANCE.code)
            put("title", "تبديل فلتر دهن وسير")
            put("amount", 45_000L)
            putNull("liters")
            put("expense_at", now - 4 * day)
            put("note", "صيانة دورية")
            put("updated_at", now)
            put("synced", 0)
        }
        db.insert("expenses", null, exp2)

        seedDemoNotifications(db)
    }

    private fun android.database.Cursor.getStringOrDefault(col: String, default: String): String {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getString(idx) else default
    }

    private fun android.database.Cursor.getLongOrDefault(col: String, default: Long): Long {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getLong(idx) else default
    }

    private fun android.database.Cursor.toPaymentRecord(): PaymentRecord =
        PaymentRecord(
            id = getLong(getColumnIndexOrThrow("id")),
            subscriberId = getLong(getColumnIndexOrThrow("subscriber_id")),
            subscriberName = getString(getColumnIndexOrThrow("subscriber_name")),
            subscriberPhone = getString(getColumnIndexOrThrow("subscriber_phone")),
            monthKey = getString(getColumnIndexOrThrow("month_key")),
            amountPaid = getLong(getColumnIndexOrThrow("amount_paid")),
            expectedAmountSnapshot = getLong(getColumnIndexOrThrow("expected_amount_snapshot")),
            ampsSnapshot = getInt(getColumnIndexOrThrow("amps_snapshot")),
            lineTypeSnapshot = LineType.fromCode(getString(getColumnIndexOrThrow("line_type_snapshot"))),
            unitPriceSnapshot = getLong(getColumnIndexOrThrow("unit_price_snapshot")),
            paidAt = getLong(getColumnIndexOrThrow("paid_at")),
            note = getString(getColumnIndexOrThrow("note")),
            receiptNumber = getString(getColumnIndexOrThrow("receipt_number")),
            synced = getInt(getColumnIndexOrThrow("synced")) == 1
        )

    private fun android.database.Cursor.toExpenseRecord(): ExpenseRecord {
        val litersIdx = getColumnIndexOrThrow("liters")
        return ExpenseRecord(
            id = getLong(getColumnIndexOrThrow("id")),
            monthKey = getString(getColumnIndexOrThrow("month_key")),
            category = ExpenseCategory.fromCode(getString(getColumnIndexOrThrow("category"))),
            title = getString(getColumnIndexOrThrow("title")),
            amount = getLong(getColumnIndexOrThrow("amount")),
            liters = if (isNull(litersIdx)) null else getDouble(litersIdx),
            expenseAt = getLong(getColumnIndexOrThrow("expense_at")),
            note = getString(getColumnIndexOrThrow("note")),
            synced = getInt(getColumnIndexOrThrow("synced")) == 1
        )
    }

    private fun android.database.Cursor.toFaultRecord(): FaultRecord {
        val subIdIdx = getColumnIndexOrThrow("subscriber_id")
        val resolvedIdx = getColumnIndexOrThrow("resolved_at")
        return FaultRecord(
            id = getLong(getColumnIndexOrThrow("id")),
            subscriberId = if (isNull(subIdIdx)) null else getLong(subIdIdx),
            subscriberName = getString(getColumnIndexOrThrow("subscriber_name")),
            subscriberPhone = getString(getColumnIndexOrThrow("subscriber_phone")),
            title = getString(getColumnIndexOrThrow("title")),
            description = getString(getColumnIndexOrThrow("description")),
            priority = FaultPriority.fromCode(getString(getColumnIndexOrThrow("priority"))),
            status = FaultStatus.fromCode(getString(getColumnIndexOrThrow("status"))),
            reportedAt = getLong(getColumnIndexOrThrow("reported_at")),
            resolvedAt = if (isNull(resolvedIdx)) null else getLong(resolvedIdx),
            synced = getInt(getColumnIndexOrThrow("synced")) == 1
        )
    }

    companion object {
        private const val DB_NAME = "ampiri_local.db"
        private const val DB_VERSION = 2
    }
}
