package com.farm.hisab

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val nativeName: String) {
    EN("en", "English"),
    HI("hi", "हिन्दी"),
    GU("gu", "ગુજરાતી"),
    MR("mr", "मराठी"),
    PA("pa", "ਪੰਜਾਬੀ")
}

data class AppStrings(
    val appName: String,
    val navHome: String,
    val navFarmHisab: String,
    val navLabour: String,
    val navKhata: String,
    val navReports: String,
    val navMyCrops: String,
    val navEntries: String,
    val navParties: String,
    val navMore: String,
    val addEntry: String,
    val income: String,
    val expense: String,
    val netProfit: String,
    val pendingUdhar: String,
    val contracts: String,
    val cropsActivities: String,
    val backupDrive: String,
    val language: String,
    val paid: String,
    val partPaid: String,
    val pending: String,
    val getStarted: String,
    val thankYou: String,
    val settingsTitle: String,
    val farmTools: String,
    val farmsLandArea: String,
    val farmsSubtitle: String,
    val labourSubtitle: String,
    val reportsSubtitle: String,
    val preferences: String,
    val reminderTitle: String,
    val reminderSubtitle: String,
    val appearance: String,
    val units: String,
    val unitsSubtitle: String,
    val cloudAppInfo: String,
    val backupSubtitle: String,
    val checkUpdate: String,
    val checkUpdateSubtitle: String,
    val replayWelcome: String,
    val replayWelcomeSubtitle: String,
    val helpFaq: String,
    val helpSubtitle: String,
    val terms: String,
    val termsSubtitle: String,
    val netFarmBalance: String,
    val dailyBookOverheads: String,
    val dailyBookOverheadsSubtitle: String,
    val activeFarmPlots: String,
    val viewAll: String,
    val newFarmBook: String,
    val addFirstFarmPlot: String,
    val addFirstFarmPlotSubtitle: String,
    val recentActivity: String,
    val ledgerArrow: String,
    val noEntriesYet: String,
    val smartFarmAdvisories: String,
    val createNewFarmBook: String,
    val bookNameExample: String,
    val createAndSwitch: String,
    val cancel: String,
    val dailyBook: String,
    val attendance: String,
    val monthlyHisab: String,
    val crew: String,
    val presentToday: String,
    val advancesPaid: String,
    val linkAttendanceTo: String,
    val activeCrops: String,
    val plotEntries: String,
    val cropSale: String,
    val profitLoss: String,
    val cropProfitability: String,
    val profitByFarm: String,
    val timeframeAnalytics: String,
    val payCrew: String,
    val allLabel: String = "All"
)

fun stringsFor(lang: AppLanguage): AppStrings = when (lang) {
    AppLanguage.EN -> AppStrings(
        appName = "FarmHisab",
        navHome = "Home",
        navFarmHisab = "Hisab",
        navLabour = "Labour",
        navKhata = "Khata",
        navReports = "Reports",
        navMyCrops = "My Crops",
        navEntries = "Entries",
        navParties = "Parties",
        navMore = "More",
        addEntry = "Add Entry",
        income = "Income",
        expense = "Expense",
        netProfit = "Net Profit",
        pendingUdhar = "Pending Udhar",
        contracts = "Contract Farming",
        cropsActivities = "Crops & Activities",
        backupDrive = "Google Drive Backup",
        language = "Language",
        paid = "Paid",
        partPaid = "Part Paid",
        pending = "Pending",
        getStarted = "Get Started",
        thankYou = "Thank You!",
        settingsTitle = "App settings",
        farmTools = "FARM TOOLS",
        farmsLandArea = "Farms & Land Area",
        farmsSubtitle = "Acres / Bigha & independent ledgers",
        labourSubtitle = "Daily attendance, advances & payroll",
        reportsSubtitle = "Season P&L, Crop & Worker PDF/CSV",
        preferences = "PREFERENCES",
        reminderTitle = "Daily 7:00 PM Reminder",
        reminderSubtitle = "Evening entry reminder",
        appearance = "Appearance",
        units = "Units",
        unitsSubtitle = "Land & crop measurement",
        cloudAppInfo = "CLOUD SYNC & APP",
        backupSubtitle = "Google Drive & local JSON backup",
        checkUpdate = "Check for App Update",
        checkUpdateSubtitle = "GitHub Releases",
        replayWelcome = "Replay Welcome Screen",
        replayWelcomeSubtitle = "Preview intro & setup anytime",
        helpFaq = "Help & FAQ",
        helpSubtitle = "User guide, Daily Book & backup FAQ",
        terms = "Terms & Conditions",
        termsSubtitle = "Indian law, privacy & offline terms",
        netFarmBalance = "Net Farm Balance",
        dailyBookOverheads = "Daily Book Overheads",
        dailyBookOverheadsSubtitle = "Tractor, diesel, equipment & general farm costs",
        activeFarmPlots = "Active Farm Plots",
        viewAll = "View all",
        newFarmBook = "+ New Farm Book",
        addFirstFarmPlot = "Add your first farm plot",
        addFirstFarmPlotSubtitle = "Track Acres / Bigha and independent farm profit",
        recentActivity = "Recent Activity",
        ledgerArrow = "Ledger >",
        noEntriesYet = "No entries yet. Tap Add Expense or Sell Crop above.",
        smartFarmAdvisories = "Smart Farm Advisories",
        createNewFarmBook = "Create New Farm Book",
        bookNameExample = "Book Name (e.g. K.P Farms)",
        createAndSwitch = "Create & Switch",
        cancel = "Cancel",
        dailyBook = "Daily Book",
        attendance = "Attendance",
        monthlyHisab = "Monthly Hisab",
        crew = "Crew",
        presentToday = "Present Today",
        advancesPaid = "Advances Paid",
        linkAttendanceTo = "Link Attendance & Advances To:",
        activeCrops = "Active Crops",
        plotEntries = "Plot Entries",
        cropSale = "Crop Sale",
        profitLoss = "Profit & Loss",
        cropProfitability = "Crop Profitability",
        profitByFarm = "Profit by Farm / Khet",
        timeframeAnalytics = "Timeframe Analytics",
        payCrew = "Pay Crew",
        allLabel = "All"
    )
    AppLanguage.HI -> AppStrings(
        appName = "फार्म हिसाब",
        navHome = "होम",
        navFarmHisab = "हिसाब",
        navLabour = "मजदूर",
        navKhata = "खाता",
        navReports = "रिपोर्ट",
        navMyCrops = "मेरी फसलें",
        navEntries = "एंट्रीज़",
        navParties = "पार्टियां",
        navMore = "अधिक",
        addEntry = "एंट्री जोड़ें",
        income = "आमदनी",
        expense = "खर्च",
        netProfit = "शुद्ध लाभ",
        pendingUdhar = "बकाया उधार",
        contracts = "कॉन्ट्रैक्ट खेती",
        cropsActivities = "फसल और कार्य",
        backupDrive = "गूगल ड्राइव बैकअप",
        language = "भाषा",
        paid = "चुकाया",
        partPaid = "आंशिक",
        pending = "बकाया",
        getStarted = "शुरू करें",
        thankYou = "धन्यवाद!",
        settingsTitle = "ऐप सेटिंग्स",
        farmTools = "खेत उपकरण",
        farmsLandArea = "खेत और क्षेत्रफल",
        farmsSubtitle = "एकड़ / बीघा और स्वतंत्र खाते",
        labourSubtitle = "दैनिक उपस्थिति, अग्रिम और पेरोल",
        reportsSubtitle = "सीज़न लाभ/हानि, फसल और मज़दूर PDF/CSV",
        preferences = "प्राथमिकताएं",
        reminderTitle = "रोज शाम 7:00 बजे का अनुस्मारक",
        reminderSubtitle = "शाम की प्रविष्टि का अनुस्मारक",
        appearance = "रंग-रूप",
        units = "इकाइयाँ",
        unitsSubtitle = "भूमि और फसल मापन",
        cloudAppInfo = "क्लाउड सिंक और ऐप",
        backupSubtitle = "गूगल ड्राइव और स्थानीय JSON बैकअप",
        checkUpdate = "ऐप अपडेट जांचें",
        checkUpdateSubtitle = "गिटहब रिलीज़",
        replayWelcome = "स्वागत स्क्रीन फिर से देखें",
        replayWelcomeSubtitle = "किसी भी समय परिचय और सेटअप देखें",
        helpFaq = "सहायता और सामान्य प्रश्न",
        helpSubtitle = "उपयोगकर्ता मार्गदर्शिका, दैनिक खाता और बैकअप अक्सर पूछे जाने वाले प्रश्न",
        terms = "नियम और शर्तें",
        termsSubtitle = "भारतीय कानून, गोपनीयता और ऑफ़लाइन शर्तें",
        netFarmBalance = "शुद्ध खेत शेष",
        dailyBookOverheads = "दैनिक खाते के खर्च",
        dailyBookOverheadsSubtitle = "ट्रैक्टर, डीजल, उपकरण और सामान्य खर्च",
        activeFarmPlots = "सक्रिय खेत",
        viewAll = "सभी देखें",
        newFarmBook = "+ नई खाता बही",
        addFirstFarmPlot = "अपना पहला खेत जोड़ें",
        addFirstFarmPlotSubtitle = "एकड़ / बीघा और स्वतंत्र लाभ ट्रैक करें",
        recentActivity = "हाल की गतिविधि",
        ledgerArrow = "खाता >",
        noEntriesYet = "अभी तक कोई प्रविष्टि नहीं। ऊपर खर्च जोड़ें या फसल बेचें टैप करें।",
        smartFarmAdvisories = "स्मार्ट कृषि सलाह",
        createNewFarmBook = "नई खाता बही बनाएं",
        bookNameExample = "बही का नाम (जैसे के.पी फार्म)",
        createAndSwitch = "बनाएं और स्विच करें",
        cancel = "रद्द करें",
        dailyBook = "दैनिक खाता",
        attendance = "हाज़िरी",
        monthlyHisab = "मासिक हिसाब",
        crew = "स्टाफ / मज़दूर",
        presentToday = "आज उपस्थित",
        advancesPaid = "अग्रिम दिया",
        linkAttendanceTo = "हाज़िरी और अग्रिम इससे जोड़ें:",
        activeCrops = "सक्रिय फसलें",
        plotEntries = "खेत की प्रविष्टियाँ",
        cropSale = "फसल बिक्री",
        profitLoss = "लाभ और हानि",
        cropProfitability = "फसल वार लाभ",
        profitByFarm = "खेत वार लाभ",
        timeframeAnalytics = "समय अवधि विश्लेषण",
        payCrew = "वेतन भुगतान",
        allLabel = "सभी"
    )
    AppLanguage.GU -> AppStrings(
        appName = "ફાર્મ હિસાબ",
        navHome = "હોમ",
        navFarmHisab = "હિસાબ",
        navLabour = "મજૂર",
        navKhata = "ખાતું",
        navReports = "રિપોર્ટ",
        navMyCrops = "મારા પાક",
        navEntries = "એન્ટ્રીઝ",
        navParties = "પાર્ટીઓ",
        navMore = "વધુ",
        addEntry = "એન્ટ્રી ઉમેરો",
        income = "આવક",
        expense = "ખર્ચ",
        netProfit = "ચોખ્ખો નફો",
        pendingUdhar = "બાકી ઉધાર",
        contracts = "કોન્ટ્રાક્ટ ખેતી",
        cropsActivities = "પાક અને કામ",
        backupDrive = "ગૂગલ ડ્રાઇવ બેકઅપ",
        language = "ભાષા",
        paid = "ચૂકવેલ",
        partPaid = "અડધું",
        pending = "બાકી",
        getStarted = "શરૂ કરો",
        thankYou = "આભાર!",
        settingsTitle = "એપ સેટિંગ્સ",
        farmTools = "ફાર્મ ટૂલ્સ",
        farmsLandArea = "ખેતરો અને જમીન",
        farmsSubtitle = "એકર / વીઘા અને સ્વતંત્ર ખાતા",
        labourSubtitle = "દૈનિક હાજરી, એડવાન્સ અને પગાર",
        reportsSubtitle = "સીઝન P&L, પાક અને મજૂર PDF/CSV",
        preferences = "પસંદગીઓ",
        reminderTitle = "દરરોજ સાંજે 7:00 વાગ્યે રીમાઇન્ડર",
        reminderSubtitle = "સાંજની એન્ટ્રી રીમાઇન્ડર",
        appearance = "દેખાવ",
        units = "એકમો",
        unitsSubtitle = "જમીન અને પાક માપન",
        cloudAppInfo = "ક્લાઉડ સિંક અને એપ",
        backupSubtitle = "ગૂગલ ડ્રાઇવ અને સ્થાનિક JSON બેકઅપ",
        checkUpdate = "એપ અપડેટ તપાસો",
        checkUpdateSubtitle = "ગિટહબ રિલીઝ",
        replayWelcome = "સ્વાગત સ્ક્રીન ફરીથી ચલાવો",
        replayWelcomeSubtitle = "ગમે ત્યારે પરિચય અને સેટઅપ જુઓ",
        helpFaq = "મદદ અને વારંવાર પૂછાતા પ્રશ્નો",
        helpSubtitle = "વપરાશકર્તા માર્ગદર્શિકા, દૈનિક ખાતું અને બેકઅપ વારંવાર પૂછાતા પ્રશ્નો",
        terms = "નિયમો અને શરતો",
        termsSubtitle = "ભારતીય કાયદો, ગોપનીયતા અને ઑફલાઇન શરતો",
        netFarmBalance = "ચોખ્ખી ખેતર સિલક",
        dailyBookOverheads = "દૈનિક ખાતાના ખર્ચ",
        dailyBookOverheadsSubtitle = "ટ્રેક્ટર, ડીઝલ, સાધનો અને સામાન્ય ખર્ચ",
        activeFarmPlots = "સક્રિય ખેતરો",
        viewAll = "બધા જુઓ",
        newFarmBook = "+ નવી ખાતાવહી",
        addFirstFarmPlot = "તમારું પ્રથમ ખેતર ઉમેરો",
        addFirstFarmPlotSubtitle = "એકર / વીઘા અને સ્વતંત્ર નફો ટ્રૅક કરો",
        recentActivity = "તાજેતરની પ્રવૃત્તિ",
        ledgerArrow = "ખાતું >",
        noEntriesYet = "હજી કોઈ એન્ટ્રી નથી. ઉપર ખર્ચ ઉમેરો અથવા પાક વેચો ટેપ કરો.",
        smartFarmAdvisories = "સ્માર્ટ કૃષિ સલાહ",
        createNewFarmBook = "નવી ખાતાવહી બનાવો",
        bookNameExample = "ખાતાવહીનું નામ (દા.ત. કે.પી ફાર્મ)",
        createAndSwitch = "બનાવો અને સ્વિચ કરો",
        cancel = "રદ કરો",
        dailyBook = "દૈનિક ખાતું",
        attendance = "હાજરી",
        monthlyHisab = "માસિક હિસાબ",
        crew = "સ્ટાફ / મજૂર",
        presentToday = "આજે હાજર",
        advancesPaid = "એડવાન્સ આપ્યો",
        linkAttendanceTo = "હાજરી અને એડવાન્સ આમાં ઉમેરો:",
        activeCrops = "સક્રિય પાક",
        plotEntries = "ખેતરની એન્ટ્રી",
        cropSale = "પાક વેચાણ",
        profitLoss = "નફો અને નુકસાન",
        cropProfitability = "પાક મુજબ નફો",
        profitByFarm = "ખેતર મુજબ નફો",
        timeframeAnalytics = "સમયગાળા વિશ્લેષણ",
        payCrew = "પગાર ચુકવણી",
        allLabel = "બધા"
    )
    AppLanguage.MR -> AppStrings(
        appName = "फार्म हिशोब",
        navHome = "होम",
        navFarmHisab = "हिशोब",
        navLabour = "मजूर",
        navKhata = "खाते",
        navReports = "अहवाल",
        navMyCrops = "माझी पिके",
        navEntries = "नोंदी",
        navParties = "पार्ट्या",
        navMore = "अधिक",
        addEntry = "नोंद जोडा",
        income = "उत्पन्न",
        expense = "खर्च",
        netProfit = "निव्वळ नफा",
        pendingUdhar = "बाकी उधार",
        contracts = "करार शेती",
        cropsActivities = "पिके व कामे",
        backupDrive = "गुगल ड्राइव्ह बॅकअप",
        language = "भाषा",
        paid = "पूर्ण",
        partPaid = "अंशतः",
        pending = "बाकी",
        getStarted = "सुरू करा",
        thankYou = "धन्यवाद!",
        settingsTitle = "अॅप सेटिंग्स",
        farmTools = "शेत साधने",
        farmsLandArea = "शेते आणि क्षेत्र",
        farmsSubtitle = "एकर / बिघा आणि स्वतंत्र खाते",
        labourSubtitle = "दैनिक उपस्थिती, आगाऊ आणि पगार",
        reportsSubtitle = "सीझन नफा/तोटा, पीक आणि मजूर PDF/CSV",
        preferences = "प्राधान्ये",
        reminderTitle = "दररोज संध्याकाळी 7:00 वाजता स्मरणपत्र",
        reminderSubtitle = "संध्याकाळच्या एंट्रीचे स्मरणपत्र",
        appearance = "स्वरूप",
        units = "एकम",
        unitsSubtitle = "जमीन आणि पीक मोजमाप",
        cloudAppInfo = "क्लाउड सिंक आणि अॅप",
        backupSubtitle = "गुगल ड्राइव्ह आणि स्थानिक JSON बॅकअप",
        checkUpdate = "अॅप अपडेट तपासा",
        checkUpdateSubtitle = "गिटहब रिलीझ",
        replayWelcome = "स्वागत स्क्रीन पुन्हा पहा",
        replayWelcomeSubtitle = "कधीही परिचय आणि सेटअप पहा",
        helpFaq = "मदत आणि वारंवार विचारले जाणारे प्रश्न",
        helpSubtitle = "वापरकर्ता मार्गदर्शक, दैनिक खाते आणि बॅकअप वारंवार विचारले जाणारे प्रश्न",
        terms = "अटी आणि शर्ती",
        termsSubtitle = "भारतीय कायदा, गोपनीयता आणि ऑफलाइन अटी",
        netFarmBalance = "निव्वळ शेत शिल्लक",
        dailyBookOverheads = "दैनिक खात्याचे खर्च",
        dailyBookOverheadsSubtitle = "ट्रॅक्टर, डिझेल, उपकरणे आणि सामान्य खर्च",
        activeFarmPlots = "सक्रिय शेते",
        viewAll = "सर्व पहा",
        newFarmBook = "+ नवीन खाते वही",
        addFirstFarmPlot = "तुमचे पहिले शेत जोडा",
        addFirstFarmPlotSubtitle = "एकर / बिघा आणि स्वतंत्र नफा ट्रॅक करा",
        recentActivity = "अलीकडील क्रियाकलाप",
        ledgerArrow = "खाते >",
        noEntriesYet = "अद्याप कोणतीही नोंद नाही. वर खर्च जोडा किंवा पीक विका टॅप करा.",
        smartFarmAdvisories = "स्मार्ट कृषी सल्ला",
        createNewFarmBook = "नवीन खाते वही तयार करा",
        bookNameExample = "वहीचे नाव (उदा. के.पी फार्म)",
        createAndSwitch = "तयार करा आणि स्विच करा",
        cancel = "रद्द करा",
        dailyBook = "दैनिक खाते",
        attendance = "हजेरी",
        monthlyHisab = "मासिक हिशोब",
        crew = "स्टाफ / मजूर",
        presentToday = "आज उपस्थित",
        advancesPaid = "अॅडव्हान्स दिले",
        linkAttendanceTo = "हजेरी व अॅडव्हान्स याला जोडा:",
        activeCrops = "सक्रिय पिके",
        plotEntries = "शेत नोंदी",
        cropSale = "पीक विक्री",
        profitLoss = "नफा आणि तोटा",
        cropProfitability = "पीक निहाय नफा",
        profitByFarm = "शेत निहाय नफा",
        timeframeAnalytics = "कालावधी विश्लेषण",
        payCrew = "पगार पेमेंट",
        allLabel = "सर्व"
    )
    AppLanguage.PA -> AppStrings(
        appName = "ਫਾਰਮ ਹਿਸਾਬ",
        navHome = "ਹੋਮ",
        navFarmHisab = "ਹਿਸਾਬ",
        navLabour = "ਮਜ਼ਦੂਰ",
        navKhata = "ਖਾਤਾ",
        navReports = "ਰਿਪੋਰਟ",
        navMyCrops = "ਮੇਰੀਆਂ ਫਸਲਾਂ",
        navEntries = "ਐਂਟਰੀਆਂ",
        navParties = "ਪਾਰਟੀਆਂ",
        navMore = "ਹੋਰ",
        addEntry = "ਐਂਟਰੀ ਜੋੜੋ",
        income = "ਆਮਦਨ",
        expense = "ਖਰਚਾ",
        netProfit = "ਸ਼ੁੱਧ ਮੁਨਾਫਾ",
        pendingUdhar = "ਬਕਾਇਆ ਉਧਾਰ",
        contracts = "ਠੇਕਾ ਖੇਤੀ",
        cropsActivities = "ਫਸਲਾਂ ਅਤੇ ਕੰਮ",
        backupDrive = "ਗੂਗਲ ਡਰਾਈਵ ਬੈਕਅੱਪ",
        language = "ਭਾਸ਼ਾ",
        paid = "ਭੁਗਤਾਨ",
        partPaid = "ਅੱਧਾ",
        pending = "ਬਕਾਇਆ",
        getStarted = "ਸ਼ੁਰੂ ਕਰੋ",
        thankYou = "ਧੰਨਵਾਦ!",
        settingsTitle = "ਐਪ ਸੈਟਿੰਗਜ਼",
        farmTools = "ਫਾਰਮ ਟੂਲ",
        farmsLandArea = "ਖੇਤ ਅਤੇ ਜ਼ਮੀਨ",
        farmsSubtitle = "ਏਕੜ / ਬੀਘਾ ਅਤੇ ਸੁਤੰਤਰ ਖਾਤੇ",
        labourSubtitle = "ਰੋਜ਼ਾਨਾ ਹਾਜ਼ਰੀ, ਅਡਵਾਂਸ ਅਤੇ ਤਨਖਾਹ",
        reportsSubtitle = "ਸੀਜ਼ਨ ਲਾਭ ਅਤੇ ਨੁਕਸਾਨ, ਫਸਲ ਅਤੇ ਮਜ਼ਦੂਰ PDF/CSV",
        preferences = "ਤਰਜੀਹਾਂ",
        reminderTitle = "ਰੋਜ਼ਾਨਾ ਸ਼ਾਮ 7:00 ਵਜੇ ਰੀਮਾਈਂਡਰ",
        reminderSubtitle = "ਸ਼ਾਮ ਦੀ ਐਂਟਰੀ ਰੀਮਾਈਂਡਰ",
        appearance = "ਦਿੱਖ",
        units = "ਇਕਾਈਆਂ",
        unitsSubtitle = "ਜ਼ਮੀਨ ਅਤੇ ਫਸਲ ਮਾਪ",
        cloudAppInfo = "ਕਲਾਉਡ ਸਿੰਕ ਅਤੇ ਐਪ",
        backupSubtitle = "ਗੂਗਲ ਡਰਾਈਵ ਅਤੇ ਸਥਾਨਕ JSON ਬੈਕਅੱਪ",
        checkUpdate = "ਐਪ ਅਪਡੇਟ ਦੀ ਜਾਂਚ ਕਰੋ",
        checkUpdateSubtitle = "ਗਿਟਹਬ ਰੀਲੀਜ਼",
        replayWelcome = "ਸੁਆਗਤ ਸਕ੍ਰੀਨ ਦੁਬਾਰਾ ਚਲਾਓ",
        replayWelcomeSubtitle = "ਕਿਸੇ ਵੀ ਸਮੇਂ ਜਾਣ-ਪਛਾਣ ਅਤੇ ਸੈੱਟਅੱਪ ਦੇਖੋ",
        helpFaq = "ਮਦਦ ਅਤੇ ਅਕਸਰ ਪੁੱਛੇ ਜਾਣ ਵਾਲੇ ਸਵਾਲ",
        helpSubtitle = "ਉਪਭੋਗਤਾ ਗਾਈਡ, ਰੋਜ਼ਾਨਾ ਖਾਤਾ ਅਤੇ ਬੈਕਅੱਪ ਅਕਸਰ ਪੁੱਛੇ ਜਾਣ ਵਾਲੇ ਸਵਾਲ",
        terms = "ਨਿਯਮ ਅਤੇ ਸ਼ਰਤਾਂ",
        termsSubtitle = "ਭਾਰਤੀ ਕਾਨੂੰਨ, ਗੋਪਨੀਯਤਾ ਅਤੇ ਔਫਲਾਈਨ ਸ਼ਰਤਾਂ",
        netFarmBalance = "ਸ਼ੁੱਧ ਖੇਤ ਬਕਾਇਆ",
        dailyBookOverheads = "ਰੋਜ਼ਾਨਾ ਖਾਤੇ ਦੇ ਖਰਚੇ",
        dailyBookOverheadsSubtitle = "ਟਰੈਕਟਰ, ਡੀਜ਼ਲ, ਉਪਕਰਣ ਅਤੇ ਆਮ ਖਰਚੇ",
        activeFarmPlots = "ਸਰਗਰਮ ਖੇਤ",
        viewAll = "ਸਾਰੇ ਦੇਖੋ",
        newFarmBook = "+ ਨਵੀਂ ਖਾਤਾ ਬਹੀ",
        addFirstFarmPlot = "ਆਪਣਾ ਪਹਿਲਾ ਖੇਤ ਸ਼ਾਮਲ ਕਰੋ",
        addFirstFarmPlotSubtitle = "ਏਕੜ / ਬੀਘਾ ਅਤੇ ਸੁਤੰਤਰ ਮੁਨਾਫਾ ਟਰੈਕ ਕਰੋ",
        recentActivity = "ਹਾਲੀਆ ਗਤੀਵਿਧੀ",
        ledgerArrow = "ਖਾਤਾ >",
        noEntriesYet = "ਹਾਲੇ ਕੋਈ ਐਂਟਰੀ ਨਹੀਂ। ਉੱਪਰ ਖਰਚਾ ਜੋੜੋ ਜਾਂ ਫਸਲ ਵੇਚੋ ਟੈਪ ਕਰੋ।",
        smartFarmAdvisories = "ਸਮਾਰਟ ਖੇਤੀ ਸਲਾਹ",
        createNewFarmBook = "ਨਵੀਂ ਖਾਤਾ ਬਹੀ ਬਣਾਓ",
        bookNameExample = "ਬਹੀ ਦਾ ਨਾਮ (ਜਿਵੇਂ ਕੇ.ਪੀ ਫਾਰਮ)",
        createAndSwitch = "ਬਣਾਓ ਅਤੇ ਸਵਿੱਚ ਕਰੋ",
        cancel = "ਰੱਦ ਕਰੋ",
        dailyBook = "ਰੋਜ਼ਾਨਾ ਖਾਤਾ",
        attendance = "ਹਾਜ਼ਰੀ",
        monthlyHisab = "ਮਹੀਨਾਵਾਰ ਹਿਸਾਬ",
        crew = "ਸਟਾਫ਼ / ਮਜ਼ਦੂਰ",
        presentToday = "ਅੱਜ ਹਾਜ਼ਰ",
        advancesPaid = "ਐਡਵਾਂਸ ਦਿੱਤਾ",
        linkAttendanceTo = "ਹਾਜ਼ਰੀ ਅਤੇ ਐਡਵਾਂਸ ਇਸ ਨਾਲ ਜੋੜੋ:",
        activeCrops = "ਸਰਗਰਮ ਫ਼ਸਲਾਂ",
        plotEntries = "ਖੇਤ ਦੀਆਂ ਐਂਟਰੀਆਂ",
        cropSale = "ਫ਼ਸਲ ਵਿਕਰੀ",
        profitLoss = "ਲਾਭ ਅਤੇ ਨੁਕਸਾਨ",
        cropProfitability = "ਫ਼ਸਲ ਅਨੁਸਾਰ ਮੁਨਾਫ਼ਾ",
        profitByFarm = "ਖੇਤ ਅਨੁਸਾਰ ਮੁਨਾਫ਼ਾ",
        timeframeAnalytics = "ਸਮਾਂ ਮਿਆਦ ਵਿਸ਼ਲੇਸ਼ਣ",
        payCrew = "ਤਨਖ਼ਾਹ ਭੁਗਤਾਨ",
        allLabel = "ਸਭ"
    )
}

val LocalAppStrings = staticCompositionLocalOf { stringsFor(AppLanguage.EN) }

object LanguagePrefs {
    private const val PREFS = "farmhisab_prefs"
    private const val KEY_LANG = "app_language"

    fun getLanguage(context: Context): AppLanguage {
        val code = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LANG, "en") ?: "en"
        return AppLanguage.entries.find { it.code == code } ?: AppLanguage.EN
    }

    fun setLanguage(context: Context, lang: AppLanguage) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, lang.code)
            .apply()
    }
}

object FarmBookPrefs {
    private const val PREFS = "farmhisab_prefs"
    private const val KEY_CONTRACT_FARMING = "contract_farming_enabled"
    private const val KEY_ACTIVE_BOOK = "active_book_name"
    private const val KEY_BOOKS_LIST = "books_list"
    private const val KEY_ONBOARDING_DONE = "onboarding_completed"
    private const val DEFAULT_BOOK = "Main Farm Book"

    fun hasCompletedOnboarding(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_ONBOARDING_DONE, false)
    }

    fun setOnboardingCompleted(context: Context, completed: Boolean = true) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ONBOARDING_DONE, completed)
            .apply()
    }

    fun isContractFarmingEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_CONTRACT_FARMING, true)
    }

    fun setContractFarmingEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CONTRACT_FARMING, enabled)
            .apply()
    }

    fun getBooks(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_BOOKS_LIST, DEFAULT_BOOK) ?: DEFAULT_BOOK
        val parsed = raw.split("|").map { it.trim() }.filter { it.isNotBlank() }.distinct()
        return parsed.ifEmpty { listOf(DEFAULT_BOOK) }
    }

    fun getActiveBook(context: Context): String {
        val books = getBooks(context)
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_ACTIVE_BOOK, books.first()) ?: books.first()
        return if (saved in books) saved else books.first()
    }

    fun setActiveBook(context: Context, bookName: String) {
        val clean = bookName.trim().replace("|", "-")
        if (clean.isBlank()) return
        val books = (getBooks(context) + clean).distinct()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_BOOKS_LIST, books.joinToString("|"))
            .putString(KEY_ACTIVE_BOOK, clean)
            .apply()
    }

    fun getOwnerName(context: Context): String {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("owner_name", "") ?: ""
    }

    fun setOwnerName(context: Context, name: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("owner_name", name.trim())
            .apply()
    }

    fun getThemeMode(context: Context): String {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("theme_mode", "LIGHT") ?: "LIGHT"
    }

    fun setThemeMode(context: Context, mode: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("theme_mode", mode)
            .apply()
    }

    fun getSeasonStartMonth(context: Context): String {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("season_start_month", "July") ?: "July"
    }

    fun setSeasonStartMonth(context: Context, month: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("season_start_month", month)
            .apply()
    }

    fun getUnitsLabel(context: Context): String {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("units_label", "Acre / Bigha") ?: "Acre / Bigha"
    }

    fun setUnitsLabel(context: Context, units: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("units_label", units)
            .apply()
    }

    fun getFarmGroupName(context: Context): String {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString("farm_group_name", "") ?: ""
    }

    fun setFarmGroupName(context: Context, name: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("farm_group_name", name.trim())
            .apply()
    }

    fun isLocationAdvisoriesEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean("location_advisories_enabled", false)
    }

    fun setLocationAdvisoriesEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("location_advisories_enabled", enabled)
            .apply()
    }

    fun getDismissedAlertIds(context: Context): Set<String> {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet("dismissed_alert_ids", emptySet())
            ?.toSet() ?: emptySet()
    }

    fun dismissAlert(context: Context, alertId: String): Set<String> {
        val updated = getDismissedAlertIds(context) + alertId
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putStringSet("dismissed_alert_ids", updated)
            .apply()
        return updated
    }
}
