package com.farm.hisab

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

enum class MilestoneType {
    IRRIGATION,
    FERTILIZATION,
    PESTICIDE,
    SCOUTING,
    CULTIVATION,
    HARVEST
}

enum class IrrigationAdjustment {
    NORMAL,
    SKIP_FOR_RAIN,
    FROST_PROTECTION
}

data class CropMilestone(
    val day: Int,
    val dayEnd: Int = day,
    val type: MilestoneType,
    val actionKey: String,
    val labelEn: String,
    val labelHi: String,
    val labelGu: String,
    val labelMr: String,
    val labelPa: String
) {
    fun matchesAge(ageDays: Int): Boolean = ageDays in day..dayEnd

    fun localizedAction(language: AppLanguage): String = when (language) {
        AppLanguage.EN -> labelEn
        AppLanguage.HI -> labelHi
        AppLanguage.GU -> labelGu
        AppLanguage.MR -> labelMr
        AppLanguage.PA -> labelPa
    }
}

data class CropCycleTemplate(
    val cropKey: String,
    val displayName: String,
    val stageThresholds: List<CropMilestone>
) {
    /** Alias kept for existing callers. */
    val milestones: List<CropMilestone> get() = stageThresholds
}

data class LocalWeatherForecast(
    val rainExpected: Boolean,
    val rainMm: Double = 0.0,
    val minTempC: Double = 20.0,
    val maxTempC: Double = 30.0,
    val frostRisk: Boolean = minTempC <= 4.0,
    val source: String = "SEASONAL"
)

data class CropMilestoneAlert(
    val notificationId: String,
    val cropId: Int,
    val cropName: String,
    val farmName: String,
    val elapsedDays: Int,
    val milestoneDay: Int,
    val type: MilestoneType,
    val irrigationAdjustment: IrrigationAdjustment,
    val requiresScouting: Boolean = false,
    val title: String,
    val message: String,
    val severity: AlertSeverity
)

object CropCycleTemplates {
    // 1. Wheat (Short Duration)
    val WHEAT = CropCycleTemplate(
        cropKey = "wheat",
        displayName = "Wheat",
        stageThresholds = listOf(
            CropMilestone(
                day = 20,
                dayEnd = 25,
                type = MilestoneType.IRRIGATION,
                actionKey = "wheat_cri_irrig_urea",
                labelEn = "CRI stage — Irrigation & Nitrogen top-dressing",
                labelHi = "ताज जड़ (CRI) अवस्था — सिंचाई व नाइट्रोजन खाद डालें",
                labelGu = "તાજ મૂળ (CRI) અવસ્થા — પિયત અને નાઇટ્રોજન ખાતર આપો",
                labelMr = "मुकुट मूळ (CRI) अवस्था — सिंचन व नत्र खत द्या",
                labelPa = "ਤਾਜ ਜੜ੍ਹ (CRI) ਅਵਸਥਾ — ਸਿੰਚਾਈ ਅਤੇ ਨਾਈਟ੍ਰੋਜਨ ਖਾਦ ਪਾਓ"
            ),
            CropMilestone(
                day = 40,
                dayEnd = 45,
                type = MilestoneType.IRRIGATION,
                actionKey = "wheat_tillering_irrig",
                labelEn = "Tillering stage — Irrigation",
                labelHi = "कल्ले अवस्था — सिंचाई करें",
                labelGu = "ફૂટ અવસ્થા — પિયત આપો",
                labelMr = "फुटवे अवस्था — सिंचन करा",
                labelPa = "ਸ਼ਾਖਾਵਾਂ ਨਿਕਲਣ ਸਮੇਂ — ਸਿੰਚਾਈ ਕਰੋ"
            ),
            CropMilestone(
                day = 80,
                dayEnd = 90,
                type = MilestoneType.IRRIGATION,
                actionKey = "wheat_jointing_milking_irrig",
                labelEn = "Jointing / Milking — Critical Irrigation",
                labelHi = "गांठ / दुधिया अवस्था — आवश्यक सिंचाई",
                labelGu = "ગાંઠ / દૂધિયા અવસ્થા — મહત્વનું પિયત",
                labelMr = "कांडी / दुधाळ अवस्था — महत्त्वाचे सिंचन",
                labelPa = "ਗੰਢਾਂ / ਦੁੱਧ ਭਰਨ ਸਮੇਂ — ਜ਼ਰੂਰੀ ਸਿੰਚਾਈ"
            ),
            CropMilestone(
                day = 120,
                dayEnd = 135,
                type = MilestoneType.HARVEST,
                actionKey = "wheat_harvest_ready",
                labelEn = "Harvest readiness check",
                labelHi = "कटाई के लिए फसल तैयारी जांच",
                labelGu = "લણણી માટે પાક તૈયારી તપાસ",
                labelMr = "कापणी तयारी तपासणी",
                labelPa = "ਵਾਢੀ ਦੀ ਤਿਆਰੀ ਜਾਂਚ"
            )
        )
    )

    // 2. Sugarcane (Long Duration)
    val SUGARCANE = CropCycleTemplate(
        cropKey = "sugarcane",
        displayName = "Sugarcane",
        stageThresholds = listOf(
            CropMilestone(
                day = 0,
                dayEnd = 2,
                type = MilestoneType.FERTILIZATION,
                actionKey = "cane_basal_npk",
                labelEn = "Basal NPK application",
                labelHi = "बुवाई पर बेसल NPK खाद डालें",
                labelGu = "વાવણી સમયે બેઝલ NPK ખાતર આપો",
                labelMr = "लागवडीवेळी बेसल NPK खत द्या",
                labelPa = "ਬਿਜਾਈ ਸਮੇਂ ਬੇਸਲ NPK ਖਾਦ ਪਾਓ"
            ),
            CropMilestone(
                day = 20,
                dayEnd = 22,
                type = MilestoneType.IRRIGATION,
                actionKey = "cane_establishment_irrig",
                labelEn = "Establishment irrigation",
                labelHi = "अंकुरण व जड़ मजबूती सिंचाई",
                labelGu = "અંકુરણ અને મૂળ મજબૂતી પિયત",
                labelMr = "उगवण व मूळ मजबुती सिंचन",
                labelPa = "ਉਗਣ ਅਤੇ ਜੜ੍ਹ ਮਜ਼ਬੂਤੀ ਲਈ ਸਿੰਚਾਈ"
            ),
            CropMilestone(
                day = 30,
                dayEnd = 45,
                type = MilestoneType.PESTICIDE,
                actionKey = "cane_shoot_borer_check",
                labelEn = "Early shoot borer check & targeted spray",
                labelHi = "अगेती तना छेदक कीट जांच व स्प्रे",
                labelGu = "અગેતરા ગાભમારાની તપાસ અને છંટકાવ",
                labelMr = "खोडकिडा तपासणी व कीटकनाशक फवारणी",
                labelPa = "ਅਗੇਤੇ ਗੜੂੰਏਂ ਦੀ ਜਾਂਚ ਅਤੇ ਸਪਰੇਅ"
            ),
            CropMilestone(
                day = 90,
                dayEnd = 95,
                type = MilestoneType.FERTILIZATION,
                actionKey = "cane_earthing_nitrogen",
                labelEn = "Earthing-up + Nitrogen split",
                labelHi = "मिट्टी चढ़ाएं + नाइट्रोजन खाद डालें",
                labelGu = "પાળા ચઢાવો + નાઇટ્રોજન ખાતર આપો",
                labelMr = "भरणी करा + नत्र खताचा हप्ता द्या",
                labelPa = "ਮਿੱਟੀ ਚੜ੍ਹਾਓ + ਨਾਈਟ੍ਰੋਜਨ ਖਾਦ ਪਾਓ"
            ),
            CropMilestone(
                day = 270,
                dayEnd = 330,
                type = MilestoneType.HARVEST,
                actionKey = "cane_maturation_surveillance",
                labelEn = "Maturation surveillance & harvest planning",
                labelHi = "गन्ना पकने की निगरानी व कटाई योजना",
                labelGu = "શેરડી પાકવાની દેખરેખ અને લણણી આયોજન",
                labelMr = "ऊस पक्वता निरीक्षण व तोडणी नियोजन",
                labelPa = "ਗੰਨੇ ਦੇ ਪੱਕਣ ਦੀ ਨਿਗਰਾਨੀ ਅਤੇ ਕਟਾਈ ਯੋਜਨਾ"
            )
        )
    )

    // 3. Mustard
    val MUSTARD = CropCycleTemplate(
        cropKey = "mustard",
        displayName = "Mustard",
        stageThresholds = listOf(
            CropMilestone(
                day = 20,
                dayEnd = 25,
                type = MilestoneType.CULTIVATION,
                actionKey = "mustard_thinning",
                labelEn = "Thinning of crowded seedlings",
                labelHi = "सरसों की छंटाई (विरलीकरण) करें",
                labelGu = "રાયડાની પારવણી કરો",
                labelMr = "मोहरीची विरळणी करा",
                labelPa = "ਸਰ੍ਹੋਂ ਨੂੰ ਵਿਰਲਾ ਕਰੋ"
            ),
            CropMilestone(
                day = 30,
                dayEnd = 35,
                type = MilestoneType.IRRIGATION,
                actionKey = "mustard_irrig_nitrogen",
                labelEn = "Irrigation + Nitrogen top-dressing",
                labelHi = "सिंचाई + नाइट्रोजन खाद डालें",
                labelGu = "પિયત + નાઇટ્રોજન ખાતર આપો",
                labelMr = "सिंचन + नत्र खत द्या",
                labelPa = "ਸਿੰਚਾਈ + ਨਾਈਟ੍ਰੋਜਨ ਖਾਦ ਪਾਓ"
            ),
            CropMilestone(
                day = 65,
                dayEnd = 75,
                type = MilestoneType.PESTICIDE,
                actionKey = "mustard_aphid_pesticide",
                labelEn = "Aphid scouting + targeted pesticide spray",
                labelHi = "चेपा/माहू जांच + लक्षित कीटनाशक स्प्रे",
                labelGu = "મોલોમશી તપાસ + લક્ષિત દવા છંટકાવ",
                labelMr = "मावा पाहणी + कीटकनाशक फवारणी",
                labelPa = "ਚੇਪਾ/ਤੇਲਾ ਜਾਂਚ + ਕੀਟਨਾਸ਼ਕ ਸਪਰੇਅ"
            ),
            CropMilestone(
                day = 110,
                dayEnd = 125,
                type = MilestoneType.HARVEST,
                actionKey = "mustard_harvest",
                labelEn = "Pod maturity & harvest",
                labelHi = "फली पकने पर कटाई",
                labelGu = "શિંગો પાકતા લણણી",
                labelMr = "शेंगा पक्व होऊन कापणी",
                labelPa = "ਫਲੀਆਂ ਪੱਕਣ ਤੇ ਵਾਢੀ"
            )
        )
    )

    // 4. Moong / Pulses
    val MOONG = CropCycleTemplate(
        cropKey = "moong",
        displayName = "Moong / Pulses",
        stageThresholds = listOf(
            CropMilestone(
                day = 15,
                dayEnd = 20,
                type = MilestoneType.CULTIVATION,
                actionKey = "moong_weed_mgmt",
                labelEn = "Weed management & hoeing",
                labelHi = "निराई-गुड़ाई व खरपतवार नियंत्रण",
                labelGu = "નીંદણ નિયંત્રણ અને ગોડ",
                labelMr = "तण नियंत्रण व कोळपणी",
                labelPa = "ਨਦੀਨਾਂ ਦੀ ਰੋਕਥਾਮ ਅਤੇ ਗੋਡੀ"
            ),
            CropMilestone(
                day = 25,
                dayEnd = 30,
                type = MilestoneType.IRRIGATION,
                actionKey = "moong_flower_irrig",
                labelEn = "Irrigation + flower initiation care",
                labelHi = "फूल आने की अवस्था पर सिंचाई",
                labelGu = "ફૂલ આવવાની અવસ્થાએ પિયત",
                labelMr = "फुलोरा अवस्थेत सिंचन",
                labelPa = "ਫੁੱਲ ਆਉਣ ਸਮੇਂ ਸਿੰਚਾਈ"
            ),
            CropMilestone(
                day = 60,
                dayEnd = 70,
                type = MilestoneType.HARVEST,
                actionKey = "moong_pod_harvest",
                labelEn = "Pod maturity & harvest",
                labelHi = "फली पकने पर तुड़ाई/कटाई",
                labelGu = "શિંગો પાકતા લણણી",
                labelMr = "शेंगा पक्व होऊन काढणी",
                labelPa = "ਫਲੀਆਂ ਪੱਕਣ ਤੇ ਤੁੜਾਈ/ਵਾਢੀ"
            )
        )
    )

    // 5. Paddy / Rice (retained for compatibility)
    val PADDY = CropCycleTemplate(
        cropKey = "paddy",
        displayName = "Paddy",
        stageThresholds = listOf(
            CropMilestone(
                day = 14,
                dayEnd = 16,
                type = MilestoneType.IRRIGATION,
                actionKey = "paddy_water_1",
                labelEn = "Maintain 2-5 cm standing water",
                labelHi = "खेत में 2-5 सेमी पानी बनाए रखें",
                labelGu = "ખેતરમાં 2-5 સેમી પાણી જાળવો",
                labelMr = "शेतात 2-5 सेमी पाणी पातळी राखा",
                labelPa = "ਖੇਤ ਵਿੱਚ 2-5 ਸੈ.ਮੀ. ਪਾਣੀ ਰੱਖੋ"
            ),
            CropMilestone(
                day = 21,
                dayEnd = 24,
                type = MilestoneType.FERTILIZATION,
                actionKey = "paddy_urea_1",
                labelEn = "First Urea top-dressing",
                labelHi = "पहली यूरिया खाद डालें",
                labelGu = "પ્રથમ યુરિયા ખાતર આપો",
                labelMr = "पहिले युरिया खत द्या",
                labelPa = "ਪਹਿਲੀ ਯੂਰੀਆ ਖਾਦ ਪਾਓ"
            ),
            CropMilestone(
                day = 35,
                dayEnd = 40,
                type = MilestoneType.PESTICIDE,
                actionKey = "paddy_borer_spray",
                labelEn = "Stem borer & leaf folder spray check",
                labelHi = "तना छेदक व पत्ती लपेटक कीट जांच व स्प्रे",
                labelGu = "ગાભમારા અને પાન વાળનાર ઈયળ છંટકાવ તપાસ",
                labelMr = "खोडकिडा व पाने गुंडाळणारी अळी फवारणी तपासणी",
                labelPa = "ਤਣਾ ਛੇਦਕ ਅਤੇ ਪੱਤਾ ਲਪੇਟ ਸੁੰਡੀ ਦੀ ਸਪਰੇਅ ਜਾਂਚ"
            ),
            CropMilestone(
                day = 80,
                dayEnd = 90,
                type = MilestoneType.IRRIGATION,
                actionKey = "paddy_grain_irrig",
                labelEn = "Flowering & grain-filling irrigation",
                labelHi = "फूल व दाना भरने पर सिंचाई",
                labelGu = "ફૂલ અને દાણા ભરાવાની અવસ્થાએ પિયત",
                labelMr = "फुलोरा व दाणे भरण्याच्या अवस्थेत सिंचन",
                labelPa = "ਫੁੱਲ ਅਤੇ ਦਾਣੇ ਭਰਨ ਸਮੇਂ ਸਿੰਚਾਈ"
            )
        )
    )

    val ALL: List<CropCycleTemplate> = listOf(WHEAT, SUGARCANE, MUSTARD, MOONG, PADDY)

    fun templateForCrop(cropName: String): CropCycleTemplate? {
        val lower = cropName.trim().lowercase()
        return when {
            lower.contains("wheat") || lower.contains("gehun") || lower.contains("kanak") -> WHEAT
            lower.contains("sugarcane") || lower.contains("cane") || lower.contains("ganna") -> SUGARCANE
            lower.contains("mustard") || lower.contains("sarson") || lower.contains("rai") -> MUSTARD
            lower.contains("moong") || lower.contains("mung") || lower.contains("pulse") || lower.contains("dal") || lower.contains("urad") || lower.contains("chana") -> MOONG
            lower.contains("paddy") || lower.contains("rice") || lower.contains("dhan") || lower.contains("basmati") -> PADDY
            else -> null
        }
    }
}

object CropCycleEvaluator {
    /**
     * Relative crop age: (Current Date - Sowing Date) in integer days.
     * Day 0 = sowing date.
     */
    fun calculateCropAge(sowingDate: String, referenceMillis: Long = System.currentTimeMillis()): Int? {
        val trimmed = sowingDate.trim()
        if (trimmed.isBlank()) return null
        val patterns = listOf("dd-MM-yyyy", "yyyy-MM-dd")
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US)
                sdf.isLenient = false
                val parsed = sdf.parse(trimmed) ?: continue
                val diffDays = TimeUnit.MILLISECONDS.toDays(referenceMillis - parsed.time).toInt()
                return diffDays.coerceAtLeast(0)
            } catch (_: Exception) {
                // try next pattern
            }
        }
        return null
    }

    fun evaluateMilestones(
        crops: List<CropSeason>,
        farms: List<FarmPlot>,
        weather: LocalWeatherForecast? = null,
        referenceMillis: Long = System.currentTimeMillis(),
        language: AppLanguage = AppLanguage.EN,
        windowDays: Int = 0
    ): List<CropMilestoneAlert> {
        val farmMap = farms.associateBy { it.id }
        val results = mutableListOf<CropMilestoneAlert>()

        crops.filter { !it.isArchived }.forEach { crop ->
            val cropAge = calculateCropAge(crop.sowingDate, referenceMillis) ?: return@forEach
            val farmName = crop.farmId?.let { farmMap[it]?.name } ?: defaultFarmLabel(language)
            val template = CropCycleTemplates.templateForCrop(crop.cropName)
            val milestones = template?.stageThresholds ?: fallbackMilestones(crop.cropName)

            val dueMilestone = milestones.firstOrNull { m ->
                cropAge in m.day..(m.dayEnd + windowDays)
            }

            if (dueMilestone != null) {
                results.add(
                    buildMilestoneAlert(
                        crop = crop,
                        farmName = farmName,
                        cropAge = cropAge,
                        milestone = dueMilestone,
                        weather = weather,
                        language = language
                    )
                )
            }
        }
        return results
    }

    private fun fallbackMilestones(cropName: String): List<CropMilestone> {
        val isWaterHeavy = cropName.lowercase().let { it.contains("veg") || it.contains("potato") }
        val irrigInterval = if (isWaterHeavy) 15 else 21
        return listOf(
            CropMilestone(
                day = irrigInterval,
                dayEnd = irrigInterval + 3,
                type = MilestoneType.IRRIGATION,
                actionKey = "generic_irrig_1",
                labelEn = "Scheduled irrigation",
                labelHi = "नियमित सिंचाई",
                labelGu = "નિયમિત પિયત",
                labelMr = "नियमित सिंचन",
                labelPa = "ਨਿਯਮਤ ਸਿੰਚਾਈ"
            ),
            CropMilestone(
                day = 22,
                dayEnd = 25,
                type = MilestoneType.FERTILIZATION,
                actionKey = "generic_urea_1",
                labelEn = "Urea / fertilizer top-dressing",
                labelHi = "यूरिया / खाद डालें",
                labelGu = "યુરિયા / ખાતર આપો",
                labelMr = "युरिया / खत द्या",
                labelPa = "ਯੂਰੀਆ / ਖਾਦ ਪਾਓ"
            ),
            CropMilestone(
                day = 35,
                dayEnd = 40,
                type = MilestoneType.PESTICIDE,
                actionKey = "generic_pest_1",
                labelEn = "Pest inspection & protective spray",
                labelHi = "कीट जांच व सुरक्षा स्प्रे",
                labelGu = "જીવાત તપાસ અને છંટકાવ",
                labelMr = "कीड तपासणी व फवारणी",
                labelPa = "ਕੀੜੇ ਦੀ ਜਾਂਚ ਅਤੇ ਸਪਰੇਅ"
            )
        )
    }

    private fun buildMilestoneAlert(
        crop: CropSeason,
        farmName: String,
        cropAge: Int,
        milestone: CropMilestone,
        weather: LocalWeatherForecast?,
        language: AppLanguage
    ): CropMilestoneAlert {
        val isSugarcane = CropCycleTemplates.templateForCrop(crop.cropName)?.cropKey == "sugarcane"
        // CRITICAL RULE: For Sugarcane, verify field_scouted_flag before triggering any pesticide notification.
        if (isSugarcane && milestone.type == MilestoneType.PESTICIDE && !crop.fieldScoutedFlag) {
            return CropMilestoneAlert(
                notificationId = "crop_${crop.id}_scouting_${milestone.day}",
                cropId = crop.id,
                cropName = crop.cropName,
                farmName = farmName,
                elapsedDays = cropAge,
                milestoneDay = milestone.day,
                type = MilestoneType.SCOUTING,
                irrigationAdjustment = IrrigationAdjustment.NORMAL,
                requiresScouting = true,
                title = when (language) {
                    AppLanguage.HI -> "दिन $cropAge: कीट सर्वेक्षण आवश्यक — $farmName"
                    AppLanguage.GU -> "દિવસ $cropAge: જીવાત તપાસ જરૂરી — $farmName"
                    AppLanguage.MR -> "दिवस $cropAge: कीड पाहणी आवश्यक — $farmName"
                    AppLanguage.PA -> "ਦਿਨ $cropAge: ਕੀੜੇ ਦੀ ਜਾਂਚ ਜ਼ਰੂਰੀ — $farmName"
                    AppLanguage.EN -> "Day $cropAge: Field Scouting Required — $farmName"
                },
                message = when (language) {
                    AppLanguage.HI -> "$farmName में ${crop.cropName} पर किसी भी कीटनाशक स्प्रे से पहले अगेती तना छेदक कीट का खेत सर्वेक्षण करें।"
                    AppLanguage.GU -> "$farmName ખાતે ${crop.cropName} પર કોઈપણ દવા છંટકાવ પહેલાં ગાભમારા જીવાતની ખેતરમાં તપાસ કરો."
                    AppLanguage.MR -> "$farmName येथील ${crop.cropName} पिकावर कोणतीही फवारणी करण्यापूर्वी खोडकिडीची शेतात पाहणी करा."
                    AppLanguage.PA -> "$farmName ਵਿੱਚ ${crop.cropName} ਤੇ ਕਿਸੇ ਵੀ ਸਪਰੇਅ ਤੋਂ ਪਹਿਲਾਂ ਅਗੇਤੇ ਗੜੂੰਏਂ ਦੀ ਖੇਤ ਵਿੱਚ ਜਾਂਚ ਕਰੋ।"
                    AppLanguage.EN -> "Scout ${crop.cropName} at $farmName for early shoot borer first before triggering any pesticide application."
                },
                severity = AlertSeverity.WARNING
            )
        }

        val adjustment = when {
            milestone.type != MilestoneType.IRRIGATION || weather == null -> IrrigationAdjustment.NORMAL
            weather.rainExpected || weather.rainMm >= 5.0 -> IrrigationAdjustment.SKIP_FOR_RAIN
            weather.frostRisk || weather.minTempC <= 4.0 -> IrrigationAdjustment.FROST_PROTECTION
            else -> IrrigationAdjustment.NORMAL
        }

        val actionText = milestone.localizedAction(language)
        val (title, message, severity) = when (adjustment) {
            IrrigationAdjustment.SKIP_FOR_RAIN -> {
                val rainStr = "${weather!!.rainMm.roundToInt()}mm"
                Triple(
                    when (language) {
                        AppLanguage.HI -> "दिन $cropAge: बारिश की संभावना — सिंचाई टालें ($farmName)"
                        AppLanguage.GU -> "દિવસ $cropAge: વરસાદની આગાહી — પિયત મુલતવી રાખો ($farmName)"
                        AppLanguage.MR -> "दिवस $cropAge: पावसाचा अंदाज — सिंचन पुढे ढकला ($farmName)"
                        AppLanguage.PA -> "ਦਿਨ $cropAge: ਮੀਂਹ ਦੀ ਸੰਭਾਵਨਾ — ਸਿੰਚਾਈ ਰੋਕੋ ($farmName)"
                        AppLanguage.EN -> "Day $cropAge: Rain Forecast — Hold Irrigation ($farmName)"
                    },
                    when (language) {
                        AppLanguage.HI -> "$farmName में ${crop.cropName} की सिंचाई ($actionText) बारिश ($rainStr) के कारण रोकें और जल-निकासी तैयार रखें।"
                        AppLanguage.GU -> "$farmName ખાતે ${crop.cropName} માટે પિયત ($actionText) વરસાદ ($rainStr) ની આગાહીને કારણે મુલતવી રાખો."
                        AppLanguage.MR -> "$farmName येथील ${crop.cropName} साठी सिंचन ($actionText) पावसाच्या ($rainStr) अंदाजामुळे टाळा."
                        AppLanguage.PA -> "$farmName ਵਿੱਚ ${crop.cropName} ਦੀ ਸਿੰਚਾਈ ($actionText) ਮੀਂਹ ($rainStr) ਕਰਕੇ ਰੋਕੋ ਅਤੇ ਨਿਕਾਸੀ ਸਾਫ਼ ਰੱਖੋ।"
                        AppLanguage.EN -> "Skip/hold irrigation ($actionText) for ${crop.cropName} at $farmName — local rain ($rainStr) is forecast."
                    },
                    AlertSeverity.INFO
                )
            }
            IrrigationAdjustment.FROST_PROTECTION -> {
                val tempStr = "${weather!!.minTempC.roundToInt()}°C"
                Triple(
                    when (language) {
                        AppLanguage.HI -> "दिन $cropAge: पाला चेतावनी — शाम को हल्की सिंचाई ($farmName)"
                        AppLanguage.GU -> "દિવસ $cropAge: હિમ ચેતવણી — સાંજે હળવું પિયત ($farmName)"
                        AppLanguage.MR -> "दिवस $cropAge: दव सतर्कता — संध्याकाळी हलके पाणी ($farmName)"
                        AppLanguage.PA -> "ਦਿਨ $cropAge: ਕੋਹਰਾ ਚੇਤਾਵਨੀ — ਸ਼ਾਮ ਨੂੰ ਹਲਕੀ ਸਿੰਚਾਈ ($farmName)"
                        AppLanguage.EN -> "Day $cropAge: Frost Risk ($tempStr) — Evening Irrigation ($farmName)"
                    },
                    when (language) {
                        AppLanguage.HI -> "न्यूनतम तापमान $tempStr: $farmName में ${crop.cropName} को पाले से बचाने के लिए शाम को हल्की सिंचाई ($actionText) करें।"
                        AppLanguage.GU -> "લઘુત્તમ તાપમાન $tempStr: $farmName ખાતે ${crop.cropName} ને હિમથી બચાવવા સાંજે હળવું પિયત ($actionText) આપો."
                        AppLanguage.MR -> "किमान तापमान $tempStr: $farmName येथील ${crop.cropName} पिकाचे दवापासून रक्षण करण्यासाठी संध्याकाळी हलके पाणी ($actionText) द्या."
                        AppLanguage.PA -> "ਘੱਟੋ-ਘੱਟ ਤਾਪਮਾਨ $tempStr: $farmName ਵਿੱਚ ${crop.cropName} ਨੂੰ ਕੋਹਰੇ ਤੋਂ ਬਚਾਉਣ ਲਈ ਸ਼ਾਮ ਨੂੰ ਹਲਕੀ ਸਿੰਚਾਈ ($actionText) ਕਰੋ।"
                        AppLanguage.EN -> "Low temp $tempStr forecast: give light evening irrigation ($actionText) for ${crop.cropName} at $farmName to prevent frost damage."
                    },
                    AlertSeverity.WARNING
                )
            }
            IrrigationAdjustment.NORMAL -> {
                val typeLabel = when (milestone.type) {
                    MilestoneType.IRRIGATION -> when (language) {
                        AppLanguage.HI -> "सिंचाई"
                        AppLanguage.GU -> "પિયત"
                        AppLanguage.MR -> "सिंचन"
                        AppLanguage.PA -> "ਸਿੰਚਾਈ"
                        AppLanguage.EN -> "Irrigation"
                    }
                    MilestoneType.FERTILIZATION -> when (language) {
                        AppLanguage.HI -> "खाद / उर्वरक"
                        AppLanguage.GU -> "ખાતર"
                        AppLanguage.MR -> "खत"
                        AppLanguage.PA -> "ਖਾਦ"
                        AppLanguage.EN -> "Fertilization"
                    }
                    MilestoneType.PESTICIDE -> when (language) {
                        AppLanguage.HI -> "कीटनाशक / स्प्रे"
                        AppLanguage.GU -> "દવા છંટકાવ"
                        AppLanguage.MR -> "कीटकनाशक फवारणी"
                        AppLanguage.PA -> "ਕੀਟਨਾਸ਼ਕ / ਸਪਰੇਅ"
                        AppLanguage.EN -> "Pesticide Spray"
                    }
                    MilestoneType.SCOUTING -> when (language) {
                        AppLanguage.HI -> "कीट सर्वेक्षण"
                        AppLanguage.GU -> "જીવાત તપાસ"
                        AppLanguage.MR -> "कीड पाहणी"
                        AppLanguage.PA -> "ਕੀੜੇ ਦੀ ਜਾਂਚ"
                        AppLanguage.EN -> "Field Scouting"
                    }
                    MilestoneType.CULTIVATION -> when (language) {
                        AppLanguage.HI -> "फसल देखभाल"
                        AppLanguage.GU -> "પાક સંભાળ"
                        AppLanguage.MR -> "पीक काळजी"
                        AppLanguage.PA -> "ਫ਼ਸਲ ਸੰਭਾਲ"
                        AppLanguage.EN -> "Crop Care"
                    }
                    MilestoneType.HARVEST -> when (language) {
                        AppLanguage.HI -> "कटाई तैयारी"
                        AppLanguage.GU -> "લણણી તૈયારી"
                        AppLanguage.MR -> "कापणी तयारी"
                        AppLanguage.PA -> "ਵਾਢੀ ਤਿਆਰੀ"
                        AppLanguage.EN -> "Harvest Readiness"
                    }
                }
                val sev = if (milestone.type == MilestoneType.PESTICIDE || milestone.type == MilestoneType.HARVEST) AlertSeverity.INFO else AlertSeverity.WARNING
                Triple(
                    when (language) {
                        AppLanguage.HI -> "दिन $cropAge: $typeLabel — $farmName"
                        AppLanguage.GU -> "દિવસ $cropAge: $typeLabel — $farmName"
                        AppLanguage.MR -> "दिवस $cropAge: $typeLabel — $farmName"
                        AppLanguage.PA -> "ਦਿਨ $cropAge: $typeLabel — $farmName"
                        AppLanguage.EN -> "Day $cropAge: $typeLabel Due — $farmName"
                    },
                    when (language) {
                        AppLanguage.HI -> "$farmName में ${crop.cropName} (दिन $cropAge): $actionText।"
                        AppLanguage.GU -> "$farmName ખાતે ${crop.cropName} (દિવસ $cropAge): $actionText."
                        AppLanguage.MR -> "$farmName येथील ${crop.cropName} (दिवस $cropAge): $actionText."
                        AppLanguage.PA -> "$farmName ਵਿੱਚ ${crop.cropName} (ਦਿਨ $cropAge): $actionText।"
                        AppLanguage.EN -> "${crop.cropName} at $farmName (Day $cropAge): $actionText."
                    },
                    sev
                )
            }
        }

        return CropMilestoneAlert(
            notificationId = "crop_${crop.id}_day_${milestone.day}_${milestone.actionKey}",
            cropId = crop.id,
            cropName = crop.cropName,
            farmName = farmName,
            elapsedDays = cropAge,
            milestoneDay = milestone.day,
            type = milestone.type,
            irrigationAdjustment = adjustment,
            requiresScouting = false,
            title = title,
            message = message,
            severity = severity
        )
    }

    private fun defaultFarmLabel(language: AppLanguage): String = when (language) {
        AppLanguage.HI -> "खेत"
        AppLanguage.GU -> "ખેતર"
        AppLanguage.MR -> "शेत"
        AppLanguage.PA -> "ਖੇਤ"
        AppLanguage.EN -> "Farm"
    }
}

/**
 * Computes a crop-aware stage label using the crop's template harvest threshold
 * (e.g., Sugarcane ~270 days, Wheat ~120 days, Mustard ~110 days, Moong ~60 days)
 * rather than assuming all crops enter Harvesting at Day 90.
 */
fun computeCropStageLabel(
    crop: CropSeason?,
    referenceMillis: Long = System.currentTimeMillis()
): String {
    if (crop == null) return "Idle"
    if (crop.yieldQuintals > 0.0) return "Harvesting"
    if (crop.sowingDate.isBlank()) return "Active"
    val days = SmartAlertsEngine.calculateCropDays(crop.sowingDate, referenceMillis) ?: return "Active"
    val template = CropCycleTemplates.templateForCrop(crop.cropName)
    val harvestDay = template?.stageThresholds?.lastOrNull()?.day ?: 90
    return when {
        days >= harvestDay -> "Harvesting"
        days <= 25 -> "Sowing"
        else -> "Growing"
    }
}
