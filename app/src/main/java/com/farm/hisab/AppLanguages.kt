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
        thankYou = "Thank You!"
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
        thankYou = "धन्यवाद!"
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
        thankYou = "આભાર!"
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
        thankYou = "धन्यवाद!"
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
