package com.farm.hisab

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class AlertSeverity { INFO, WARNING, SUCCESS }

data class SmartAlert(
    val id: String,
    val title: String,
    val message: String,
    val severity: AlertSeverity
)

object SmartAlertsEngine {
    fun calculateCropDays(sowingDate: String, referenceMillis: Long = System.currentTimeMillis()): Int? {
        val trimmed = sowingDate.trim()
        if (trimmed.isBlank()) return null
        val patterns = listOf("dd-MM-yyyy", "yyyy-MM-dd")
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                sdf.isLenient = false
                val parsed = sdf.parse(trimmed) ?: continue
                val diffDays = TimeUnit.MILLISECONDS.toDays(referenceMillis - parsed.time).toInt()
                return if (diffDays < 0) 0 else diffDays + 1
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return null
    }

    fun generateAlerts(
        crops: List<CropSeason>,
        farms: List<FarmPlot>,
        transactions: List<FarmTransaction>,
        lastBackupTime: String,
        monthZeroBased: Int = Calendar.getInstance().get(Calendar.MONTH),
        referenceMillis: Long = System.currentTimeMillis(),
        locationEnabled: Boolean = true
    ): List<SmartAlert> {
        val alerts = mutableListOf<SmartAlert>()
        val farmMap = farms.associateBy { it.id }

        // 1. Dynamic Crop-Cycle Milestone & Irrigation Advisories (Day Counter from sowingDate)
        crops.filter { !it.isArchived }.forEach { crop ->
            val day = calculateCropDays(crop.sowingDate, referenceMillis) ?: return@forEach
            val farmName = crop.farmId?.let { farmMap[it]?.name } ?: "Farm"
            val cropLower = crop.cropName.lowercase()
            val irrigationInterval = when {
                cropLower.contains("paddy") || cropLower.contains("rice") -> 15
                cropLower.contains("veg") || cropLower.contains("potato") -> 15
                else -> 21
            }
            when {
                day in 20..23 || day in 44..47 -> {
                    alerts.add(
                        SmartAlert(
                            id = "urea_${crop.id}_$day",
                            title = "Day $day: Urea / Top-Dressing Due",
                            message = "Day $day: Fertilizer / Urea top-dressing due for ${crop.cropName} at $farmName.",
                            severity = AlertSeverity.WARNING
                        )
                    )
                }
                day in 34..37 || day in 60..63 -> {
                    alerts.add(
                        SmartAlert(
                            id = "spray_${crop.id}_$day",
                            title = "Day $day: Pest & Spray Check",
                            message = "Day $day: Inspect & schedule protective spray for ${crop.cropName} at $farmName.",
                            severity = AlertSeverity.INFO
                        )
                    )
                }
                day >= irrigationInterval && (day % irrigationInterval <= 2) -> {
                    alerts.add(
                        SmartAlert(
                            id = "irrig_${crop.id}_$day",
                            title = "Day $day: Irrigation Due",
                            message = "Day $day: Irrigation due for ${crop.cropName} at $farmName.",
                            severity = AlertSeverity.WARNING
                        )
                    )
                }
            }
        }

        // 2. Location-aware seasonal / weather-condition advisory
        val seasonal = when (monthZeroBased) {
            Calendar.JUNE, Calendar.JULY, Calendar.AUGUST, Calendar.SEPTEMBER ->
                SmartAlert(
                    id = "season_monsoon",
                    title = if (locationEnabled) "Unseasonal Rain & Drainage Watch" else "Monsoon Drainage Advisory",
                    message = "Watch for heavy/unseasonal rain: clear field drainage and inspect leaves early for fungal spots.",
                    severity = AlertSeverity.INFO
                )
            Calendar.OCTOBER, Calendar.NOVEMBER ->
                SmartAlert(
                    id = "season_post_harvest",
                    title = "Harvest Moisture & Soil Prep",
                    message = "Dry harvested grain below 12% moisture before storage and prepare soil for upcoming sowing.",
                    severity = AlertSeverity.INFO
                )
            Calendar.DECEMBER, Calendar.JANUARY, Calendar.FEBRUARY ->
                SmartAlert(
                    id = "season_winter",
                    title = if (locationEnabled) "Frost & Cold-Wave Alert" else "Winter Frost Care",
                    message = "Cold wave / frost risk: schedule light evening irrigation to protect young crops from frost stress.",
                    severity = AlertSeverity.WARNING
                )
            else ->
                SmartAlert(
                    id = "season_summer",
                    title = if (locationEnabled) "Heatwave & Moisture Alert" else "Summer Moisture Alert",
                    message = "High heatwave evaporation: irrigate early morning or late evening to conserve soil moisture.",
                    severity = AlertSeverity.WARNING
                )
        }
        alerts.add(seasonal)

        // 3. Pending / Overdue Udhar & Bills
        val pendingReceivable = transactions
            .filter { it.type == "INCOME" && it.totalAmount > it.paidAmount }
            .sumOf { it.totalAmount - it.paidAmount }
        if (pendingReceivable > 0.0) {
            alerts.add(
                SmartAlert(
                    id = "pending_udhar",
                    title = "Pending Udhar to Collect",
                    message = "₹${pendingReceivable.toInt()} is pending from buyers/parties. Review Parties tab to follow up.",
                    severity = AlertSeverity.WARNING
                )
            )
        }

        // 4. Farm plot without active crop season
        val activeFarms = crops.filter { !it.isArchived }.mapNotNull { it.farmId }.toSet()
        val uncroppedFarms = farms.filter { it.id !in activeFarms }
        if (uncroppedFarms.isNotEmpty()) {
            alerts.add(
                SmartAlert(
                    id = "uncropped_plot",
                    title = "${uncroppedFarms.first().name} Has No Active Crop",
                    message = "Link a crop season to ${uncroppedFarms.first().name} to track per-crop profitability.",
                    severity = AlertSeverity.INFO
                )
            )
        }

        // 5. Offline backup safety alert
        if (lastBackupTime == "Never" || lastBackupTime.isBlank()) {
            alerts.add(
                SmartAlert(
                    id = "backup_missing",
                    title = "Create Your First Offline Backup",
                    message = "Export a JSON backup in Settings → Backup & Restore to keep your farm ledger safe.",
                    severity = AlertSeverity.WARNING
                )
            )
        }

        return alerts.take(4)
    }
}
