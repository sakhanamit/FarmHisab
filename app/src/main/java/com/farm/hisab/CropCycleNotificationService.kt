package com.farm.hisab

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CropCycleNotificationService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val forceWeather = intent?.getBooleanExtra(EXTRA_FORCE_WEATHER_REFRESH, false) ?: false
        serviceScope.launch {
            try {
                CropCycleNotificationDispatcher.evaluateAndNotify(applicationContext, forceWeatherRefresh = forceWeather)
            } finally {
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
    }

    companion object {
        const val EXTRA_FORCE_WEATHER_REFRESH = "force_weather_refresh"
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }
}

class CropCycleCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                CropCycleNotificationDispatcher.evaluateAndNotify(context.applicationContext)
                CropCycleScheduler.scheduleDaily(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

object CropCycleScheduler {
    private const val REQUEST_CODE = 3042

    fun scheduleDaily(context: Context, hourOfDay: Int = 7, minute: Int = 0) {
        CropCycleNotificationDispatcher.ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, CropCycleCheckReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            cal.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }
}

object CropCycleNotificationDispatcher {
    const val CHANNEL_ID = "farmhisab_crop_milestones"
    private const val PREFS = "farmhisab_crop_notif_prefs"
    private const val KEY_LAST_DATE = "last_notified_date"
    private const val KEY_SENT_IDS = "sent_ids_for_date"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Crop Cycle & Irrigation Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Automated sowing-date milestone alerts for irrigation, fertilization, and pesticide sprays"
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private const val NOTIFICATION_TAG_ID = 4100

    fun cancelAlertNotifications(context: Context, alertIds: Collection<String>) {
        if (alertIds.isEmpty()) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        alertIds.forEach { id ->
            manager.cancel(id, NOTIFICATION_TAG_ID)
            manager.cancel(id.hashCode()) // clear any legacy notification posted before tag migration
        }
    }

    fun evaluateAndNotify(context: Context, forceWeatherRefresh: Boolean = false): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return 0
        }

        ensureChannel(context)

        val dao = FarmDatabase.getDatabase(context).farmDao()
        val crops = dao.getActiveCropSeasonsSync()
        if (crops.isEmpty()) return 0
        val farms = dao.getAllFarmsSync()
        val language = LanguagePrefs.getLanguage(context)
        val weather = WeatherForecastService.fetchLocalForecast(context, forceRefresh = forceWeatherRefresh)

        val alerts = CropCycleEvaluator.evaluateMilestones(
            crops = crops,
            farms = farms,
            weather = weather,
            referenceMillis = System.currentTimeMillis(),
            language = language
        ).toMutableList()

        // Standalone Smart Weather Alerts affecting active crops (rain, frost, heatwave)
        if (weather.source == "OPEN_METEO") {
            val cropNames = crops.map { it.cropName.trim() }.filter { it.isNotBlank() }.distinct().take(3).joinToString(", ")
            val cropTarget = cropNames.ifBlank { "your active crops" }
            if (weather.rainExpected) {
                alerts.add(
                    CropMilestoneAlert(
                        notificationId = "live_weather_rain",
                        cropId = 0,
                        cropName = cropTarget,
                        farmName = "",
                        elapsedDays = 0,
                        milestoneDay = 0,
                        type = MilestoneType.IRRIGATION,
                        irrigationAdjustment = IrrigationAdjustment.SKIP_FOR_RAIN,
                        title = "🌧 Rain Alert for $cropTarget",
                        message = "Forecast shows ${weather.rainMm.toInt()} mm rain nearby. Pause irrigation and spraying until skies clear.",
                        severity = AlertSeverity.WARNING
                    )
                )
            }
            if (weather.frostRisk) {
                alerts.add(
                    CropMilestoneAlert(
                        notificationId = "live_weather_frost",
                        cropId = 0,
                        cropName = cropTarget,
                        farmName = "",
                        elapsedDays = 0,
                        milestoneDay = 0,
                        type = MilestoneType.IRRIGATION,
                        irrigationAdjustment = IrrigationAdjustment.FROST_PROTECTION,
                        title = "❄️ Frost Warning for $cropTarget",
                        message = "Low temperature expected (${weather.minTempC.toInt()}°C). Consider light evening irrigation to protect sensitive crops.",
                        severity = AlertSeverity.WARNING
                    )
                )
            }
            if (weather.maxTempC >= 40.0) {
                alerts.add(
                    CropMilestoneAlert(
                        notificationId = "live_weather_heat",
                        cropId = 0,
                        cropName = cropTarget,
                        farmName = "",
                        elapsedDays = 0,
                        milestoneDay = 0,
                        type = MilestoneType.IRRIGATION,
                        irrigationAdjustment = IrrigationAdjustment.NORMAL,
                        title = "🌡 Heatwave Alert for $cropTarget",
                        message = "High temperature expected (${weather.maxTempC.toInt()}°C). Check soil moisture and avoid midday spraying.",
                        severity = AlertSeverity.WARNING
                    )
                )
            }
        }
        if (alerts.isEmpty()) return 0

        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lastDate = prefs.getString(KEY_LAST_DATE, "")
        val alreadySent = if (lastDate == todayKey) {
            prefs.getStringSet(KEY_SENT_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        } else {
            mutableSetOf()
        }
        val dismissedOrCompleted = FarmBookPrefs.getDismissedAlertIds(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        var sentCount = 0

        alerts.forEachIndexed { idx, alert ->
            if (alert.notificationId in alreadySent || alert.notificationId in dismissedOrCompleted) {
                return@forEachIndexed
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                4000 + alert.cropId * 10 + idx,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_farmhisab)
                .setContentTitle(alert.title)
                .setContentText(alert.message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(alert.message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            manager.notify(alert.notificationId, NOTIFICATION_TAG_ID, notification)
            alreadySent.add(alert.notificationId)
            sentCount++
        }

        prefs.edit()
            .putString(KEY_LAST_DATE, todayKey)
            .putStringSet(KEY_SENT_IDS, alreadySent)
            .apply()

        return sentCount
    }
}
