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
    val navMyFarms: String = "Farms",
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
    val farmBook: String = "Farm Book",
    val farmBookSubtitle: String = "Farm-specific income, expenses & yields",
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
    val allLabel: String = "All",
    val owned: String = "Owned",
    val shared: String = "Shared",
    val sownLabel: String = "Sown",
    val harvestLabel: String = "Harvest",
    val markPaid: String = "Mark Paid",
    val farmReports: String = "Farm Reports",
    val labourReports: String = "Labour Reports",
    val allTime: String = "All Time",
    val thisMonth: String = "This Month",
    val last3Months: String = "Last 3 Months",
    val thisYear: String = "This Year",
    val customRange: String = "Custom Range",
    val accountBookFilter: String = "Account / Book Filter",
    val allAccounts: String = "All Accounts (Combined)",
    val generalDailyBook: String = "General (No Farm)",
    val addWorkerLabel: String = "Add Worker",
    val searchWorkerHint: String = "Search name or phone",
    val moreDetails: String = "More Details (Qty, Date, Party, Bill)",
    val lessDetails: String = "Hide Extra Details",
    val attachToFarmPlot: String = "Attach to Farm Plot (Account)",
    val markDone: String = "Mark Done",
    val themeLight: String = "Light",
    val themeDark: String = "Dark",
    val themeSystem: String = "System",
    val scoutedLabel: String = "Scouted ✓",
    val needsScoutingLabel: String = "Needs Scouting",
    val nextCare: String = "Next Care",
    val remindWhatsApp: String = "WhatsApp",
    val chipDiesel: String = "Diesel",
    val chipUrea: String = "Urea / Khaad",
    val chipSeed: String = "Seed",
    val chipSpray: String = "Spray",
    val chipTractor: String = "Tractor",
    val chipLabour: String = "Labour"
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
        navMyFarms = "Farms",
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
        noEntriesYet = "No entries yet. Open Khata to add income or expenses.",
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
        navMyFarms = "मेरे खेत",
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
        themeLight = "हल्का (Light)",
        themeDark = "गहरा (Dark)",
        themeSystem = "सिस्टम",
        scoutedLabel = "निरीक्षण पूर्ण ✓",
        needsScoutingLabel = "निरीक्षण बाकी",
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
        farmBook = "फसल / खेत खाता",
        farmBookSubtitle = "खेत की आय, खर्च और उपज का हिसाब",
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
        allLabel = "सभी",
        owned = "स्वयं का",
        shared = "बटाई",
        sownLabel = "बुवाई",
        harvestLabel = "कटाई",
        markPaid = "भुगतान हो गया",
        farmReports = "खेत रिपोर्ट",
        labourReports = "मज़दूर रिपोर्ट",
        allTime = "पूरा समय",
        thisMonth = "इस महीने",
        last3Months = "पिछले 3 महीने",
        thisYear = "इस वर्ष",
        customRange = "तारीख चुनें",
        accountBookFilter = "खाता / खेत चुनें",
        allAccounts = "सभी खाते (कुल)",
        generalDailyBook = "सामान्य (बिना खेत)",
        addWorkerLabel = "मज़दूर जोड़ें",
        searchWorkerHint = "नाम या फ़ोन से खोजें",
        moreDetails = "अधिक विवरण (मात्रा, तारीख, बिल)",
        lessDetails = "अतिरिक्त विवरण छुपाएं",
        attachToFarmPlot = "खेत (खाते) से जोड़ें",
        markDone = "पूर्ण करें",
        nextCare = "अगला काम",
        remindWhatsApp = "WhatsApp",
        chipDiesel = "डीज़ल",
        chipUrea = "यूरिया / खाद",
        chipSeed = "बीज",
        chipSpray = "स्प्रे / दवाई",
        chipTractor = "ट्रैक्टर",
        chipLabour = "मज़दूरी"
    )
    AppLanguage.GU -> AppStrings(
        appName = "ફાર્મ હિસાબ",
        navHome = "હોમ",
        navFarmHisab = "હિસાબ",
        navLabour = "મજૂર",
        navKhata = "ખાતું",
        navReports = "રિપોર્ટ",
        navMyCrops = "મારા પાક",
        navMyFarms = "મારા ખેતર",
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
        themeLight = "લાઇટ",
        themeDark = "ડાર્ક",
        themeSystem = "સિસ્ટમ",
        scoutedLabel = "તપાસ પૂર્ણ ✓",
        needsScoutingLabel = "તપાસ બાકી",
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
        farmBook = "ખેત ખાતું",
        farmBookSubtitle = "ખેતની આવક, ખર્ચ અને ઉપજનો હિસાબ",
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
        allLabel = "બધા",
        owned = "પોતાનું",
        shared = "ભાગીદારી",
        sownLabel = "વાવણી",
        harvestLabel = "લણણી",
        markPaid = "ચૂકવાઈ ગયું",
        farmReports = "ખેતર રિપોર્ટ",
        labourReports = "મજૂર રિપોર્ટ",
        allTime = "બધો સમય",
        thisMonth = "આ મહિનો",
        last3Months = "છેલ્લા 3 મહિના",
        thisYear = "આ વર્ષ",
        customRange = "તારીખ પસંદ કરો",
        accountBookFilter = "ખાતું / ખેતર પસંદ કરો",
        allAccounts = "બધા ખાતા (કુલ)",
        generalDailyBook = "સામાન્ય રોજિંદુ ખાતું",
        addWorkerLabel = "મજૂર ઉમેરો",
        searchWorkerHint = "નામ અથવા ફોનથી શોધો",
        moreDetails = "વધુ વિગતો (જથ્થો, તારીખ, બિલ)",
        lessDetails = "વધારાની વિગતો છુપાવો",
        attachToFarmPlot = "ખેતર (ખાતા) સાથે જોડો",
        markDone = "પૂર્ણ કરો",
        nextCare = "આગળનું કામ",
        remindWhatsApp = "WhatsApp",
        chipDiesel = "ડીઝલ",
        chipUrea = "યુરિયા / ખાતર",
        chipSeed = "બિયારણ",
        chipSpray = "દવા છંટકાવ",
        chipTractor = "ટ્રેક્ટર",
        chipLabour = "મજૂરી"
    )
    AppLanguage.MR -> AppStrings(
        appName = "फार्म हिशोब",
        navHome = "होम",
        navFarmHisab = "हिशोब",
        navLabour = "मजूर",
        navKhata = "खाते",
        navReports = "अहवाल",
        navMyCrops = "माझी पिके",
        navMyFarms = "माझी शेते",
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
        themeLight = "लाईट",
        themeDark = "डार्क",
        themeSystem = "सिस्टम",
        scoutedLabel = "पाहणी पूर्ण ✓",
        needsScoutingLabel = "पाहणी बाकी",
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
        farmBook = "शेत खाते",
        farmBookSubtitle = "शेताचे उत्पन्न, खर्च आणि उत्पादन",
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
        allLabel = "सर्व",
        owned = "स्वतःचे",
        shared = "वाट्याने",
        sownLabel = "पेरणी",
        harvestLabel = "कापणी",
        markPaid = "पैसे दिले",
        farmReports = "शेत रिपोर्ट",
        labourReports = "मजूर रिपोर्ट",
        allTime = "सर्व वेळ",
        thisMonth = "हा महिना",
        last3Months = "मागील 3 महिने",
        thisYear = "हे वर्ष",
        customRange = "तारीख निवडा",
        accountBookFilter = "खाते / शेत निवडा",
        allAccounts = "सर्व खाती (एकूण)",
        generalDailyBook = "सामान्य दैनंदिन खाते",
        addWorkerLabel = "मजूर जोडा",
        searchWorkerHint = "नाव किंवा फोनने शोधा",
        moreDetails = "अधिक तपशील (प्रमाण, तारीख, बिल)",
        lessDetails = "जादा तपशील लपवा",
        attachToFarmPlot = "शेत (खाते) जोडा",
        markDone = "पूर्ण करा",
        nextCare = "पुढील काम",
        remindWhatsApp = "WhatsApp",
        chipDiesel = "डिझेल",
        chipUrea = "युरिया / खत",
        chipSeed = "बियाणे",
        chipSpray = "फवारणी",
        chipTractor = "ट्रॅक्टर",
        chipLabour = "मजुरी"
    )
    AppLanguage.PA -> AppStrings(
        appName = "ਫਾਰਮ ਹਿਸਾਬ",
        navHome = "ਹੋਮ",
        navFarmHisab = "ਹਿਸਾਬ",
        navLabour = "ਮਜ਼ਦੂਰ",
        navKhata = "ਖਾਤਾ",
        navReports = "ਰਿਪੋਰਟ",
        navMyCrops = "ਮੇਰੀਆਂ ਫਸਲਾਂ",
        navMyFarms = "ਮੇਰੇ ਖੇਤ",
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
        themeLight = "ਲਾਈਟ",
        themeDark = "ਡਾਰਕ",
        themeSystem = "ਸਿਸਟਮ",
        scoutedLabel = "ਜਾਂਚ ਪੂਰੀ ✓",
        needsScoutingLabel = "ਜਾਂਚ ਬਾਕੀ",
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
        farmBook = "ਖੇਤ ਖਾਤਾ",
        farmBookSubtitle = "ਖੇਤ ਦੀ ਆਮਦਨ, ਖਰਚੇ ਅਤੇ ਝਾੜ",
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
        allLabel = "ਸਭ",
        owned = "ਆਪਣਾ",
        shared = "ਠੇਕਾ / ਹਿੱਸਾ",
        sownLabel = "ਬਿਜਾਈ",
        harvestLabel = "ਵਾਢੀ",
        markPaid = "ਭੁਗਤਾਨ ਹੋ ਗਿਆ",
        farmReports = "ਖੇਤ ਰਿਪੋਰਟ",
        labourReports = "ਮਜ਼ਦੂਰ ਰਿਪੋਰਟ",
        allTime = "ਸਾਰਾ ਸਮਾਂ",
        thisMonth = "ਇਸ ਮਹੀਨੇ",
        last3Months = "ਪਿਛਲੇ 3 ਮਹੀਨੇ",
        thisYear = "ਇਸ ਸਾਲ",
        customRange = "ਤਾਰੀਖ਼ ਚੁਣੋ",
        accountBookFilter = "ਖਾਤਾ / ਖੇਤ ਚੁਣੋ",
        allAccounts = "ਸਾਰੇ ਖਾਤੇ (ਕੁੱਲ)",
        generalDailyBook = "ਆਮ ਰੋਜ਼ਾਨਾ ਖਾਤਾ",
        addWorkerLabel = "ਮਜ਼ਦੂਰ ਜੋੜੋ",
        searchWorkerHint = "ਨਾਮ ਜਾਂ ਫ਼ੋਨ ਨਾਲ ਲੱਭੋ",
        moreDetails = "ਹੋਰ ਵੇਰਵੇ (ਮਾਤਰਾ, ਤਾਰੀਖ਼, ਬਿੱਲ)",
        lessDetails = "ਵਾਧੂ ਵੇਰਵੇ ਲੁਕਾਓ",
        attachToFarmPlot = "ਖੇਤ (ਖਾਤੇ) ਨਾਲ ਜੋੜੋ",
        markDone = "ਮੁਕੰਮਲ ਕਰੋ",
        nextCare = "ਅਗਲਾ ਕੰਮ",
        remindWhatsApp = "WhatsApp",
        chipDiesel = "ਡੀਜ਼ਲ",
        chipUrea = "ਯੂਰੀਆ / ਖਾਦ",
        chipSeed = "ਬੀਜ",
        chipSpray = "ਸਪਰੇਅ / ਦਵਾਈ",
        chipTractor = "ਟਰੈਕਟਰ",
        chipLabour = "ਮਜ਼ਦੂਰੀ"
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

    fun hasPromptedWeatherPerms(context: Context): Boolean {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean("prompted_weather_perms", false)
    }

    fun markWeatherPermsPrompted(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean("prompted_weather_perms", true)
            .apply()
    }

    private fun todayKey(): String {
        val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        return sdf.format(java.util.Date())
    }

    fun getCompletedAlertIds(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.getStringSet("completed_alert_ids", emptySet())?.toSet() ?: emptySet()
    }

    fun getDismissedAlertIds(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = todayKey()
        val savedDay = prefs.getString("dismissed_alert_date", "") ?: ""
        val dailyDismissed = if (savedDay != today) {
            prefs.edit()
                .putString("dismissed_alert_date", today)
                .putStringSet("dismissed_alert_ids", emptySet())
                .apply()
            emptySet()
        } else {
            prefs.getStringSet("dismissed_alert_ids", emptySet())?.toSet() ?: emptySet()
        }
        return dailyDismissed + getCompletedAlertIds(context)
    }

    fun dismissAlert(context: Context, alertId: String): Set<String> {
        return dismissAlerts(context, listOf(alertId))
    }

    fun dismissAlerts(context: Context, alertIds: Collection<String>): Set<String> {
        if (alertIds.isEmpty()) return getDismissedAlertIds(context)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val today = todayKey()
        val savedDay = prefs.getString("dismissed_alert_date", "") ?: ""
        val currentDaily = if (savedDay == today) {
            prefs.getStringSet("dismissed_alert_ids", emptySet())?.toSet() ?: emptySet()
        } else {
            emptySet()
        }
        val updatedDaily = currentDaily + alertIds
        prefs.edit()
            .putString("dismissed_alert_date", today)
            .putStringSet("dismissed_alert_ids", updatedDaily)
            .apply()
        CropCycleNotificationDispatcher.cancelAlertNotifications(context, alertIds)
        return updatedDaily + getCompletedAlertIds(context)
    }

    fun markAlertCompleted(context: Context, alertId: String): Set<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val updatedCompleted = getCompletedAlertIds(context) + alertId
        prefs.edit()
            .putStringSet("completed_alert_ids", updatedCompleted)
            .apply()
        return dismissAlert(context, alertId)
    }

    fun clearDismissedAlerts(context: Context): Set<String> {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString("dismissed_alert_date", todayKey())
            .putStringSet("dismissed_alert_ids", emptySet())
            .putStringSet("completed_alert_ids", emptySet())
            .apply()
        return emptySet()
    }
}
