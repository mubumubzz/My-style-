package com.example.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

/**
 * Current app display language ("en" or "ar").
 */
val LocalAppLanguage = compositionLocalOf { "en" }

fun normalizeAppLanguage(raw: String?): String =
    if (raw?.equals("ar", ignoreCase = true) == true) "ar" else "en"

fun isArabicLang(lang: String?): Boolean = normalizeAppLanguage(lang) == "ar"

fun tr(lang: String?, en: String, ar: String): String =
    if (isArabicLang(lang)) ar else en

@Composable
fun tr(en: String, ar: String): String =
    tr(LocalAppLanguage.current, en, ar)

object AtelierI18n {
    fun tabLabel(id: String, lang: String?): String {
        val isAr = isArabicLang(lang)
        return when (id.lowercase()) {
            "bespoke" -> if (isAr) "تفصيل" else "Bespoke"
            "clients" -> if (isAr) "العملاء" else "Clients"
            "pos" -> if (isAr) "نقطة البيع" else "POS"
            "orders" -> if (isAr) "الطلبات" else "Orders"
            "kot" -> if (isAr) "أمر الخياطة" else "KOT"
            "sheets" -> if (isAr) "الشيتات" else "Sheets"
            "dashboard" -> if (isAr) "التقارير" else "Dashboard"
            "settings" -> if (isAr) "الإعدادات" else "Settings"
            "my_jobs" -> if (isAr) "أعمالي" else "My Jobs"
            "my_jobs_kot" -> if (isAr) "أعمالي (KOT)" else "My Jobs (KOT)"
            "switch_user" -> if (isAr) "تبديل المستخدم" else "Switch User"
            "switch" -> if (isAr) "تبديل" else "Switch"
            else -> id
        }
    }

    fun roleLabel(role: String?, lang: String?): String {
        val isAr = isArabicLang(lang)
        return when (role?.lowercase()?.trim()) {
            "owner" -> if (isAr) "المالك" else "OWNER"
            "manager" -> if (isAr) "المدير" else "MANAGER"
            "stylist", "staff" -> if (isAr) "موظف" else "STAFF"
            "tailor" -> if (isAr) "خياط" else "TAILOR"
            else -> role?.uppercase()?.ifBlank { if (isAr) "موظف" else "STAFF" } ?: if (isAr) "موظف" else "STAFF"
        }
    }

    fun branchCountLabel(count: Int, lang: String?): String =
        if (isArabicLang(lang)) "$count فرع ▾" else "$count Br ▾"
}
