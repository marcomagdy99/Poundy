package com.masarifi.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf

enum class AppLanguage(val code: String, val label: String, val isRtl: Boolean) {
    EN("en", "English", false),
    AR("ar", "العربية", true),
    DE("de", "Deutsch", false),
    FR("fr", "Français", false);

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
    }
}

val LocalAppLanguage = compositionLocalOf { AppLanguage.EN }

@Composable
fun tr(en: String, ar: String, de: String, fr: String): String =
    when (LocalAppLanguage.current) {
        AppLanguage.EN -> en
        AppLanguage.AR -> ar
        AppLanguage.DE -> de
        AppLanguage.FR -> fr
    }
