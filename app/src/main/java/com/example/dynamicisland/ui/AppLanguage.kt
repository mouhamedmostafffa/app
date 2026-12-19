package com.example.dynamicisland.ui

import androidx.compose.runtime.staticCompositionLocalOf

val LocalAppLanguage = staticCompositionLocalOf { "ar" }

/** Shared language selection used by the activity and the separate overlay window. */
object AppLanguageState {
    @Volatile
    var language: String = "ar"
}

internal fun tr(ar: String, en: String): String =
    if (AppLanguageState.language == "en") en else ar
