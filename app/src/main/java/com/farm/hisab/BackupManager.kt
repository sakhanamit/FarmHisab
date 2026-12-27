package com.farm.hisab

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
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

class BackupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val schedule = BackupManager.getSchedule(context)
        if (schedule == BackupSchedule.OFF) return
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
    private const val REQUEST_CODE = 4001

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

    suspend fun syncToLinkedUri(context: Context) {
        val uriStr = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LINKED_URI, null) ?: return
        try {
            writeBackupToUri(context, Uri.parse(uriStr))
        } catch (_: Exception) {}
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
        val dao = FarmDatabase.getDatabase(context).farmDao()
        val root = JSONObject()
        root.put("app", "FarmHisab")
        root.put("version", BuildConfig.VERSION_NAME)
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()))

        val workersArr = JSONArray()
        dao.getAllWorkers().first().forEach { w ->
            workersArr.put(JSONObject().apply {
                put("id", w.id); put("name", w.name); put("phone", w.phone)
                put("type", w.type); put("rate", w.rate); put("isActive", w.isActive)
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
            })
        }
        root.put("farm_plots", farmsArr)

        val cropsArr = JSONArray()
        dao.getAllCropSeasons().first().forEach { c ->
            cropsArr.put(JSONObject().apply {
                put("id", c.id); put("cropName", c.cropName); put("seasonName", c.seasonName)
                put("farmId", c.farmId); put("sowingDate", c.sowingDate); put("harvestDate", c.harvestDate)
                put("isArchived", c.isArchived)
            })
        }
        root.put("crop_seasons", cropsArr)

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
                put("farmId", t.farmId); put("cropSeasonId", t.cropSeasonId); put("partyId", t.partyId)
                put("category", t.category); put("quantity", t.quantity); put("rate", t.rate)
                put("totalAmount", t.totalAmount); put("paidAmount", t.paidAmount)
                put("paymentStatus", t.paymentStatus); put("dueDate", t.dueDate); put("notes", t.notes)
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

        val jsonText = root.toString(2)
        val now = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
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
        val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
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

    suspend fun restoreFromFile(context: Context, file: File): Boolean {
        return try {
            val json = file.readText(Charsets.UTF_8)
            restoreFromJson(context, json)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun createLocalBackupFile(context: Context): File {
        val dir = File(context.filesDir, "backups").apply { mkdirs() }
        val file = File(dir, "FarmHisab_Backup.json")
        file.writeText(exportJson(context), Charsets.UTF_8)
        AppHealthMonitor.recordEvent(context, "BACKUP", "OK", "Local JSON backup written")
        return file
    }

    suspend fun writeBackupToUri(context: Context, uri: Uri) {
        val json = exportJson(context)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
        }
    }

    suspend fun backupToGoogleDrive(
        context: Context,
        accessToken: String,
        client: GoogleDriveBackupClient = GoogleDriveBackupClient()
    ): DriveBackupResult {
        val json = exportJson(context)
        val result = client.uploadBackup(accessToken, json)
        when (result) {
            is DriveBackupResult.Success ->
                AppHealthMonitor.recordEvent(context, "DRIVE_SYNC", "OK", "Cloud upload succeeded")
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

    suspend fun restoreFromGoogleDrive(
        context: Context,
        accessToken: String,
        client: GoogleDriveBackupClient = GoogleDriveBackupClient()
    ): DriveBackupResult {
        val result = client.downloadBackup(accessToken)
        if (result is DriveBackupResult.Unauthorized) {
            GoogleDriveOAuthHelper.markConnected(context, false)
            AppHealthMonitor.recordEvent(context, "DRIVE_SYNC", "UNAUTHORIZED", result.message)
            return result
        }
        if (result is DriveBackupResult.Success) {
            val ok = restoreFromJson(context, result.payload.orEmpty())
            if (!ok) {
                AppHealthMonitor.recordEvent(context, "DRIVE_SYNC", "ERROR", "Invalid cloud backup format")
                return DriveBackupResult.Error("Invalid cloud backup format")
            }
            AppHealthMonitor.recordEvent(context, "DRIVE_SYNC", "OK", "Cloud restore succeeded")
        } else if (result is DriveBackupResult.Error) {
            AppHealthMonitor.recordEvent(context, "DRIVE_SYNC", "ERROR", result.message)
        } else if (result is DriveBackupResult.RateLimited) {
            AppHealthMonitor.recordEvent(context, "DRIVE_SYNC", "RATE_LIMITED", result.message)
        }
        return result
    }

    suspend fun restoreFromUri(context: Context, uri: Uri): Boolean {
        return try {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: return false
            restoreFromJson(context, text)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun restoreFromJson(context: Context, text: String): Boolean {
        return try {
            if (text.isBlank()) return false
            val root = JSONObject(text)
            if (root.optString("app") != "FarmHisab") return false
            val dao = FarmDatabase.getDatabase(context).farmDao()

            root.optJSONArray("workers")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.saveWorker(Worker(o.getInt("id"), o.getString("name"), o.optString("phone"), o.getString("type"), o.getDouble("rate"), o.optBoolean("isActive", true)))
                }
            }
            root.optJSONArray("daily_logs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.saveLog(
                        DailyLog(
                            date = o.getString("date"),
                            workerId = o.getInt("workerId"),
                            attendance = o.getDouble("attendance"),
                            advancePaid = o.optDouble("advancePaid", 0.0),
                            overtimeHours = o.optDouble("overtimeHours", 0.0),
                            notes = o.optString("notes"),
                            farmId = if (o.isNull("farmId")) null else o.optInt("farmId"),
                            activityType = o.optString("activityType", ""),
                            linkedTxId = if (o.isNull("linkedTxId")) null else o.optLong("linkedTxId")
                        )
                    )
                }
            }
            root.optJSONArray("farm_plots")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.saveFarm(FarmPlot(o.getInt("id"), o.getString("name"), o.optString("area"), o.optString("location")))
                }
            }
            root.optJSONArray("crop_seasons")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.saveCropSeason(CropSeason(o.getInt("id"), o.getString("cropName"), o.getString("seasonName"), if (o.isNull("farmId")) null else o.getInt("farmId"), o.optString("sowingDate"), o.optString("harvestDate"), o.optBoolean("isArchived", false)))
                }
            }
            root.optJSONArray("parties")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.saveParty(Party(o.getInt("id"), o.getString("name"), o.optString("phone"), o.optString("role", "BUYER"), o.optString("notes")))
                }
            }
            root.optJSONArray("farm_transactions")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.saveTransaction(FarmTransaction(
                        id = o.getInt("id"), date = o.getString("date"), type = o.getString("type"),
                        farmId = if (o.isNull("farmId")) null else o.getInt("farmId"),
                        cropSeasonId = if (o.isNull("cropSeasonId")) null else o.getInt("cropSeasonId"),
                        partyId = if (o.isNull("partyId")) null else o.getInt("partyId"),
                        category = o.getString("category"),
                        quantity = if (o.isNull("quantity")) null else o.getDouble("quantity"),
                        rate = if (o.isNull("rate")) null else o.getDouble("rate"),
                        totalAmount = o.getDouble("totalAmount"), paidAmount = o.getDouble("paidAmount"),
                        paymentStatus = o.getString("paymentStatus"), dueDate = o.optString("dueDate"), notes = o.optString("notes")
                    ))
                }
            }
            root.optJSONArray("farm_activities")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.saveActivity(FarmActivity(o.getInt("id"), o.getString("date"), o.getInt("cropSeasonId"), o.getString("activityType"), o.optDouble("cost", 0.0), o.optString("notes")))
                }
            }
            root.optJSONArray("contracts")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.saveContract(Contract(o.getInt("id"), o.getString("buyerOrCompany"), o.getString("cropName"), o.getDouble("agreedRate"), o.optString("unit", "Quintal"), o.optDouble("totalAgreedQty", 0.0), o.optString("startDate"), o.optString("notes"), o.optBoolean("isClosed", false)))
                }
            }
            root.optJSONArray("contract_deliveries")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    dao.saveContractDelivery(ContractDelivery(o.getInt("id"), o.getInt("contractId"), o.getString("date"), o.getDouble("quantity"), o.getDouble("amount"), o.optDouble("receivedAmount", 0.0), o.optString("notes")))
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
