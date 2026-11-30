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
    val thankYou: String
)

fun stringsFor(lang: AppLanguage): AppStrings = when (lang) {
    AppLanguage.EN -> AppStrings(
        appName = "FarmHisab",
        navHome = "Home",
        navFarmHisab = "Hisab",
        navLabour = "Labour",
        navKhata = "Khata",
        navReports = "Reports",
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
        thankYou = "Thank You!"
    )
    AppLanguage.HI -> AppStrings(
        appName = "फार्म हिसाब",
        navHome = "होम",
        navFarmHisab = "हिसाब",
        navLabour = "मजदूर",
        navKhata = "खाता",
        navReports = "रिपोर्ट",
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
        thankYou = "धन्यवाद!"
    )
    AppLanguage.GU -> AppStrings(
        appName = "ફાર્મ હિસાબ",
        navHome = "હોમ",
        navFarmHisab = "હિસાબ",
        navLabour = "મજૂર",
        navKhata = "ખાતું",
        navReports = "રિપોર્ટ",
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
        thankYou = "આભાર!"
    )
    AppLanguage.MR -> AppStrings(
        appName = "फार्म हिशोब",
        navHome = "होम",
        navFarmHisab = "हिशोब",
        navLabour = "मजूर",
        navKhata = "खाते",
        navReports = "अहवाल",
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
        thankYou = "धन्यवाद!"
    )
    AppLanguage.PA -> AppStrings(
        appName = "ਫਾਰਮ ਹਿਸਾਬ",
        navHome = "ਹੋਮ",
        navFarmHisab = "ਹਿਸਾਬ",
        navLabour = "ਮਜ਼ਦੂਰ",
        navKhata = "ਖਾਤਾ",
        navReports = "ਰਿਪੋਰਟ",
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
        thankYou = "ਧੰਨਵਾਦ!"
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
