package com.cardnest.vault.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.cardnest.vault.domain.model.AppLanguage

/**
 * Lightweight zero-dependency reactive localization bundle supporting
 * English, Hinglish, and हिंदी without recreating Activity or bloating APK size.
 */
data class AppStrings(
    val appName: String,
    val offlineEncrypted: String,
    val unlockVault: String,
    val lockNow: String,
    val settings: String,
    val addCard: String,
    val scanCard: String,
    val banksAndVariants: String,
    val loansAndCardLoans: String,
    val subscriptions: String,
    val cashflowAndInsights: String,
    val totalCreditUtilization: String,
    val upcomingBills: String,
    val cardEmis: String,
    val yourCards: String,
    val paid: String,
    val unpaid: String,
    val allUnpaid: String,
    val schedule: String,
    val foreclosure: String,
    val exportPdf: String,
    val exportCsv: String,
    val language: String,
    val notificationTime: String,
    val autoBackup: String,
    val runBackupNow: String,
    val searchPlaceholder: String,
    val bestCardToday: String,
    val internationalForexHelper: String,
    val cardNetValueRoi: String,
    val monthlySpendCap: String,
    val back: String,
    val save: String,
    val cancel: String,
    val delete: String
)

object AppStringBundles {
    val English = AppStrings(
        appName = "CardNest",
        offlineEncrypted = "100% Offline • Encrypted Vault",
        unlockVault = "Unlock Vault",
        lockNow = "Lock Vault",
        settings = "Settings",
        addCard = "Add Card",
        scanCard = "Scan Card",
        banksAndVariants = "Banks & Variants",
        loansAndCardLoans = "Loans & Card Loans",
        subscriptions = "Subscriptions",
        cashflowAndInsights = "Cashflow & Insights",
        totalCreditUtilization = "Total Credit Utilization",
        upcomingBills = "Upcoming Bill Due Dates",
        cardEmis = "Card EMIs",
        yourCards = "Your Cards",
        paid = "Paid",
        unpaid = "Unpaid",
        allUnpaid = "All Unpaid",
        schedule = "Schedule",
        foreclosure = "Foreclosure",
        exportPdf = "Export PDF Report",
        exportCsv = "Export CSV Report",
        language = "App Language",
        notificationTime = "Reminder Time",
        autoBackup = "Auto Encrypted Local Backup",
        runBackupNow = "Run Backup Now",
        searchPlaceholder = "Search bank, variant, nickname or last 4...",
        bestCardToday = "Best Card to Spend Today",
        internationalForexHelper = "Forex / International Spend Helper",
        cardNetValueRoi = "Card Net-Value (ROI)",
        monthlySpendCap = "Monthly Spending Cap",
        back = "Back",
        save = "Save",
        cancel = "Cancel",
        delete = "Delete"
    )

    val Hinglish = AppStrings(
        appName = "CardNest",
        offlineEncrypted = "100% Offline • Encrypted Vault",
        unlockVault = "Vault Kholein",
        lockNow = "Abhi Lock Karein",
        settings = "Settings",
        addCard = "Card Add Karein",
        scanCard = "Card Scan Karein",
        banksAndVariants = "Banks & Variants",
        loansAndCardLoans = "Loans aur Card Loans",
        subscriptions = "Subscriptions",
        cashflowAndInsights = "Cashflow & Insights",
        totalCreditUtilization = "Total Credit Utilization",
        upcomingBills = "Aane Wale Bills",
        cardEmis = "Card EMIs",
        yourCards = "Aapke Cards",
        paid = "Paid",
        unpaid = "Unpaid",
        allUnpaid = "Sab Unpaid",
        schedule = "Schedule",
        foreclosure = "Foreclosure",
        exportPdf = "PDF Report Export",
        exportCsv = "CSV Report Export",
        language = "App Bhasha (Language)",
        notificationTime = "Reminder Ka Time",
        autoBackup = "Auto Encrypted Local Backup",
        runBackupNow = "Abhi Backup Le",
        searchPlaceholder = "Bank, variant, naam ya last 4 search karein...",
        bestCardToday = "Aaj Spend Karne Ke Liye Best Card",
        internationalForexHelper = "Forex / International Spend Helper",
        cardNetValueRoi = "Card Net-Value (ROI)",
        monthlySpendCap = "Monthly Spend Limit",
        back = "Wapas",
        save = "Save Karein",
        cancel = "Cancel",
        delete = "Delete"
    )

    val Hindi = AppStrings(
        appName = "CardNest",
        offlineEncrypted = "100% ऑफ़लाइन • एन्क्रिप्टेड वॉल्ट",
        unlockVault = "वॉल्ट खोलें",
        lockNow = "वॉल्ट लॉक करें",
        settings = "सेटिंग्स",
        addCard = "कार्ड जोड़ें",
        scanCard = "कार्ड स्कैन करें",
        banksAndVariants = "बैंक और वेरिएंट",
        loansAndCardLoans = "लोन और कार्ड लोन",
        subscriptions = "सब्सक्रिप्शन",
        cashflowAndInsights = "कैशफ़्लो और इनसाइट्स",
        totalCreditUtilization = "कुल क्रेडिट उपयोग",
        upcomingBills = "आगामी बिल देय तिथियाँ",
        cardEmis = "कार्ड EMI",
        yourCards = "आपके कार्ड",
        paid = "भुगतान हुआ",
        unpaid = "अवैतनिक",
        allUnpaid = "सभी अवैतनिक",
        schedule = "शेड्यूल",
        foreclosure = "फोरक्लोज़र",
        exportPdf = "PDF रिपोर्ट निर्यात",
        exportCsv = "CSV रिपोर्ट निर्यात",
        language = "ऐप की भाषा",
        notificationTime = "रिमाइंडर समय",
        autoBackup = "ऑटो एन्क्रिप्टेड लोकल बैकअप",
        runBackupNow = "अभी बैकअप लें",
        searchPlaceholder = "बैंक, वेरिएंट, नाम या अंतिम 4 अंक खोजें...",
        bestCardToday = "आज खर्च के लिए सर्वश्रेष्ठ कार्ड",
        internationalForexHelper = "फॉरेक्स / अंतर्राष्ट्रीय खर्च सहायक",
        cardNetValueRoi = "कार्ड नेट-वैल्यू (ROI)",
        monthlySpendCap = "मासिक खर्च सीमा",
        back = "वापस",
        save = "सहेजें",
        cancel = "रद्द करें",
        delete = "हटाएं"
    )

    fun forLanguage(language: AppLanguage): AppStrings = when (language) {
        AppLanguage.ENGLISH -> English
        AppLanguage.HINGLISH -> Hinglish
        AppLanguage.HINDI -> Hindi
    }
}

val LocalAppStrings = staticCompositionLocalOf { AppStringBundles.English }
