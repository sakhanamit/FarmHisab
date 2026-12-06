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
        serviceScope.launch {
            try {
                CropCycleNotificationDispatcher.evaluateAndNotify(applicationContext)
            } finally {
                stopSelf(startId)
            }
        }
        return START_NOT_STICKY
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
        )
        if (alerts.isEmpty()) return 0

        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lastDate = prefs.getString(KEY_LAST_DATE, "")
        val alreadySent = if (lastDate == todayKey) {
            prefs.getStringSet(KEY_SENT_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        } else {
            mutableSetOf()
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        var sentCount = 0

        alerts.forEachIndexed { idx, alert ->
            if (alert.notificationId in alreadySent) return@forEachIndexed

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
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(alert.title)
                .setContentText(alert.message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(alert.message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            manager.notify(alert.notificationId.hashCode(), notification)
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
