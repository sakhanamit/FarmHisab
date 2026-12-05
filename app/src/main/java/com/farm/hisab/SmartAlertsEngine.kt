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
        locationEnabled: Boolean = true,
        language: AppLanguage = AppLanguage.EN
    ): List<SmartAlert> {
        val alerts = mutableListOf<SmartAlert>()
        val farmMap = farms.associateBy { it.id }

        // 1. Dynamic Crop-Cycle Milestone & Irrigation Advisories (Day Counter from sowingDate)
        crops.filter { !it.isArchived }.forEach { crop ->
            val day = calculateCropDays(crop.sowingDate, referenceMillis) ?: return@forEach
            val farmName = crop.farmId?.let { farmMap[it]?.name } ?: when (language) {
                AppLanguage.HI -> "खेत"
                AppLanguage.GU -> "ખેતર"
                AppLanguage.MR -> "शेत"
                AppLanguage.PA -> "ਖੇਤ"
                AppLanguage.EN -> "Farm"
            }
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
                            title = when (language) {
                                AppLanguage.HI -> "दिन $day: यूरिया / खाद का समय"
                                AppLanguage.GU -> "દિવસ $day: યુરિયા / ખાતરનો સમય"
                                AppLanguage.MR -> "दिवस $day: युरिया / खताची वेळ"
                                AppLanguage.PA -> "ਦਿਨ $day: ਯੂਰੀਆ / ਖਾਦ ਦਾ ਸਮਾਂ"
                                AppLanguage.EN -> "Day $day: Urea / Top-Dressing Due"
                            },
                            message = when (language) {
                                AppLanguage.HI -> "दिन $day: $farmName में ${crop.cropName} के लिए यूरिया / खाद डालें।"
                                AppLanguage.GU -> "દિવસ $day: $farmName ખાતે ${crop.cropName} માટે ખાતર / યુરિયા આપો."
                                AppLanguage.MR -> "दिवस $day: $farmName येथील ${crop.cropName} साठी खत / युरिया द्या."
                                AppLanguage.PA -> "ਦਿਨ $day: $farmName ਵਿੱਚ ${crop.cropName} ਲਈ ਯੂਰੀਆ / ਖਾਦ ਪਾਓ।"
                                AppLanguage.EN -> "Day $day: Fertilizer / Urea top-dressing due for ${crop.cropName} at $farmName."
                            },
                            severity = AlertSeverity.WARNING
                        )
                    )
                }
                day in 34..37 || day in 60..63 -> {
                    alerts.add(
                        SmartAlert(
                            id = "spray_${crop.id}_$day",
                            title = when (language) {
                                AppLanguage.HI -> "दिन $day: कीट व स्प्रे जांच"
                                AppLanguage.GU -> "દિવસ $day: જીવાત અને છંટકાવ તપાસ"
                                AppLanguage.MR -> "दिवस $day: कीड व फवारणी तपासणी"
                                AppLanguage.PA -> "ਦਿਨ $day: ਕੀੜੇ ਅਤੇ ਸਪਰੇਅ ਜਾਂਚ"
                                AppLanguage.EN -> "Day $day: Pest & Spray Check"
                            },
                            message = when (language) {
                                AppLanguage.HI -> "दिन $day: $farmName में ${crop.cropName} की जांच करें और सुरक्षा स्प्रे करें।"
                                AppLanguage.GU -> "દિવસ $day: $farmName ખાતે ${crop.cropName} તપાસો અને સુરક્ષા છંટકાવ કરો."
                                AppLanguage.MR -> "दिवस $day: $farmName येथील ${crop.cropName} तपासा आणि फवारणी करा."
                                AppLanguage.PA -> "ਦਿਨ $day: $farmName ਵਿੱਚ ${crop.cropName} ਦੀ ਜਾਂਚ ਅਤੇ ਸਪਰੇਅ ਕਰੋ।"
                                AppLanguage.EN -> "Day $day: Inspect & schedule protective spray for ${crop.cropName} at $farmName."
                            },
                            severity = AlertSeverity.INFO
                        )
                    )
                }
                day >= irrigationInterval && (day % irrigationInterval <= 2) -> {
                    alerts.add(
                        SmartAlert(
                            id = "irrig_${crop.id}_$day",
                            title = when (language) {
                                AppLanguage.HI -> "दिन $day: सिंचाई का समय"
                                AppLanguage.GU -> "દિવસ $day: પિયતનો સમય"
                                AppLanguage.MR -> "दिवस $day: सिंचनाची वेळ"
                                AppLanguage.PA -> "ਦਿਨ $day: ਸਿੰਚਾਈ ਦਾ ਸਮਾਂ"
                                AppLanguage.EN -> "Day $day: Irrigation Due"
                            },
                            message = when (language) {
                                AppLanguage.HI -> "दिन $day: $farmName में ${crop.cropName} की सिंचाई करें।"
                                AppLanguage.GU -> "દિવસ $day: $farmName ખાતે ${crop.cropName} માટે પિયત આપો."
                                AppLanguage.MR -> "दिवस $day: $farmName येथील ${crop.cropName} साठी पाणी द्या."
                                AppLanguage.PA -> "ਦਿਨ $day: $farmName ਵਿੱਚ ${crop.cropName} ਨੂੰ ਪਾਣੀ ਦਿਓ।"
                                AppLanguage.EN -> "Day $day: Irrigation due for ${crop.cropName} at $farmName."
                            },
                            severity = AlertSeverity.WARNING
                        )
                    )
                }
            }
        }

        // 2. Location-aware weather-condition advisory
        val seasonal = when (monthZeroBased) {
            Calendar.JUNE, Calendar.JULY, Calendar.AUGUST, Calendar.SEPTEMBER ->
                SmartAlert(
                    id = "season_monsoon",
                    title = when (language) {
                        AppLanguage.HI -> if (locationEnabled) "बेमौसम बारिश व जल-निकासी चेतावनी" else "मानसून जल-निकासी सलाह"
                        AppLanguage.GU -> if (locationEnabled) "કમોસમી વરસાદ અને નિકાલ ચેતવણી" else "ચોમાસુ નિકાલ સલાહ"
                        AppLanguage.MR -> if (locationEnabled) "अवकाळी पाऊस व निचरा सतर्कता" else "पावसाळी निचरा सल्ला"
                        AppLanguage.PA -> if (locationEnabled) "ਬੇਮੌਸਮੀ ਮੀਂਹ ਅਤੇ ਨਿਕਾਸੀ ਚੇਤਾਵਨੀ" else "ਮਾਨਸੂਨ ਨਿਕਾਸੀ ਸਲਾਹ"
                        AppLanguage.EN -> if (locationEnabled) "Unseasonal Rain & Drainage Watch" else "Monsoon Drainage Advisory"
                    },
                    message = when (language) {
                        AppLanguage.HI -> "भारी बारिश के बाद खेत की जल-निकासी साफ रखें और पत्तियों पर फफूंद की जांच करें।"
                        AppLanguage.GU -> "ભારે વરસાદ પછી ખેતરમાં પાણીનો નિકાલ સાફ રાખો અને પાંદડા તપાસો."
                        AppLanguage.MR -> "मुसळधार पावसानंतर शेतातील पाण्याचा निचरा स्वच्छ ठेवा व पाने तपासा."
                        AppLanguage.PA -> "ਭਾਰੀ ਮੀਂਹ ਤੋਂ ਬਾਅਦ ਖੇਤ ਦੀ ਨਿਕਾਸੀ ਸਾਫ਼ ਰੱਖੋ ਅਤੇ ਪੱਤਿਆਂ ਦੀ ਜਾਂਚ ਕਰੋ।"
                        AppLanguage.EN -> "Watch for heavy/unseasonal rain: clear field drainage and inspect leaves early for fungal spots."
                    },
                    severity = AlertSeverity.INFO
                )
            Calendar.OCTOBER, Calendar.NOVEMBER ->
                SmartAlert(
                    id = "season_post_harvest",
                    title = when (language) {
                        AppLanguage.HI -> "कटाई नमी व मिट्टी तैयारी"
                        AppLanguage.GU -> "લણણી ભેજ અને જમીન તૈયારી"
                        AppLanguage.MR -> "कापणी ओलावा व मशागत"
                        AppLanguage.PA -> "ਵਾਢੀ ਨਮੀ ਅਤੇ ਮਿੱਟੀ ਦੀ ਤਿਆਰੀ"
                        AppLanguage.EN -> "Harvest Moisture & Soil Prep"
                    },
                    message = when (language) {
                        AppLanguage.HI -> "भंडारण से पहले अनाज की नमी 12% से कम रखें और अगली बुवाई के लिए मिट्टी तैयार करें।"
                        AppLanguage.GU -> "સંગ્રહ પહેલાં અનાજનો ભેજ 12% થી ઓછો રાખો અને વાવણી માટે જમીન તૈયાર કરો."
                        AppLanguage.MR -> "साठवणुकीपूर्वी धान्याचा ओलावा 12% खाली ठेवा आणि पुढील पेरणीसाठी शेत तयार करा."
                        AppLanguage.PA -> "ਸਟੋਰੇਜ ਤੋਂ ਪਹਿਲਾਂ ਦਾਣਿਆਂ ਦੀ ਨਮੀ 12% ਤੋਂ ਘੱਟ ਰੱਖੋ ਅਤੇ ਬਿਜਾਈ ਲਈ ਮਿੱਟੀ ਤਿਆਰ ਕਰੋ।"
                        AppLanguage.EN -> "Dry harvested grain below 12% moisture before storage and prepare soil for upcoming sowing."
                    },
                    severity = AlertSeverity.INFO
                )
            Calendar.DECEMBER, Calendar.JANUARY, Calendar.FEBRUARY ->
                SmartAlert(
                    id = "season_winter",
                    title = when (language) {
                        AppLanguage.HI -> if (locationEnabled) "पाला और शीतलहर चेतावनी" else "सर्दियों में पाला बचाव"
                        AppLanguage.GU -> if (locationEnabled) "હિમ અને ઠંડી લહેર ચેતવણી" else "શિયાળુ પાક સંભાળ"
                        AppLanguage.MR -> if (locationEnabled) "थंडीची लाट व दव सतर्कता" else "हिवाळी पीक काळजी"
                        AppLanguage.PA -> if (locationEnabled) "ਕੋਹਰੇ ਅਤੇ ਸੀਤ ਲਹਿਰ ਚੇਤਾਵਨੀ" else "ਸਰਦੀਆਂ ਵਿੱਚ ਕੋਹਰੇ ਤੋਂ ਬਚਾਅ"
                        AppLanguage.EN -> if (locationEnabled) "Frost & Cold-Wave Alert" else "Winter Frost Care"
                    },
                    message = when (language) {
                        AppLanguage.HI -> "शीतलहर / पाले से छोटे पौधों को बचाने के लिए शाम को हल्की सिंचाई करें।"
                        AppLanguage.GU -> "ઠંડી અને હિમથી નાના પાકને બચાવવા સાંજે હળવું પિયત આપો."
                        AppLanguage.MR -> "थंडी व दवापासून कोवळ्या पिकांचे रक्षण करण्यासाठी संध्याकाळी हलके पाणी द्या."
                        AppLanguage.PA -> "ਕੋਹਰੇ ਅਤੇ ਸੀਤ ਲਹਿਰ ਤੋਂ ਫ਼ਸਲਾਂ ਨੂੰ ਬਚਾਉਣ ਲਈ ਸ਼ਾਮ ਨੂੰ ਹਲਕੀ ਸਿੰਚਾਈ ਕਰੋ।"
                        AppLanguage.EN -> "Cold wave / frost risk: schedule light evening irrigation to protect young crops from frost stress."
                    },
                    severity = AlertSeverity.WARNING
                )
            else ->
                SmartAlert(
                    id = "season_summer",
                    title = when (language) {
                        AppLanguage.HI -> if (locationEnabled) "लू और नमी चेतावनी" else "गर्मी नमी सलाह"
                        AppLanguage.GU -> if (locationEnabled) "ગરમ લૂ અને ભેજ ચેતવણી" else "ઉનાળુ ભેજ સલાહ"
                        AppLanguage.MR -> if (locationEnabled) "उष्णतेची लाट व ओलावा सतर्कता" else "उन्हाळी ओलावा सल्ला"
                        AppLanguage.PA -> if (locationEnabled) "ਲੂ ਅਤੇ ਨਮੀ ਚੇਤਾਵਨੀ" else "ਗਰਮੀ ਨਮੀ ਸਲਾਹ"
                        AppLanguage.EN -> if (locationEnabled) "Heatwave & Moisture Alert" else "Summer Moisture Alert"
                    },
                    message = when (language) {
                        AppLanguage.HI -> "तेज़ गर्मी में वाष्पीकरण कम करने के लिए सुबह जल्दी या शाम को सिंचाई करें।"
                        AppLanguage.GU -> "વધુ ગરમીમાં બાષ્પીભવન ઘટાડવા સવારે વહેલા અથવા સાંજે પિયત આપો."
                        AppLanguage.MR -> "कडक उन्हात बाष्पीभवन कमी करण्यासाठी सकाळी लवकर किंवा संध्याकाळी सिंचन करा."
                        AppLanguage.PA -> "ਤੇਜ਼ ਗਰਮੀ ਵਿੱਚ ਨਮੀ ਬਚਾਉਣ ਲਈ ਸਵੇਰੇ ਜਲਦੀ ਜਾਂ ਸ਼ਾਮ ਨੂੰ ਸਿੰਚਾਈ ਕਰੋ।"
                        AppLanguage.EN -> "High heatwave evaporation: irrigate early morning or late evening to conserve soil moisture."
                    },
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
                    title = when (language) {
                        AppLanguage.HI -> "बकाया उधार वसूली"
                        AppLanguage.GU -> "બાકી ઉધાર વસૂલાત"
                        AppLanguage.MR -> "बाकी उधार वसुली"
                        AppLanguage.PA -> "ਬਕਾਇਆ ਉਧਾਰ ਵਸੂਲੀ"
                        AppLanguage.EN -> "Pending Udhar to Collect"
                    },
                    message = when (language) {
                        AppLanguage.HI -> "खरीदारों/पार्टियों से ₹${pendingReceivable.toInt()} बकाया है। पार्टियां टैब देखें।"
                        AppLanguage.GU -> "ખરીદદારો/પાર્ટીઓ પાસેથી ₹${pendingReceivable.toInt()} બાકી છે. પાર્ટીઓ ટેબ તપાસો."
                        AppLanguage.MR -> "खरेदीदारांकडून ₹${pendingReceivable.toInt()} येणे बाकी आहे. पार्ट्या टॅब पहा."
                        AppLanguage.PA -> "ਖਰੀਦਦਾਰਾਂ/ਪਾਰਟੀਆਂ ਤੋਂ ₹${pendingReceivable.toInt()} ਬਕਾਇਆ ਹੈ। ਪਾਰਟੀਆਂ ਟੈਬ ਦੇਖੋ।"
                        AppLanguage.EN -> "₹${pendingReceivable.toInt()} is pending from buyers/parties. Review Parties tab to follow up."
                    },
                    severity = AlertSeverity.WARNING
                )
            )
        }

        // 4. Farm plot without active crop
        val activeFarms = crops.filter { !it.isArchived }.mapNotNull { it.farmId }.toSet()
        val uncroppedFarms = farms.filter { it.id !in activeFarms }
        if (uncroppedFarms.isNotEmpty()) {
            val fname = uncroppedFarms.first().name
            alerts.add(
                SmartAlert(
                    id = "uncropped_plot",
                    title = when (language) {
                        AppLanguage.HI -> "$fname में कोई सक्रिय फसल नहीं"
                        AppLanguage.GU -> "$fname માં કોઈ સક્રિય પાક નથી"
                        AppLanguage.MR -> "$fname मध्ये कोणतेही सक्रिय पीक नाही"
                        AppLanguage.PA -> "$fname ਵਿੱਚ ਕੋਈ ਸਰਗਰਮ ਫ਼ਸਲ ਨਹੀਂ"
                        AppLanguage.EN -> "$fname Has No Active Crop"
                    },
                    message = when (language) {
                        AppLanguage.HI -> "लाभ-हानि ट्रैक करने के लिए $fname में सक्रिय फसल जोड़ें।"
                        AppLanguage.GU -> "નફો-નુકસાન ટ્રૅક કરવા માટે $fname માં પાક ઉમેરો."
                        AppLanguage.MR -> "नफा-तोटा ट्रॅक करण्यासाठी $fname मध्ये पीक जोडा."
                        AppLanguage.PA -> "ਮੁਨਾਫ਼ਾ-ਨੁਕਸਾਨ ਟਰੈਕ ਕਰਨ ਲਈ $fname ਵਿੱਚ ਫ਼ਸਲ ਜੋੜੋ।"
                        AppLanguage.EN -> "Link an active crop to $fname to track per-crop profitability."
                    },
                    severity = AlertSeverity.INFO
                )
            )
        }

        // 5. Offline backup safety alert
        if (lastBackupTime == "Never" || lastBackupTime.isBlank()) {
            alerts.add(
                SmartAlert(
                    id = "backup_missing",
                    title = when (language) {
                        AppLanguage.HI -> "अपना पहला ऑफ़लाइन बैकअप बनाएं"
                        AppLanguage.GU -> "તમારો પહેલો ઑફલાઇન બેકઅપ બનાવો"
                        AppLanguage.MR -> "तुमचा पहिला ऑफलाइन बॅकअप घ्या"
                        AppLanguage.PA -> "ਆਪਣਾ ਪਹਿਲਾ ਔਫਲਾਈਨ ਬੈਕਅੱਪ ਬਣਾਓ"
                        AppLanguage.EN -> "Create Your First Offline Backup"
                    },
                    message = when (language) {
                        AppLanguage.HI -> "अपने खेत का डेटा सुरक्षित रखने के लिए सेटिंग्स → बैकअप में JSON निर्यात करें।"
                        AppLanguage.GU -> "ડેટા સુરક્ષિત રાખવા માટે સેટિંગ્સ → બેકઅપમાં JSON એક્સપોર્ટ કરો."
                        AppLanguage.MR -> "डेटा सुरक्षित ठेवण्यासाठी सेटिंग्स → बॅकअपमध्ये JSON निर्यात करा."
                        AppLanguage.PA -> "ਡਾਟਾ ਸੁਰੱਖਿਅਤ ਰੱਖਣ ਲਈ ਸੈਟਿੰਗਜ਼ → ਬੈਕਅੱਪ ਵਿੱਚ JSON ਸੇਵ ਕਰੋ।"
                        AppLanguage.EN -> "Export a JSON backup in Settings → Backup & Restore to keep your farm ledger safe."
                    },
                    severity = AlertSeverity.WARNING
                )
            )
        }

        return alerts.take(4)
    }
}
