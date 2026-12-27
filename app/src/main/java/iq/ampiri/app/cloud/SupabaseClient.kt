package iq.ampiri.app.cloud

import iq.ampiri.app.data.AmpiriDatabase
import iq.ampiri.app.model.AppSettings
import iq.ampiri.app.model.FaultPriority
import iq.ampiri.app.model.FaultRecord
import iq.ampiri.app.model.FaultStatus
import iq.ampiri.app.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class CloudAuthResult(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String
)

data class CloudSyncResult(
    val ok: Boolean,
    val message: String,
    val syncedRecords: Int = 0,
    val pulledFaults: Int = 0,
    val generatorCloudId: String = "",
    val joinCode: String = ""
)

data class CloudLinkSubscriberResult(
    val generatorCloudId: String,
    val generatorName: String,
    val generatorPhone: String,
    val currencyLabel: String,
    val standardPricePerAmp: Long,
    val goldPricePerAmp: Long,
    val subscriberCloudId: String,
    val subscriberName: String,
    val amps: Int,
    val lineType: String,
    val breakerNumber: String,
    val customMonthlyAmount: Long?
)

object SupabaseClient {

    private data class HttpResponse(val code: Int, val body: String)

    private fun isoTime(ms: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(ms))
    }

    private fun parseIsoTime(raw: String?): Long {
        if (raw.isNullOrBlank()) return System.currentTimeMillis()
        val formats = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (f in formats) {
            try {
                val sdf = SimpleDateFormat(f, Locale.US)
                sdf.timeZone = TimeZone.getTimeZone("UTC")
                val d = sdf.parse(raw)
                if (d != null) return d.time
            } catch (_: Exception) {}
        }
        return System.currentTimeMillis()
    }

    private fun request(
        urlStr: String,
        method: String,
        anonKey: String,
        bearerToken: String = "",
        body: String? = null,
        prefer: String? = null
    ): HttpResponse {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("apikey", anonKey)
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            if (bearerToken.isNotBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            } else {
                setRequestProperty("Authorization", "Bearer $anonKey")
            }
            if (!prefer.isNullOrBlank()) {
                setRequestProperty("Prefer", prefer)
            }
            if (body != null) {
                doOutput = true
            }
        }
        return try {
            if (body != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = if (stream != null) {
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
            } else ""
            HttpResponse(code, text)
        } finally {
            conn.disconnect()
        }
    }

    private fun extractErrorMessage(body: String, fallback: String): String {
        return try {
            val json = JSONObject(body)
            json.optString("msg").takeIf { it.isNotBlank() }
                ?: json.optString("message").takeIf { it.isNotBlank() }
                ?: json.optString("error_description").takeIf { it.isNotBlank() }
                ?: json.optString("error").takeIf { it.isNotBlank() }
                ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }

    suspend fun testConnection(supabaseUrl: String, anonKey: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            val base = supabaseUrl.trim().trimEnd('/')
            if (!base.startsWith("https://")) {
                return@withContext Result.failure(Exception("يجب أن يبدأ رابط Supabase بـ https://"))
            }
            if (anonKey.trim().length < 20) {
                return@withContext Result.failure(Exception("مفتاح Anon Key غير مكتمل"))
            }
            val resp = request("$base/rest/v1/", "GET", anonKey.trim())
            if (resp.code in 200..299) {
                Result.success("تم الاتصال بسيرفر Supabase بنجاح!")
            } else {
                Result.failure(Exception("فشل الاتصال (رمز ${resp.code}): تأكد من الرابط ومفتاح API"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("تعذر الاتصال بالسيرفر: ${e.message ?: "تحقق من الإنترنت"}"))
        }
    }

    suspend fun signUp(
        supabaseUrl: String,
        anonKey: String,
        email: String,
        password: String,
        fullName: String,
        phone: String,
        role: UserRole
    ): Result<CloudAuthResult> = withContext(Dispatchers.IO) {
        try {
            val base = supabaseUrl.trim().trimEnd('/')
            val payload = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
                put("data", JSONObject().apply {
                    put("full_name", fullName.trim())
                    put("phone", phone.trim())
                    put("role", role.code)
                })
            }
            val resp = request("$base/auth/v1/signup", "POST", anonKey.trim(), body = payload.toString())
            if (resp.code !in 200..299) {
                return@withContext Result.failure(Exception(extractErrorMessage(resp.body, "تعذر إنشاء الحساب")))
            }
            val json = JSONObject(resp.body)
            val token = json.optString("access_token")
            val refresh = json.optString("refresh_token")
            val userObj = json.optJSONObject("user")
            val userId = userObj?.optString("id") ?: json.optString("id")
            if (token.isBlank()) {
                return@withContext Result.failure(
                    Exception("تم إنشاء الحساب! يرجى تأكيد بريدك الإلكتروني أو إيقاف Confirm email في Supabase ثم تسجيل الدخول.")
                )
            }
            Result.success(CloudAuthResult(token, refresh, userId, email.trim()))
        } catch (e: Exception) {
            Result.failure(Exception("خطأ في التسجيل: ${e.message}"))
        }
    }

    suspend fun signIn(
        supabaseUrl: String,
        anonKey: String,
        email: String,
        password: String
    ): Result<CloudAuthResult> = withContext(Dispatchers.IO) {
        try {
            val base = supabaseUrl.trim().trimEnd('/')
            val payload = JSONObject().apply {
                put("email", email.trim())
                put("password", password)
            }
            val resp = request(
                "$base/auth/v1/token?grant_type=password",
                "POST",
                anonKey.trim(),
                body = payload.toString()
            )
            if (resp.code !in 200..299) {
                return@withContext Result.failure(Exception(extractErrorMessage(resp.body, "بيانات الدخول غير صحيحة")))
            }
            val json = JSONObject(resp.body)
            val token = json.optString("access_token")
            val refresh = json.optString("refresh_token")
            val userObj = json.optJSONObject("user")
            val userId = userObj?.optString("id").orEmpty()
            Result.success(CloudAuthResult(token, refresh, userId, email.trim()))
        } catch (e: Exception) {
            Result.failure(Exception("خطأ في تسجيل الدخول: ${e.message}"))
        }
    }

    private fun ensureOwnerGenerator(settings: AppSettings): Pair<String, String> {
        val base = settings.supabaseUrl.trim().trimEnd('/')
        val key = settings.supabaseAnonKey.trim()
        val token = settings.authToken

        // Try fetching existing generator for this owner
        val getResp = request(
            "$base/rest/v1/generators?owner_id=eq.${settings.authUserId}&select=id,join_code&limit=1",
            "GET", key, token
        )
        if (getResp.code in 200..299) {
            val arr = JSONArray(getResp.body)
            if (arr.length() > 0) {
                val obj = arr.getJSONObject(0)
                val genId = obj.getString("id")
                val joinCode = obj.optString("join_code", settings.joinCode)
                // Keep generator name and pricing synced
                val patchBody = JSONObject().apply {
                    put("name", settings.generatorName)
                    put("phone", settings.ownerPhone)
                    put("standard_price_per_amp", settings.standardPricePerAmp)
                    put("gold_price_per_amp", settings.goldPricePerAmp)
                    put("currency_label", settings.currencyLabel)
                }
                request("$base/rest/v1/generators?id=eq.$genId", "PATCH", key, token, patchBody.toString())
                return genId to joinCode
            }
        }

        // Create new generator record
        val createBody = JSONObject().apply {
            put("owner_id", settings.authUserId)
            put("name", settings.generatorName)
            put("phone", settings.ownerPhone)
            put("standard_price_per_amp", settings.standardPricePerAmp)
            put("gold_price_per_amp", settings.goldPricePerAmp)
            put("currency_label", settings.currencyLabel)
            put("join_code", settings.joinCode.uppercase())
        }
        val createResp = request(
            "$base/rest/v1/generators",
            "POST", key, token, createBody.toString(),
            prefer = "return=representation"
        )
        if (createResp.code !in 200..299) {
            throw Exception(extractErrorMessage(createResp.body, "تعذر إنشاء سجل المولدة في Supabase"))
        }
        val created = JSONArray(createResp.body).getJSONObject(0)
        return created.getString("id") to created.optString("join_code", settings.joinCode)
    }

    suspend fun syncOwnerData(
        settings: AppSettings,
        db: AmpiriDatabase
    ): CloudSyncResult = withContext(Dispatchers.IO) {
        if (!settings.isSignedInCloud) {
            return@withContext CloudSyncResult(false, "سجّل الدخول بحساب Supabase من الإعدادات أولاً")
        }
        val base = settings.supabaseUrl.trim().trimEnd('/')
        val key = settings.supabaseAnonKey.trim()
        val token = settings.authToken
        try {
            val (genId, joinCode) = ensureOwnerGenerator(settings)
            var totalSynced = 0

            // 1. Push subscribers
            val allSubs = db.getAllSubscribersIncludingInactive()
            val localToCloudSubId = mutableMapOf<Long, String>()
            if (allSubs.isNotEmpty()) {
                val arr = JSONArray()
                allSubs.forEach { s ->
                    arr.put(JSONObject().apply {
                        put("generator_id", genId)
                        put("local_id", s.id)
                        put("name", s.name)
                        put("phone", s.phone)
                        put("amps", s.amps)
                        put("line_type", s.lineType.code)
                        put("breaker_number", s.breakerNumber)
                        put("address", s.address)
                        put("notes", s.notes)
                        if (s.customMonthlyAmount != null) put("custom_monthly_amount", s.customMonthlyAmount)
                        put("is_active", s.isActive)
                    })
                }
                val resp = request(
                    "$base/rest/v1/subscribers?on_conflict=generator_id,local_id",
                    "POST", key, token, arr.toString(),
                    prefer = "resolution=merge-duplicates,return=representation"
                )
                if (resp.code in 200..299) {
                    val resArr = JSONArray(resp.body)
                    val ids = mutableListOf<Long>()
                    for (i in 0 until resArr.length()) {
                        val obj = resArr.getJSONObject(i)
                        val lid = obj.optLong("local_id")
                        if (lid > 0L) {
                            localToCloudSubId[lid] = obj.optString("id")
                            ids.add(lid)
                        }
                    }
                    db.markTableSynced("subscribers", ids)
                    totalSynced += ids.size
                }
            }

            // 2. Push payments
            val payments = db.getAllPayments()
            if (payments.isNotEmpty()) {
                val arr = JSONArray()
                payments.forEach { p ->
                    arr.put(JSONObject().apply {
                        put("generator_id", genId)
                        localToCloudSubId[p.subscriberId]?.takeIf { it.isNotBlank() }?.let { put("subscriber_id", it) }
                        put("subscriber_local_id", p.subscriberId)
                        put("local_id", p.id)
                        put("subscriber_name", p.subscriberName)
                        put("subscriber_phone", p.subscriberPhone)
                        put("month_key", p.monthKey)
                        put("amount_paid", p.amountPaid)
                        put("expected_amount_snapshot", p.expectedAmountSnapshot)
                        put("amps_snapshot", p.ampsSnapshot)
                        put("line_type_snapshot", p.lineTypeSnapshot.code)
                        put("unit_price_snapshot", p.unitPriceSnapshot)
                        put("paid_at", isoTime(p.paidAt))
                        put("note", p.note)
                        put("receipt_number", p.receiptNumber)
                    })
                }
                val resp = request(
                    "$base/rest/v1/payments?on_conflict=generator_id,local_id",
                    "POST", key, token, arr.toString(),
                    prefer = "resolution=merge-duplicates,return=representation"
                )
                if (resp.code in 200..299) {
                    db.markTableSynced("payments", payments.map { it.id })
                    totalSynced += payments.size
                }
            }

            // 3. Push expenses
            val expenses = db.getAllExpenses()
            if (expenses.isNotEmpty()) {
                val arr = JSONArray()
                expenses.forEach { e ->
                    arr.put(JSONObject().apply {
                        put("generator_id", genId)
                        put("local_id", e.id)
                        put("month_key", e.monthKey)
                        put("category", e.category.code)
                        put("title", e.title)
                        put("amount", e.amount)
                        if (e.liters != null) put("liters", e.liters)
                        put("expense_at", isoTime(e.expenseAt))
                        put("note", e.note)
                    })
                }
                val resp = request(
                    "$base/rest/v1/expenses?on_conflict=generator_id,local_id",
                    "POST", key, token, arr.toString(),
                    prefer = "resolution=merge-duplicates,return=representation"
                )
                if (resp.code in 200..299) {
                    db.markTableSynced("expenses", expenses.map { it.id })
                    totalSynced += expenses.size
                }
            }

            // 4. Push faults
            val faults = db.getAllFaults()
            if (faults.isNotEmpty()) {
                val arr = JSONArray()
                faults.forEach { f ->
                    arr.put(JSONObject().apply {
                        put("generator_id", genId)
                        f.subscriberId?.let { localToCloudSubId[it]?.let { cid -> put("subscriber_id", cid) } }
                        put("local_id", f.id)
                        put("subscriber_name", f.subscriberName)
                        put("subscriber_phone", f.subscriberPhone)
                        put("title", f.title)
                        put("description", f.description)
                        put("priority", f.priority.code)
                        put("status", f.status.code)
                        put("reported_at", isoTime(f.reportedAt))
                        if (f.resolvedAt != null) put("resolved_at", isoTime(f.resolvedAt))
                    })
                }
                val resp = request(
                    "$base/rest/v1/faults?on_conflict=generator_id,local_id",
                    "POST", key, token, arr.toString(),
                    prefer = "resolution=merge-duplicates,return=representation"
                )
                if (resp.code in 200..299) {
                    db.markTableSynced("faults", faults.map { it.id })
                    totalSynced += faults.size
                }
            }

            // 5. Push notifications
            val notifications = db.getAllNotifications()
            if (notifications.isNotEmpty()) {
                val arr = JSONArray()
                notifications.forEach { n ->
                    arr.put(JSONObject().apply {
                        put("generator_id", genId)
                        n.targetSubscriberId?.let { localToCloudSubId[it]?.let { cid -> put("target_subscriber_id", cid) } }
                        put("local_id", n.id)
                        put("title", n.title)
                        put("body", n.body)
                        put("type", n.type.code)
                        if (n.scheduledAt != null) put("scheduled_at", isoTime(n.scheduledAt))
                        put("created_by", settings.authUserId)
                    })
                }
                val resp = request(
                    "$base/rest/v1/notifications?on_conflict=generator_id,local_id",
                    "POST", key, token, arr.toString(),
                    prefer = "resolution=merge-duplicates,return=representation"
                )
                if (resp.code in 200..299) {
                    db.markTableSynced("notifications", notifications.map { it.id })
                    totalSynced += notifications.size
                }
            }

            // 6. Pull faults reported by subscribers (where local_id is null)
            var pulledFaults = 0
            val pullResp = request(
                "$base/rest/v1/faults?generator_id=eq.$genId&local_id=is.null&select=*",
                "GET", key, token
            )
            if (pullResp.code in 200..299) {
                val pullArr = JSONArray(pullResp.body)
                val existingTitles = db.getAllFaults().map { "${it.title}|${it.subscriberName}" }.toSet()
                for (i in 0 until pullArr.length()) {
                    val obj = pullArr.getJSONObject(i)
                    val title = obj.optString("title")
                    val subName = obj.optString("subscriber_name")
                    if (!existingTitles.contains("$title|$subName")) {
                        db.addFault(
                            FaultRecord(
                                subscriberName = subName,
                                subscriberPhone = obj.optString("subscriber_phone"),
                                title = title,
                                description = obj.optString("description"),
                                priority = FaultPriority.fromCode(obj.optString("priority")),
                                status = FaultStatus.fromCode(obj.optString("status")),
                                reportedAt = parseIsoTime(obj.optString("reported_at")),
                                synced = true
                            )
                        )
                        pulledFaults++
                    }
                }
            }

            CloudSyncResult(
                ok = true,
                message = "تمت المزامنة بنجاح ($totalSynced سجل، $pulledFaults بلاغ جديد)",
                syncedRecords = totalSynced,
                pulledFaults = pulledFaults,
                generatorCloudId = genId,
                joinCode = joinCode
            )
        } catch (e: Exception) {
            CloudSyncResult(false, "فشلت المزامنة: ${e.message ?: "تحقق من اتصال الإنترنت"}")
        }
    }

    suspend fun linkSubscriberByCode(
        settings: AppSettings,
        joinCode: String,
        phone: String
    ): Result<CloudLinkSubscriberResult> = withContext(Dispatchers.IO) {
        if (!settings.isSignedInCloud) {
            return@withContext Result.failure(Exception("يرجى تسجيل الدخول بحساب Supabase أولاً"))
        }
        val base = settings.supabaseUrl.trim().trimEnd('/')
        val body = JSONObject().apply {
            put("p_join_code", joinCode.trim().uppercase())
            put("p_phone", phone.trim())
        }
        try {
            val resp = request(
                "$base/rest/v1/rpc/link_subscriber_by_code",
                "POST",
                settings.supabaseAnonKey.trim(),
                settings.authToken,
                body.toString()
            )
            if (resp.code !in 200..299) {
                return@withContext Result.failure(Exception(extractErrorMessage(resp.body, "تعذر ربط الحساب بالمولدة")))
            }
            val json = JSONObject(resp.body)
            Result.success(
                CloudLinkSubscriberResult(
                    generatorCloudId = json.getString("generator_id"),
                    generatorName = json.optString("generator_name", "مولدة أمبيري"),
                    generatorPhone = json.optString("generator_phone", ""),
                    currencyLabel = json.optString("currency_label", "د.ع"),
                    standardPricePerAmp = json.optLong("standard_price_per_amp", 10_000L),
                    goldPricePerAmp = json.optLong("gold_price_per_amp", 15_000L),
                    subscriberCloudId = json.getString("subscriber_id"),
                    subscriberName = json.optString("subscriber_name", ""),
                    amps = json.optInt("amps", 5),
                    lineType = json.optString("line_type", "standard"),
                    breakerNumber = json.optString("breaker_number", ""),
                    customMonthlyAmount = if (json.has("custom_monthly_amount") && !json.isNull("custom_monthly_amount")) {
                        json.optLong("custom_monthly_amount")
                    } else null
                )
            )
        } catch (e: Exception) {
            Result.failure(Exception("خطأ في الربط: ${e.message}"))
        }
    }

    suspend fun reportFaultAsSubscriber(
        settings: AppSettings,
        subscriberName: String,
        subscriberPhone: String,
        title: String,
        description: String,
        priority: FaultPriority
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!settings.isSignedInCloud || settings.generatorCloudId.isBlank() || settings.linkedSubscriberCloudId.isBlank()) {
            return@withContext Result.failure(Exception("غير متصل بالسيرفر"))
        }
        val base = settings.supabaseUrl.trim().trimEnd('/')
        val body = JSONObject().apply {
            put("generator_id", settings.generatorCloudId)
            put("subscriber_id", settings.linkedSubscriberCloudId)
            put("reported_by_user_id", settings.authUserId)
            put("subscriber_name", subscriberName)
            put("subscriber_phone", subscriberPhone)
            put("title", title)
            put("description", description)
            put("priority", priority.code)
            put("status", FaultStatus.OPEN.code)
        }
        try {
            val resp = request(
                "$base/rest/v1/faults",
                "POST",
                settings.supabaseAnonKey.trim(),
                settings.authToken,
                body.toString()
            )
            if (resp.code in 200..299) {
                Result.success(Unit)
            } else {
                Result.failure(Exception(extractErrorMessage(resp.body, "تعذر إرسال التبليغ")))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
