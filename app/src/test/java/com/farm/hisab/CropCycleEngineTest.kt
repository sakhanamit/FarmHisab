package com.farm.hisab

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class CropCycleEngineTest {

    private fun millisDaysAfter(baseMillis: Long, days: Int): Long {
        return baseMillis + days * 24L * 60L * 60L * 1000L
    }

    @Test
    fun predefinedTemplatesCoverWheatSugarcaneMustardMoongAndPaddy() {
        val required = listOf("Wheat", "Sugarcane", "Mustard", "Moong", "Paddy")
        required.forEach { cropName ->
            val template = CropCycleTemplates.templateForCrop(cropName)
            assertNotNull("Template missing for $cropName", template)
            assertTrue("Thresholds empty for $cropName", template!!.stageThresholds.isNotEmpty())
        }
        assertEquals(listOf(20, 40, 80, 120), CropCycleTemplates.WHEAT.stageThresholds.map { it.day })
        assertEquals(listOf(0, 20, 30, 90, 270), CropCycleTemplates.SUGARCANE.stageThresholds.map { it.day })
        assertEquals(listOf(20, 30, 65, 110), CropCycleTemplates.MUSTARD.stageThresholds.map { it.day })
        assertEquals(listOf(15, 25, 60), CropCycleTemplates.MOONG.stageThresholds.map { it.day })
    }

    @Test
    fun evaluatesPlotMilestoneWithFarmNameAndLocalization() {
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.US)
        val sowMillis = sdf.parse("01-11-2026")!!.time
        // Wheat Day 20-25 = CRI stage Irrigation & Nitrogen (cropAge = 20)
        val refMillis = millisDaysAfter(sowMillis, 20)

        val farms = listOf(FarmPlot(id = 10, name = "Railway line 4"))
        val crops = listOf(
            CropSeason(
                id = 5,
                cropName = "Wheat",
                seasonName = "2026",
                farmId = 10,
                sowingDate = "01-11-2026",
                isArchived = false
            )
        )

        val enAlerts = CropCycleEvaluator.evaluateMilestones(
            crops = crops,
            farms = farms,
            weather = null,
            referenceMillis = refMillis,
            language = AppLanguage.EN
        )
        assertEquals(1, enAlerts.size)
        val en = enAlerts.first()
        assertEquals(20, en.elapsedDays)
        assertEquals(MilestoneType.IRRIGATION, en.type)
        assertEquals(IrrigationAdjustment.NORMAL, en.irrigationAdjustment)
        assertTrue(en.title.contains("Railway line 4"))
        assertTrue(en.message.contains("Railway line 4"))
        assertTrue(en.message.contains("Wheat"))

        val hiAlerts = CropCycleEvaluator.evaluateMilestones(
            crops = crops,
            farms = farms,
            weather = null,
            referenceMillis = refMillis,
            language = AppLanguage.HI
        )
        assertEquals(1, hiAlerts.size)
        assertTrue(hiAlerts.first().title.contains("Railway line 4"))
        assertTrue(hiAlerts.first().message.contains("सिंचाई"))
    }

    @Test
    fun sugarcaneEnforcesFieldScoutedFlagBeforePesticideNotification() {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sowMillis = sdf.parse("2026-10-01")!!.time
        val day0Millis = sowMillis
        val day35Millis = millisDaysAfter(sowMillis, 35) // Early shoot borer window (Day 30-45)

        val farms = listOf(FarmPlot(id = 1, name = "Chowki wala"))
        val unscoutedCane = CropSeason(
            id = 11,
            cropName = "Sugarcane",
            seasonName = "2026",
            farmId = 1,
            sowingDate = "2026-10-01",
            fieldScoutedFlag = false
        )

        // Day 0: Basal NPK
        val day0Alerts = CropCycleEvaluator.evaluateMilestones(
            crops = listOf(unscoutedCane),
            farms = farms,
            referenceMillis = day0Millis,
            language = AppLanguage.EN
        )
        assertEquals(1, day0Alerts.size)
        assertEquals(0, day0Alerts.first().elapsedDays)
        assertEquals(MilestoneType.FERTILIZATION, day0Alerts.first().type)

        // Day 35 with fieldScoutedFlag = false -> MUST prompt for scouting first
        val scoutingAlerts = CropCycleEvaluator.evaluateMilestones(
            crops = listOf(unscoutedCane),
            farms = farms,
            referenceMillis = day35Millis,
            language = AppLanguage.EN
        )
        assertEquals(1, scoutingAlerts.size)
        assertEquals(MilestoneType.SCOUTING, scoutingAlerts.first().type)
        assertTrue(scoutingAlerts.first().requiresScouting)
        assertTrue(scoutingAlerts.first().message.contains("Scout", ignoreCase = true))

        // Day 35 with fieldScoutedFlag = true -> Allows pesticide alert
        val scoutedCane = unscoutedCane.copy(fieldScoutedFlag = true)
        val pesticideAlerts = CropCycleEvaluator.evaluateMilestones(
            crops = listOf(scoutedCane),
            farms = farms,
            referenceMillis = day35Millis,
            language = AppLanguage.EN
        )
        assertEquals(1, pesticideAlerts.size)
        assertEquals(MilestoneType.PESTICIDE, pesticideAlerts.first().type)
        assertFalse(pesticideAlerts.first().requiresScouting)
    }

    @Test
    fun weatherRainDefersIrrigationAlertAndFrostTriggersEveningIrrigation() {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sowMillis = sdf.parse("2026-11-01")!!.time
        val refMillis = millisDaysAfter(sowMillis, 32) // Mustard Day 30-35 = Irrigation + Nitrogen

        val farms = listOf(FarmPlot(id = 2, name = "Chowki wala"))
        val crops = listOf(
            CropSeason(
                id = 8,
                cropName = "Mustard",
                seasonName = "2026",
                farmId = 2,
                sowingDate = "2026-11-01",
                isArchived = false
            )
        )

        val rainyWeather = LocalWeatherForecast(
            rainExpected = true,
            rainMm = 18.0,
            minTempC = 14.0,
            maxTempC = 22.0,
            frostRisk = false,
            source = "OPEN_METEO"
        )
        val rainAlerts = CropCycleEvaluator.evaluateMilestones(
            crops = crops,
            farms = farms,
            weather = rainyWeather,
            referenceMillis = refMillis,
            language = AppLanguage.EN
        )
        assertEquals(1, rainAlerts.size)
        assertEquals(IrrigationAdjustment.SKIP_FOR_RAIN, rainAlerts.first().irrigationAdjustment)
        assertTrue(rainAlerts.first().message.contains("18mm"))
        assertTrue(rainAlerts.first().message.contains("Chowki wala"))

        val frostWeather = LocalWeatherForecast(
            rainExpected = false,
            rainMm = 0.0,
            minTempC = 2.0,
            maxTempC = 13.0,
            frostRisk = true,
            source = "OPEN_METEO"
        )
        val frostAlerts = CropCycleEvaluator.evaluateMilestones(
            crops = crops,
            farms = farms,
            weather = frostWeather,
            referenceMillis = refMillis,
            language = AppLanguage.EN
        )
        assertEquals(1, frostAlerts.size)
        assertEquals(IrrigationAdjustment.FROST_PROTECTION, frostAlerts.first().irrigationAdjustment)
        assertTrue(frostAlerts.first().message.contains("frost", ignoreCase = true))
        assertTrue(frostAlerts.first().message.contains("Chowki wala"))
    }

    @Test
    fun openMeteoParserDetectsRainAndFrostThresholds() {
        val sampleJson = """
            {
              "daily": {
                "temperature_2m_min": [3.0, 5.5],
                "temperature_2m_max": [15.0, 17.0],
                "precipitation_sum": [12.4, 0.5]
              }
            }
        """.trimIndent()
        val parsed = WeatherForecastService.parseOpenMeteoJson(sampleJson)
        assertNotNull(parsed)
        assertTrue(parsed!!.rainExpected)
        assertEquals(12.4, parsed.rainMm, 0.01)
        assertTrue(parsed.frostRisk)
        assertEquals(3.0, parsed.minTempC, 0.01)
    }

    @Test
    fun smartAlertsEngineIntegratesWeatherAndCropMilestones() {
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.US)
        val sowMillis = sdf.parse("01-11-2026")!!.time
        val refMillis = millisDaysAfter(sowMillis, 20) // Wheat Day 20-25

        val alerts = SmartAlertsEngine.generateAlerts(
            crops = listOf(CropSeason(id = 1, cropName = "Wheat", seasonName = "2026", farmId = 1, sowingDate = "01-11-2026")),
            farms = listOf(FarmPlot(id = 1, name = "Railway 4")),
            transactions = emptyList(),
            lastBackupTime = "2026-12-01",
            monthZeroBased = Calendar.NOVEMBER,
            referenceMillis = refMillis,
            language = AppLanguage.EN,
            weather = LocalWeatherForecast(rainExpected = true, rainMm = 14.0, minTempC = 16.0, maxTempC = 24.0, frostRisk = false)
        )
        assertTrue(alerts.any { it.message.contains("Railway 4") && it.message.contains("14mm") })
    }
}
