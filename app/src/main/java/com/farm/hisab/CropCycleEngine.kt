package com.farm.hisab

import java.util.Calendar
import kotlin.math.roundToInt

enum class MilestoneType {
    IRRIGATION,
    FERTILIZATION,
    PESTICIDE
}

enum class IrrigationAdjustment {
    NORMAL,
    SKIP_FOR_RAIN,
    FROST_PROTECTION
}

data class CropMilestone(
    val day: Int,
    val type: MilestoneType,
    val actionKey: String,
    val labelEn: String,
    val labelHi: String,
    val labelGu: String,
    val labelMr: String,
    val labelPa: String
) {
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
    val milestones: List<CropMilestone>
)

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
    val title: String,
    val message: String,
    val severity: AlertSeverity
)

object CropCycleTemplates {
    val WHEAT = CropCycleTemplate(
        cropKey = "wheat",
        displayName = "Wheat",
        milestones = listOf(
            CropMilestone(
                day = 21,
                type = MilestoneType.IRRIGATION,
                actionKey = "wheat_cri_irrig",
                labelEn = "First CRI-stage irrigation",
                labelHi = "पहली सिंचाई (ताज जड़ अवस्था)",
                labelGu = "પ્રથમ પિયત (તાજ મૂળ અવસ્થા)",
                labelMr = "पहिले पाणी (मुकुट मूळ अवस्था)",
                labelPa = "ਪਹਿਲੀ ਸਿੰਚਾਈ (ਤਾਜ ਜੜ੍ਹ ਅਵਸਥਾ)"
            ),
            CropMilestone(
                day = 25,
                type = MilestoneType.FERTILIZATION,
                actionKey = "wheat_urea_1",
                labelEn = "First Urea top-dressing",
                labelHi = "पहली यूरिया खाद डालें",
                labelGu = "પ્રથમ યુરિયા ખાતર આપો",
                labelMr = "पहिले युरिया खत द्या",
                labelPa = "ਪਹਿਲੀ ਯੂਰੀਆ ਖਾਦ ਪਾਓ"
            ),
            CropMilestone(
                day = 42,
                type = MilestoneType.IRRIGATION,
                actionKey = "wheat_tiller_irrig",
                labelEn = "Tillering-stage irrigation",
                labelHi = "कल्ले निकलने की अवस्था पर सिंचाई",
                labelGu = "ફૂટ અવસ્થાએ પિયત",
                labelMr = "फुटवे अवस्थेत सिंचन",
                labelPa = "ਸ਼ਾਖਾਵਾਂ ਨਿਕਲਣ ਸਮੇਂ ਸਿੰਚਾਈ"
            ),
            CropMilestone(
                day = 45,
                type = MilestoneType.FERTILIZATION,
                actionKey = "wheat_urea_2",
                labelEn = "Second Urea top-dressing",
                labelHi = "दूसरी यूरिया खाद डालें",
                labelGu = "બીજું યુરિયા ખાતર આપો",
                labelMr = "दुसरे युरिया खत द्या",
                labelPa = "ਦੂਜੀ ਯੂਰੀਆ ਖਾਦ ਪਾਓ"
            ),
            CropMilestone(
                day = 55,
                type = MilestoneType.PESTICIDE,
                actionKey = "wheat_pest_spray",
                labelEn = "Aphid & yellow rust spray check",
                labelHi = "माहू व पीला रतुआ कीट-नाशक जांच व स्प्रे",
                labelGu = "મોલોમશી અને પીળા ગેરુ માટે છંટકાવ તપાસ",
                labelMr = "मावा व पिवळा तांबेरा कीडनाशक फवारणी तपासणी",
                labelPa = "ਤੇਲਾ ਅਤੇ ਪੀਲੀ ਕੁੰਗੀ ਲਈ ਸਪਰੇਅ ਜਾਂਚ"
            ),
            CropMilestone(
                day = 65,
                type = MilestoneType.IRRIGATION,
                actionKey = "wheat_jointing_irrig",
                labelEn = "Jointing-stage irrigation",
                labelHi = "गांठ बनने की अवस्था पर सिंचाई",
                labelGu = "ગાંઠ અવસ્થાએ પિયત",
                labelMr = "कांडी अवस्थेत सिंचन",
                labelPa = "ਗੰਢਾਂ ਬਣਨ ਸਮੇਂ ਸਿੰਚਾਈ"
            ),
            CropMilestone(
                day = 85,
                type = MilestoneType.IRRIGATION,
                actionKey = "wheat_flowering_irrig",
                labelEn = "Flowering-stage irrigation",
                labelHi = "बाली व फूल अवस्था पर सिंचाई",
                labelGu = "ફૂલ અવસ્થાએ પિયત",
                labelMr = "फुलोरा अवस्थेत सिंचन",
                labelPa = "ਸਿੱਟੇ ਨਿਕਲਣ ਸਮੇਂ ਸਿੰਚਾਈ"
            ),
            CropMilestone(
                day = 105,
                type = MilestoneType.IRRIGATION,
                actionKey = "wheat_milking_irrig",
                labelEn = "Grain-filling irrigation",
                labelHi = "दाना भरने (दुधिया अवस्था) पर सिंचाई",
                labelGu = "દાણા ભરાવાની અવસ્થાએ પિયત",
                labelMr = "दाणे भरण्याच्या अवस्थेत सिंचन",
                labelPa = "ਦਾਣੇ ਭਰਨ ਸਮੇਂ ਸਿੰਚਾਈ"
            )
        )
    )

    val SUGARCANE = CropCycleTemplate(
        cropKey = "sugarcane",
        displayName = "Sugarcane",
        milestones = listOf(
            CropMilestone(
                day = 15,
                type = MilestoneType.IRRIGATION,
                actionKey = "cane_germ_irrig",
                labelEn = "Light germination irrigation",
                labelHi = "अंकुरण के लिए हल्की सिंचाई",
                labelGu = "અંકુરણ માટે હળવું પિયત",
                labelMr = "उगवणीसाठी हलके सिंचन",
                labelPa = "ਉਗਣ ਲਈ ਹਲਕੀ ਸਿੰਚਾਈ"
            ),
            CropMilestone(
                day = 21,
                type = MilestoneType.IRRIGATION,
                actionKey = "cane_21d_irrig",
                labelEn = "21-day establishment irrigation",
                labelHi = "21 दिन पर जड़ मजबूती सिंचाई",
                labelGu = "21 દિવસે મૂળ મજબૂતી માટે પિયત",
                labelMr = "21 दिवसांनी मुळे धरण्यासाठी सिंचन",
                labelPa = "21 ਦਿਨਾਂ ਤੇ ਜੜ੍ਹ ਮਜ਼ਬੂਤੀ ਲਈ ਸਿੰਚਾਈ"
            ),
            CropMilestone(
                day = 30,
                type = MilestoneType.FERTILIZATION,
                actionKey = "cane_fert_1",
                labelEn = "First Nitrogen & Potash fertilization",
                labelHi = "पहली नाइट्रोजन व पोटाश खाद डालें",
                labelGu = "પ્રથમ નાઇટ્રોજન અને પોટાશ ખાતર આપો",
                labelMr = "पहिले नत्र व पालाश खत द्या",
                labelPa = "ਪਹਿਲੀ ਨਾਈਟ੍ਰੋਜਨ ਅਤੇ ਪੋਟਾਸ਼ ਖਾਦ ਪਾਓ"
            ),
            CropMilestone(
                day = 45,
                type = MilestoneType.PESTICIDE,
                actionKey = "cane_shoot_borer",
                labelEn = "Early shoot borer inspection & spray",
                labelHi = "अगेती तना छेदक कीट जांच व स्प्रे",
                labelGu = "અગેતરા ગાભમારા માટે દવા છંટકાવ તપાસ",
                labelMr = "खोडकीड तपासणी व कीटकनाशक फवारणी",
                labelPa = "ਅਗੇਤੇ ਗੜੂੰਏਂ ਦੀ ਜਾਂਚ ਅਤੇ ਸਪਰੇਅ"
            ),
            CropMilestone(
                day = 60,
                type = MilestoneType.IRRIGATION,
                actionKey = "cane_tiller_irrig",
                labelEn = "Tillering-stage irrigation",
                labelHi = "कल्ले अवस्था पर सिंचाई",
                labelGu = "ફૂટ અવસ્થાએ પિયત",
                labelMr = "फुटवे अवस्थेत सिंचन",
                labelPa = "ਸ਼ਾਖਾਵਾਂ ਸਮੇਂ ਸਿੰਚਾਈ"
            ),
            CropMilestone(
                day = 75,
                type = MilestoneType.FERTILIZATION,
                actionKey = "cane_fert_2",
                labelEn = "Second Urea dose & earthing-up",
                labelHi = "दूसरी यूरिया खाद व मिट्टी चढ़ाएं",
                labelGu = "બીજું યુરિયા ખાતર અને પાળા ચઢાવો",
                labelMr = "दुसरा युरिया हप्ता व भरणी करा",
                labelPa = "ਦੂਜੀ ਯੂਰੀਆ ਖਾਦ ਅਤੇ ਮਿੱਟੀ ਚੜ੍ਹਾਓ"
            ),
            CropMilestone(
                day = 90,
                type = MilestoneType.IRRIGATION,
                actionKey = "cane_growth_irrig",
                labelEn = "Grand-growth irrigation",
                labelHi = "तीव्र बढ़वार अवस्था पर सिंचाई",
                labelGu = "વૃદ્ધિ અવસ્થાએ પિયત",
                labelMr = "वाढीच्या अवस्थेत सिंचन",
                labelPa = "ਤੇਜ਼ ਵਾਧੇ ਸਮੇਂ ਸਿੰਚਾਈ"
            ),
            CropMilestone(
                day = 105,
                type = MilestoneType.PESTICIDE,
                actionKey = "cane_top_borer",
                labelEn = "Top borer & pyrilla spray check",
                labelHi = "चोटी बेधक व पायरिला कीट स्प्रे जांच",
                labelGu = "ટોચ કોરી ખાનાર અને પાયરિલા છંટકાવ તપાસ",
                labelMr = "शेंडा अळी व पायरिला फवारणी तपासणी",
                labelPa = "ਚੋਟੀ ਦੇ ਗੜੂੰਏਂ ਅਤੇ ਪਾਈਰੀਲਾ ਸਪਰੇਅ ਜਾਂਚ"
            ),
            CropMilestone(
                day = 120,
                type = MilestoneType.IRRIGATION,
                actionKey = "cane_mid_irrig",
                labelEn = "Mid-season cane irrigation",
                labelHi = "गन्ने की नियमित सिंचाई",
                labelGu = "શેરડીનું નિયમિત પિયત",
                labelMr = "ऊस नियमित सिंचन",
                labelPa = "ਗੰਨੇ ਦੀ ਨਿਯਮਤ ਸਿੰਚਾਈ"
            )
        )
    )

    val MUSTARD = CropCycleTemplate(
        cropKey = "mustard",
        displayName = "Mustard",
        milestones = listOf(
            CropMilestone(
                day = 20,
                type = MilestoneType.FERTILIZATION,
                actionKey = "mustard_urea_1",
                labelEn = "Thinning & first Urea top-dressing",
                labelHi = "छंटाई व पहली यूरिया खाद डालें",
                labelGu = "પારવણી અને પ્રથમ યુરિયા ખાતર આપો",
                labelMr = "विरळणी व पहिले युरिया खत द्या",
                labelPa = "ਵਿਰਲਾ ਕਰਨਾ ਅਤੇ ਪਹਿਲੀ ਯੂਰੀਆ ਖਾਦ"
            ),
            CropMilestone(
                day = 30,
                type = MilestoneType.IRRIGATION,
                actionKey = "mustard_branch_irrig",
                labelEn = "Pre-flowering / branching irrigation",
                labelHi = "फूल व शाखा अवस्था पर पहली सिंचाई",
                labelGu = "ફૂલ પહેલાં / ડાળી અવસ્થાએ પિયત",
                labelMr = "फुलोरापूर्व व फांद्या अवस्थेत सिंचन",
                labelPa = "ਫੁੱਲ ਆਉਣ ਤੋਂ ਪਹਿਲਾਂ ਸਿੰਚਾਈ"
            ),
            CropMilestone(
                day = 45,
                type = MilestoneType.PESTICIDE,
                actionKey = "mustard_aphid_spray",
                labelEn = "Aphid (Chepa) & sawfly spray check",
                labelHi = "चेपा / माहू व आरा मक्खी कीट स्प्रे जांच",
                labelGu = "મોલોમશી અને આરા માખી માટે છંટકાવ તપાસ",
                labelMr = "मावा व करवत माशी फवारणी तपासणी",
                labelPa = "ਚੇਪਾ / ਤੇਲਾ ਕੀੜੇ ਲਈ ਸਪਰੇਅ ਜਾਂਚ"
            ),
            CropMilestone(
                day = 60,
                type = MilestoneType.IRRIGATION,
                actionKey = "mustard_pod_irrig",
                labelEn = "Pod-formation irrigation",
                labelHi = "फली बनते समय दूसरी सिंचाई",
                labelGu = "શિંગો બનતી વખતે પિયત",
                labelMr = "शेंगा भरण्याच्या अवस्थेत सिंचन",
                labelPa = "ਫਲੀਆਂ ਬਣਨ ਸਮੇਂ ਸਿੰਚਾਈ"
            ),
            CropMilestone(
                day = 75,
                type = MilestoneType.PESTICIDE,
                actionKey = "mustard_blight_spray",
                labelEn = "Alternaria blight & aphid check",
                labelHi = "झुलसा रोग व चेपा कीट जांच",
                labelGu = "સુકારા અને મોલોમશી રોગ તપાસ",
                labelMr = "करपा रोग व मावा तपासणी",
                labelPa = "ਝੁਲਸ ਰੋਗ ਅਤੇ ਤੇਲੇ ਦੀ ਜਾਂਚ"
            )
        )
    )

    val PADDY = CropCycleTemplate(
        cropKey = "paddy",
        displayName = "Paddy",
        milestones = listOf(
            CropMilestone(
                day = 14,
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
                type = MilestoneType.PESTICIDE,
                actionKey = "paddy_borer_spray",
                labelEn = "Stem borer & leaf folder spray check",
                labelHi = "तना छेदक व पत्ती लपेटक कीट जांच व स्प्रे",
                labelGu = "ગાભમારા અને પાન વાળનાર ઈયળ છંટકાવ તપાસ",
                labelMr = "खोडकिडा व पाने गुंडाळणारी अळी फवारणी तपासणी",
                labelPa = "ਤਣਾ ਛੇਦਕ ਅਤੇ ਪੱਤਾ ਲਪੇਟ ਸੁੰਡੀ ਦੀ ਸਪਰੇਅ ਜਾਂਚ"
            ),
            CropMilestone(
                day = 42,
                type = MilestoneType.FERTILIZATION,
                actionKey = "paddy_urea_2",
                labelEn = "Panicle-initiation Urea & Zinc dose",
                labelHi = "बाली अवस्था पर दूसरी यूरिया व जिंक डालें",
                labelGu = "કંટી અવસ્થાએ યુરિયા અને ઝિંક આપો",
                labelMr = "ओंबी अवस्थेत युरिया व झिंक द्या",
                labelPa = "ਗੋਭ ਸਮੇਂ ਯੂਰੀਆ ਅਤੇ ਜ਼ਿੰਕ ਪਾਓ"
            ),
            CropMilestone(
                day = 50,
                type = MilestoneType.IRRIGATION,
                actionKey = "paddy_boot_irrig",
                labelEn = "Booting-stage irrigation",
                labelHi = "गभोट अवस्था पर सिंचाई",
                labelGu = "ગોભ અવસ્થાએ પિયત",
                labelMr = "पोटरी अवस्थेत सिंचन",
                labelPa = "ਗੋਭ ਅਵਸਥਾ ਸਮੇਂ ਸਿੰਚਾਈ"
            ),
            CropMilestone(
                day = 65,
                type = MilestoneType.PESTICIDE,
                actionKey = "paddy_bph_spray",
                labelEn = "Brown planthopper & blast spray check",
                labelHi = "भूरा माहू व झोंका रोग स्प्रे जांच",
                labelGu = "ભૂરા ચૂસિયા અને બ્લાસ્ટ રોગ છંટકાવ તપાસ",
                labelMr = "तपकिरी तुडतुडे व करपा फवारणी तपासणी",
                labelPa = "ਭੂਰੇ ਟਿੱਡੇ ਅਤੇ ਭੁਰੜ ਰੋਗ ਲਈ ਸਪਰੇਅ ਜਾਂਚ"
            ),
            CropMilestone(
                day = 80,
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

    val ALL: List<CropCycleTemplate> = listOf(WHEAT, SUGARCANE, MUSTARD, PADDY)

    fun templateForCrop(cropName: String): CropCycleTemplate? {
        val lower = cropName.trim().lowercase()
        return when {
            lower.contains("wheat") || lower.contains("gehun") || lower.contains("kanak") -> WHEAT
            lower.contains("sugarcane") || lower.contains("cane") || lower.contains("ganna") -> SUGARCANE
            lower.contains("mustard") || lower.contains("sarson") || lower.contains("rai") -> MUSTARD
            lower.contains("paddy") || lower.contains("rice") || lower.contains("dhan") || lower.contains("basmati") -> PADDY
            else -> null
        }
    }
}

object CropCycleEvaluator {
    private const val MILESTONE_WINDOW_DAYS = 1

    fun evaluateMilestones(
        crops: List<CropSeason>,
        farms: List<FarmPlot>,
        weather: LocalWeatherForecast? = null,
        referenceMillis: Long = System.currentTimeMillis(),
        language: AppLanguage = AppLanguage.EN,
        windowDays: Int = MILESTONE_WINDOW_DAYS
    ): List<CropMilestoneAlert> {
        val farmMap = farms.associateBy { it.id }
        val results = mutableListOf<CropMilestoneAlert>()

        crops.filter { !it.isArchived }.forEach { crop ->
            val elapsedDays = SmartAlertsEngine.calculateCropDays(crop.sowingDate, referenceMillis) ?: return@forEach
            val farmName = crop.farmId?.let { farmMap[it]?.name } ?: defaultFarmLabel(language)
            val template = CropCycleTemplates.templateForCrop(crop.cropName)

            val milestones = template?.milestones ?: fallbackMilestones(crop.cropName)
            val dueMilestone = milestones
                .filter { elapsedDays in it.day..(it.day + windowDays) }
                .minByOrNull { elapsedDays - it.day }

            if (dueMilestone != null) {
                results.add(
                    buildMilestoneAlert(
                        crop = crop,
                        farmName = farmName,
                        elapsedDays = elapsedDays,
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
                type = MilestoneType.PESTICIDE,
                actionKey = "generic_pest_1",
                labelEn = "Pest inspection & protective spray",
                labelHi = "कीट जांच व सुरक्षा स्प्रे",
                labelGu = "જીવાત તપાસ અને છંટકાવ",
                labelMr = "कीड तपासणी व फवारणी",
                labelPa = "ਕੀੜੇ ਦੀ ਜਾਂਚ ਅਤੇ ਸਪਰੇਅ"
            ),
            CropMilestone(
                day = irrigInterval * 2,
                type = MilestoneType.IRRIGATION,
                actionKey = "generic_irrig_2",
                labelEn = "Second scheduled irrigation",
                labelHi = "दूसरी नियमित सिंचाई",
                labelGu = "બીજું નિયમિત પિયત",
                labelMr = "दुसरे नियमित सिंचन",
                labelPa = "ਦੂਜੀ ਨਿਯਮਤ ਸਿੰਚਾਈ"
            )
        )
    }

    private fun buildMilestoneAlert(
        crop: CropSeason,
        farmName: String,
        elapsedDays: Int,
        milestone: CropMilestone,
        weather: LocalWeatherForecast?,
        language: AppLanguage
    ): CropMilestoneAlert {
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
                        AppLanguage.HI -> "दिन $elapsedDays: बारिश की संभावना — सिंचाई टालें ($farmName)"
                        AppLanguage.GU -> "દિવસ $elapsedDays: વરસાદની આગાહી — પિયત મુલતવી રાખો ($farmName)"
                        AppLanguage.MR -> "दिवस $elapsedDays: पावसाचा अंदाज — सिंचन पुढे ढकला ($farmName)"
                        AppLanguage.PA -> "ਦਿਨ $elapsedDays: ਮੀਂਹ ਦੀ ਸੰਭਾਵਨਾ — ਸਿੰਚਾਈ ਰੋਕੋ ($farmName)"
                        AppLanguage.EN -> "Day $elapsedDays: Rain Forecast — Hold Irrigation ($farmName)"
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
                        AppLanguage.HI -> "दिन $elapsedDays: पाला चेतावनी — शाम को हल्की सिंचाई ($farmName)"
                        AppLanguage.GU -> "દિવસ $elapsedDays: હિમ ચેતવણી — સાંજે હળવું પિયત ($farmName)"
                        AppLanguage.MR -> "दिवस $elapsedDays: दव सतर्कता — संध्याकाळी हलके पाणी ($farmName)"
                        AppLanguage.PA -> "ਦਿਨ $elapsedDays: ਕੋਹਰਾ ਚੇਤਾਵਨੀ — ਸ਼ਾਮ ਨੂੰ ਹਲਕੀ ਸਿੰਚਾਈ ($farmName)"
                        AppLanguage.EN -> "Day $elapsedDays: Frost Risk ($tempStr) — Evening Irrigation ($farmName)"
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
                }
                val sev = if (milestone.type == MilestoneType.PESTICIDE) AlertSeverity.INFO else AlertSeverity.WARNING
                Triple(
                    when (language) {
                        AppLanguage.HI -> "दिन $elapsedDays: $typeLabel — $farmName"
                        AppLanguage.GU -> "દિવસ $elapsedDays: $typeLabel — $farmName"
                        AppLanguage.MR -> "दिवस $elapsedDays: $typeLabel — $farmName"
                        AppLanguage.PA -> "ਦਿਨ $elapsedDays: $typeLabel — $farmName"
                        AppLanguage.EN -> "Day $elapsedDays: $typeLabel Due — $farmName"
                    },
                    when (language) {
                        AppLanguage.HI -> "$farmName में ${crop.cropName} (दिन $elapsedDays): $actionText।"
                        AppLanguage.GU -> "$farmName ખાતે ${crop.cropName} (દિવસ $elapsedDays): $actionText."
                        AppLanguage.MR -> "$farmName येथील ${crop.cropName} (दिवस $elapsedDays): $actionText."
                        AppLanguage.PA -> "$farmName ਵਿੱਚ ${crop.cropName} (ਦਿਨ $elapsedDays): $actionText।"
                        AppLanguage.EN -> "${crop.cropName} at $farmName (Day $elapsedDays): $actionText."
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
            elapsedDays = elapsedDays,
            milestoneDay = milestone.day,
            type = milestone.type,
            irrigationAdjustment = adjustment,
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
