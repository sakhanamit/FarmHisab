package com.farm.hisab

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class BackupSchedule(val key: String, val label: String, val intervalMs: Long) {
    OFF("off", "Off (Manual Only)", 0L),
    DAILY("daily", "Daily", AlarmManager.INTERVAL_DAY),
    WEEKLY("weekly", "Weekly", AlarmManager.INTERVAL_DAY * 7),
    MONTHLY("monthly", "Monthly", AlarmManager.INTERVAL_DAY * 30)
}

sealed class BackupRestoreOutcome {
    data object Success : BackupRestoreOutcome()
    data class PasswordRequired(val rawPayload: String) : BackupRestoreOutcome()
    data class InvalidPassword(val rawPayload: String) : BackupRestoreOutcome()
    data class InvalidFormat(val message: String) : BackupRestoreOutcome()
}

class BackupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val schedule = BackupManager.getSchedule(context)
        if (schedule == BackupSchedule.OFF) return
        if (BackupManager.isEncryptionEnabled(context)) {
            AppHealthMonitor.recordEvent(
                context,
                "BACKUP",
                "SKIPPED",
                "Auto-backup skipped because password encryption is enabled"
            )
            return
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                BackupManager.createLocalBackupFile(context)
                BackupManager.syncToLinkedUri(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

object BackupManager {
    private const val PREFS = "farmhisab_prefs"
    private const val KEY_SCHEDULE = "backup_schedule"
    private const val KEY_LAST_BACKUP = "last_backup_time"
    private const val KEY_LAST_BACKUP_SIZE = "last_backup_size"
    private const val KEY_LINKED_URI = "linked_backup_uri"
    private const val KEY_ENCRYPTION_ENABLED = "backup_encryption_enabled"
    private const val REQUEST_CODE = 4001

    fun isEncryptionEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ENCRYPTION_ENABLED, false)
    }

    fun setEncryptionEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_ENCRYPTION_ENABLED, enabled).apply()
    }

    fun setLinkedBackupUri(context: Context, uri: Uri) {
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: Exception) {}
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LINKED_URI, uri.toString()).apply()
    }

    fun hasLinkedUri(context: Context): Boolean {
        return !context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LINKED_URI, null).isNullOrBlank()
    }

    fun getLinkedBackupUri(context: Context): Uri? {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LINKED_URI, null)
        return raw?.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
    }

    suspend fun syncToLinkedUri(context: Context, passphrase: String? = null) {
        val uriStr = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LINKED_URI, null) ?: return
        try {
            writeBackupToUri(context, Uri.parse(uriStr), passphrase)
        } catch (e: Exception) {
            AppHealthMonitor.recordEvent(
                context,
                "BACKUP",
                "ERROR",
                "Linked backup sync failed: ${e.message ?: e.javaClass.simpleName}"
            )
        }
    }

    fun getSchedule(context: Context): BackupSchedule {
        val key = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SCHEDULE, BackupSchedule.OFF.key)
        return BackupSchedule.entries.find { it.key == key } ?: BackupSchedule.OFF
    }

    fun getLastBackupTime(context: Context): String {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LAST_BACKUP, "Never") ?: "Never"
    }

    fun getLastBackupSize(context: Context): String {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LAST_BACKUP_SIZE, "—") ?: "—"
    }

    internal fun formatByteSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.2f MB", mb)
    }

    fun setSchedule(context: Context, schedule: BackupSchedule) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SCHEDULE, schedule.key)
            .apply()

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BackupReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.cancel(pendingIntent)
        if (schedule != BackupSchedule.OFF) {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + schedule.intervalMs,
                schedule.intervalMs,
                pendingIntent
            )
        }
    }

    suspend fun exportJson(context: Context): String {
        val db = FarmDatabase.getDatabase(context)
        val dao = db.farmDao()
        val root = JSONObject()
        root.put("app", "FarmHisab")
        root.put("version", BuildConfig.VERSION_NAME)
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))

        db.withTransaction {

        val workersArr = JSONArray()
        dao.getAllWorkers().first().forEach { w ->
            workersArr.put(JSONObject().apply {
                put("id", w.id); put("name", w.name); put("phone", w.phone)
                put("type", w.type); put("rate", w.rate); put("isActive", w.isActive)
                put("joiningDate", w.joiningDate)
            })
        }
        root.put("workers", workersArr)

        val logsArr = JSONArray()
        dao.getAllLogs().first().forEach { l ->
            logsArr.put(JSONObject().apply {
                put("date", l.date); put("workerId", l.workerId); put("attendance", l.attendance)
                put("advancePaid", l.advancePaid); put("overtimeHours", l.overtimeHours); put("notes", l.notes)
                put("farmId", l.farmId ?: JSONObject.NULL)
                put("activityType", l.activityType)
                put("linkedTxId", l.linkedTxId ?: JSONObject.NULL)
            })
        }
        root.put("daily_logs", logsArr)

        val farmsArr = JSONArray()
        dao.getAllFarms().first().forEach { f ->
            farmsArr.put(JSONObject().apply {
                put("id", f.id); put("name", f.name); put("area", f.area); put("location", f.location)
                put("tenure", f.tenure); put("sharePercent", f.sharePercent)
            })
        }
        root.put("farm_plots", farmsArr)

        val cropsArr = JSONArray()
        dao.getAllCropSeasons().first().forEach { c ->
            cropsArr.put(JSONObject().apply {
                put("id", c.id); put("cropName", c.cropName); put("seasonName", c.seasonName)
                put("farmId", c.farmId ?: JSONObject.NULL)
                put("sowingDate", c.sowingDate); put("harvestDate", c.harvestDate)
                put("isArchived", c.isArchived)
                put("yieldQuintals", c.yieldQuintals)
                put("fieldScoutedFlag", c.fieldScoutedFlag)
            })
        }
        root.put("crop_seasons", cropsArr)

        val categoriesArr = JSONArray()
        dao.getAllCategories().first().forEach { cat ->
            categoriesArr.put(JSONObject().apply {
                put("id", cat.id); put("name", cat.name); put("isCustom", cat.isCustom)
            })
        }
        root.put("expense_categories", categoriesArr)

        val partiesArr = JSONArray()
        dao.getAllParties().first().forEach { p ->
            partiesArr.put(JSONObject().apply {
                put("id", p.id); put("name", p.name); put("phone", p.phone)
                put("role", p.role); put("notes", p.notes)
            })
        }
        root.put("parties", partiesArr)

        val txArr = JSONArray()
        dao.getAllTransactions().first().forEach { t ->
            txArr.put(JSONObject().apply {
                put("id", t.id); put("date", t.date); put("type", t.type)
                put("farmId", t.farmId ?: JSONObject.NULL)
                put("cropSeasonId", t.cropSeasonId ?: JSONObject.NULL)
                put("partyId", t.partyId ?: JSONObject.NULL)
                put("category", t.category)
                put("quantity", t.quantity ?: JSONObject.NULL)
                put("rate", t.rate ?: JSONObject.NULL)
                put("totalAmount", t.totalAmount); put("paidAmount", t.paidAmount)
                put("paymentStatus", t.paymentStatus); put("dueDate", t.dueDate); put("notes", t.notes)
                put("attachmentPath", t.attachmentPath)
            })
        }
        root.put("farm_transactions", txArr)

        val actArr = JSONArray()
        dao.getAllActivities().first().forEach { a ->
            actArr.put(JSONObject().apply {
                put("id", a.id); put("date", a.date); put("cropSeasonId", a.cropSeasonId)
                put("activityType", a.activityType); put("cost", a.cost); put("notes", a.notes)
            })
        }
        root.put("farm_activities", actArr)

        val conArr = JSONArray()
        dao.getAllContracts().first().forEach { c ->
            conArr.put(JSONObject().apply {
                put("id", c.id); put("buyerOrCompany", c.buyerOrCompany); put("cropName", c.cropName)
                put("agreedRate", c.agreedRate); put("unit", c.unit); put("totalAgreedQty", c.totalAgreedQty)
                put("startDate", c.startDate); put("notes", c.notes); put("isClosed", c.isClosed)
            })
        }
        root.put("contracts", conArr)

        val delArr = JSONArray()
        dao.getAllContractDeliveries().first().forEach { d ->
            delArr.put(JSONObject().apply {
                put("id", d.id); put("contractId", d.contractId); put("date", d.date)
                put("quantity", d.quantity); put("amount", d.amount); put("receivedAmount", d.receivedAmount)
                put("notes", d.notes)
            })
        }
        root.put("contract_deliveries", delArr)

        val groupArr = JSONArray()
        dao.getAllGroupLabourEntries().first().forEach { g ->
            groupArr.put(JSONObject().apply {
                put("id", g.id); put("date", g.date)
                put("groupLeaderName", g.groupLeaderName)
                put("headcount", g.headcount)
                put("activityType", g.activityType)
                put("totalDailyWage", g.totalDailyWage)
                put("farmId", g.farmId)
                put("notes", g.notes)
                put("linkedTxId", g.linkedTxId ?: JSONObject.NULL)
            })
        }
        root.put("group_labour_entries", groupArr)
        }

        val jsonText = root.toString(2)
        val now = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
        val sizeLabel = formatByteSize(jsonText.toByteArray(Charsets.UTF_8).size.toLong())
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_BACKUP, now)
            .putString(KEY_LAST_BACKUP_SIZE, sizeLabel)
            .apply()

        return jsonText
    }

    data class DetectedBackup(
        val file: File,
        val name: String,
        val sizeFormatted: String,
        val modifiedTimeFormatted: String
    )

    fun detectAvailableBackups(context: Context): List<DetectedBackup> {
        val candidates = mutableListOf<File>()
        val internalDir = File(context.filesDir, "backups")
        if (internalDir.exists()) {
            internalDir.listFiles { f -> f.isFile && f.name.endsWith(".json", ignoreCase = true) }
                ?.let { candidates.addAll(it) }
        }
        val externalDir = context.getExternalFilesDir("backups")
        if (externalDir != null && externalDir.exists()) {
            externalDir.listFiles { f -> f.isFile && f.name.endsWith(".json", ignoreCase = true) }
                ?.let { candidates.addAll(it) }
        }
        val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
        return candidates
            .filter { it.length() > 10L }
            .distinctBy { it.absolutePath }
            .sortedByDescending { it.lastModified() }
            .map { file ->
                DetectedBackup(
                    file = file,
                    name = file.name,
                    sizeFormatted = formatByteSize(file.length()),
                    modifiedTimeFormatted = fmt.format(Date(file.lastModified()))
                )
            }
    }

    suspend fun exportBackupPayload(context: Context, passphrase: String? = null): String {
        val plaintext = exportJson(context)
        val payload = if (!passphrase.isNullOrBlank()) {
            BackupCrypto.encrypt(plaintext, passphrase)
        } else {
            plaintext
        }
        val sizeLabel = formatByteSize(payload.toByteArray(Charsets.UTF_8).size.toLong())
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_BACKUP_SIZE, sizeLabel)
            .apply()
        return payload
    }

    suspend fun restoreFromFile(context: Context, file: File): Boolean {
        return restoreFromFileWithOutcome(context, file) is BackupRestoreOutcome.Success
    }

    suspend fun restoreFromFileWithOutcome(
        context: Context,
        file: File,
        passphrase: String? = null
    ): BackupRestoreOutcome {
        return try {
            val raw = file.readText(Charsets.UTF_8)
            restoreFromJsonWithOutcome(context, raw, passphrase)
        } catch (e: Exception) {
            BackupRestoreOutcome.InvalidFormat(e.message ?: "Unable to read backup file")
        }
    }

    suspend fun createLocalBackupFile(context: Context, passphrase: String? = null): File {
        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val file = File(dir, "FarmHisab_Backup.json")
        val payload = exportBackupPayload(context, passphrase)
        file.writeText(payload, Charsets.UTF_8)
        val label = if (!passphrase.isNullOrBlank()) "Encrypted local backup written" else "Local JSON backup written"
        AppHealthMonitor.recordEvent(context, "BACKUP", "OK", label)
        return file
    }

    suspend fun writeBackupToUri(context: Context, uri: Uri, passphrase: String? = null) {
        val payload = exportBackupPayload(context, passphrase)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(payload.toByteArray(Charsets.UTF_8))
        }
    }

    suspend fun backupToGoogleDrive(
        context: Context,
        accessToken: String,
        client: GoogleDriveBackupClient = GoogleDriveBackupClient(),
        passphrase: String? = null
    ): DriveBackupResult {
        val payload = exportBackupPayload(context, passphrase)
        val result = client.uploadBackup(accessToken, payload)
        when (result) {
            is DriveBackupResult.Success ->
                AppHealthMonitor.recordEvent(
                    context,
                    "DRIVE_SYNC",
                    "OK",
                    if (!passphrase.isNullOrBlank()) "Encrypted cloud upload succeeded" else "Cloud upload succeeded"
                )
            is DriveBackupResult.Unauthorized -> {
                GoogleDriveOAuthHelper.markConnected(context, false)
                AppHealthMonitor.recordEvent(context, "DRIVE_SYNC", "UNAUTHORIZED", result.message)
            }
            is DriveBackupResult.RateLimited ->
                AppHealthMonitor.recordEvent(context, "DRIVE_SYNC", "RATE_LIMITED", result.message)
            is DriveBackupResult.Error ->
                AppHealthMonitor.recordEvent(context, "DRIVE_SYNC", "ERROR", result.message)
        }
        return result
    }

    suspend fun downloadBackupFromGoogleDrive(
        context: Context,
        accessToken: String,
        client: GoogleDriveBackupClient = GoogleDriveBackupClient()
    ): DriveBackupResult {
        val result = client.downloadBackup(accessToken)
        when (result) {
            is DriveBackupResult.Unauthorized -> {
                GoogleDriveOAuthHelper.markConnected(context, false)
                AppHealthMonitor.recordEvent(context, "DRIVE_SYNC", "UNAUTHORIZED", result.message)
            }
            is DriveBackupResult.RateLimited ->
                AppHealthMonitor.recordEvent(context, "DRIVE_SYNC", "RATE_LIMITED", result.message)
            is DriveBackupResult.Error ->
                AppHealthMonitor.recordEvent(context, "DRIVE_SYNC", "ERROR", result.message)
            is DriveBackupResult.Success -> Unit
        }
        return result
    }

    suspend fun restoreFromGoogleDrive(
        context: Context,
        accessToken: String,
        client: GoogleDriveBackupClient = GoogleDriveBackupClient(),
        passphrase: String? = null
    ): DriveBackupResult {
        val result = downloadBackupFromGoogleDrive(context, accessToken, client)
        if (result is DriveBackupResult.Success) {
            when (val outcome = restoreFromJsonWithOutcome(context, result.payload.orEmpty(), passphrase)) {
                is BackupRestoreOutcome.Success ->
                    AppHealthMonitor.recordEvent(context, "DRIVE_SYNC", "OK", "Cloud restore succeeded")
                is BackupRestoreOutcome.PasswordRequired ->
                    return DriveBackupResult.Error("This cloud backup is password-encrypted. Please enter your backup password.")
                is BackupRestoreOutcome.InvalidPassword ->
                    return DriveBackupResult.Error("Incorrect backup password.")
                is BackupRestoreOutcome.InvalidFormat -> {
                    AppHealthMonitor.recordEvent(context, "DRIVE_SYNC", "ERROR", outcome.message)
                    return DriveBackupResult.Error(outcome.message)
                }
            }
        }
        return result
    }

    suspend fun restoreFromUri(context: Context, uri: Uri): Boolean {
        return restoreFromUriWithOutcome(context, uri) is BackupRestoreOutcome.Success
    }

    suspend fun restoreFromUriWithOutcome(
        context: Context,
        uri: Uri,
        passphrase: String? = null
    ): BackupRestoreOutcome {
        return try {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: return BackupRestoreOutcome.InvalidFormat("Could not open backup file")
            restoreFromJsonWithOutcome(context, text, passphrase)
        } catch (e: Exception) {
            BackupRestoreOutcome.InvalidFormat(e.message ?: "Unable to read backup file")
        }
    }

    private fun JSONObject.optCleanString(key: String, fallback: String = ""): String {
        return if (!has(key) || isNull(key)) fallback else optString(key, fallback)
    }

    private fun JSONObject.optNullableInt(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        val raw = opt(key) ?: return null
        return when (raw) {
            is Number -> raw.toInt()
            is String -> raw.trim().toIntOrNull()
            else -> null
        }
    }

    private fun JSONObject.optNullableLong(key: String): Long? {
        if (!has(key) || isNull(key)) return null
        val raw = opt(key) ?: return null
        return when (raw) {
            is Number -> raw.toLong()
            is String -> raw.trim().toLongOrNull()
            else -> null
        }
    }

    private fun JSONObject.optNullableDouble(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        val v = optDouble(key, Double.NaN)
        return if (v.isNaN()) null else v
    }

    suspend fun restoreFromJsonWithOutcome(
        context: Context,
        text: String,
        passphrase: String? = null
    ): BackupRestoreOutcome {
        val cleaned = text.trimStart('\uFEFF').trim()
        if (cleaned.isBlank()) return BackupRestoreOutcome.InvalidFormat("Backup file is empty")
        val resolvedJson = if (BackupCrypto.isEncryptedBackup(cleaned)) {
            if (passphrase.isNullOrEmpty()) {
                return BackupRestoreOutcome.PasswordRequired(cleaned)
            }
            when (val decrypted = BackupCrypto.decrypt(cleaned, passphrase)) {
                is BackupDecryptResult.Success -> decrypted.plaintextJson
                is BackupDecryptResult.InvalidPassword ->
                    return BackupRestoreOutcome.InvalidPassword(cleaned)
                is BackupDecryptResult.InvalidFormat ->
                    return BackupRestoreOutcome.InvalidFormat(decrypted.reason)
            }
        } else {
            cleaned
        }
        return if (restoreFromJson(context, resolvedJson)) {
            BackupRestoreOutcome.Success
        } else {
            BackupRestoreOutcome.InvalidFormat("Invalid FarmHisab backup format")
        }
    }

    suspend fun restoreFromJson(context: Context, text: String): Boolean {
        return try {
            val cleaned = text.trimStart('\uFEFF').trim()
            if (cleaned.isBlank()) return false
            if (BackupCrypto.isEncryptedBackup(cleaned)) return false
            val root = JSONObject(cleaned)
            if (root.optCleanString("app") != "FarmHisab") return false
            val db = FarmDatabase.getDatabase(context)
            val dao = db.farmDao()

            db.runInTransaction {
                root.optJSONArray("workers")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        dao.saveWorker(
                            Worker(
                                id = o.optInt("id", 0),
                                name = o.optCleanString("name"),
                                phone = o.optCleanString("phone"),
                                type = o.optCleanString("type", "PERMANENT"),
                                rate = o.optDouble("rate", 0.0),
                                isActive = o.optBoolean("isActive", true),
                                joiningDate = o.optCleanString("joiningDate")
                            )
                        )
                    }
                }
                root.optJSONArray("daily_logs")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val date = o.optCleanString("date")
                        if (date.isBlank()) continue
                        dao.saveLog(
                            DailyLog(
                                date = date,
                                workerId = o.optInt("workerId", 0),
                                attendance = o.optDouble("attendance", 0.0),
                                advancePaid = o.optDouble("advancePaid", 0.0),
                                overtimeHours = o.optDouble("overtimeHours", 0.0),
                                notes = o.optCleanString("notes"),
                                farmId = o.optNullableInt("farmId"),
                                activityType = o.optCleanString("activityType"),
                                linkedTxId = o.optNullableLong("linkedTxId")
                            )
                        )
                    }
                }
                root.optJSONArray("farm_plots")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        dao.saveFarm(
                            FarmPlot(
                                id = o.optInt("id", 0),
                                name = o.optCleanString("name"),
                                area = o.optCleanString("area"),
                                location = o.optCleanString("location"),
                                tenure = o.optCleanString("tenure", "Owned"),
                                sharePercent = o.optInt("sharePercent", 100)
                            )
                        )
                    }
                }
                root.optJSONArray("crop_seasons")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        dao.saveCropSeason(
                            CropSeason(
                                id = o.optInt("id", 0),
                                cropName = o.optCleanString("cropName"),
                                seasonName = o.optCleanString("seasonName"),
                                farmId = o.optNullableInt("farmId"),
                                sowingDate = o.optCleanString("sowingDate"),
                                harvestDate = o.optCleanString("harvestDate"),
                                isArchived = o.optBoolean("isArchived", false),
                                yieldQuintals = o.optDouble("yieldQuintals", 0.0),
                                fieldScoutedFlag = o.optBoolean("fieldScoutedFlag", false)
                            )
                        )
                    }
                }
                root.optJSONArray("expense_categories")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val name = o.optCleanString("name")
                        if (name.isNotBlank()) {
                            dao.saveCategory(
                                ExpenseCategory(
                                    id = o.optInt("id", 0),
                                    name = name,
                                    isCustom = o.optBoolean("isCustom", true)
                                )
                            )
                        }
                    }
                }
                root.optJSONArray("parties")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        dao.saveParty(
                            Party(
                                id = o.optInt("id", 0),
                                name = o.optCleanString("name"),
                                phone = o.optCleanString("phone"),
                                role = o.optCleanString("role", "BUYER"),
                                notes = o.optCleanString("notes")
                            )
                        )
                    }
                }
                root.optJSONArray("farm_transactions")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        dao.saveTransaction(
                            FarmTransaction(
                                id = o.optInt("id", 0),
                                date = o.optCleanString("date"),
                                type = o.optCleanString("type", "EXPENSE"),
                                farmId = o.optNullableInt("farmId"),
                                cropSeasonId = o.optNullableInt("cropSeasonId"),
                                partyId = o.optNullableInt("partyId"),
                                category = o.optCleanString("category"),
                                quantity = o.optNullableDouble("quantity"),
                                rate = o.optNullableDouble("rate"),
                                totalAmount = o.optDouble("totalAmount", 0.0),
                                paidAmount = o.optDouble("paidAmount", 0.0),
                                paymentStatus = o.optCleanString("paymentStatus", "PAID"),
                                dueDate = o.optCleanString("dueDate"),
                                notes = o.optCleanString("notes"),
                                attachmentPath = o.optCleanString("attachmentPath")
                            )
                        )
                    }
                }
                root.optJSONArray("farm_activities")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        dao.saveActivity(
                            FarmActivity(
                                id = o.optInt("id", 0),
                                date = o.optCleanString("date"),
                                cropSeasonId = o.optInt("cropSeasonId", 0),
                                activityType = o.optCleanString("activityType"),
                                cost = o.optDouble("cost", 0.0),
                                notes = o.optCleanString("notes")
                            )
                        )
                    }
                }
                root.optJSONArray("contracts")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        dao.saveContract(
                            Contract(
                                id = o.optInt("id", 0),
                                buyerOrCompany = o.optCleanString("buyerOrCompany"),
                                cropName = o.optCleanString("cropName"),
                                agreedRate = o.optDouble("agreedRate", 0.0),
                                unit = o.optCleanString("unit", "Quintal"),
                                totalAgreedQty = o.optDouble("totalAgreedQty", 0.0),
                                startDate = o.optCleanString("startDate"),
                                notes = o.optCleanString("notes"),
                                isClosed = o.optBoolean("isClosed", false)
                            )
                        )
                    }
                }
                root.optJSONArray("contract_deliveries")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        dao.saveContractDelivery(
                            ContractDelivery(
                                id = o.optInt("id", 0),
                                contractId = o.optInt("contractId", 0),
                                date = o.optCleanString("date"),
                                quantity = o.optDouble("quantity", 0.0),
                                amount = o.optDouble("amount", 0.0),
                                receivedAmount = o.optDouble("receivedAmount", 0.0),
                                notes = o.optCleanString("notes")
                            )
                        )
                    }
                }
                root.optJSONArray("group_labour_entries")?.let { arr ->
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val date = o.optCleanString("date")
                        if (date.isBlank()) continue
                        dao.saveGroupLabourEntry(
                            GroupLabourEntry(
                                id = o.optInt("id", 0),
                                date = date,
                                groupLeaderName = o.optCleanString("groupLeaderName"),
                                headcount = o.optInt("headcount", 1).coerceAtLeast(1),
                                activityType = o.optCleanString("activityType"),
                                totalDailyWage = o.optDouble("totalDailyWage", 0.0),
                                farmId = o.optInt("farmId", 0),
                                notes = o.optCleanString("notes"),
                                linkedTxId = o.optNullableLong("linkedTxId")
                            )
                        )
                    }
                }
            }
            AppHealthMonitor.recordEvent(context, "RESTORE", "OK", "Backup restored successfully")
            true
        } catch (e: Exception) {
            AppHealthMonitor.recordEvent(context, "RESTORE", "ERROR", e.message ?: e.javaClass.simpleName)
            false
        }
    }
}
