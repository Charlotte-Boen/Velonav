package com.example.util

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import com.example.model.AppLanguage
import java.util.Locale

object LocaleHelper {
    private const val PREFS_NAME = "velonav_locale_prefs"
    private const val KEY_LANGUAGE = "app_language"

    fun getSavedLanguageSync(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val tag = prefs.getString(KEY_LANGUAGE, AppLanguage.SYSTEM.tag)
        return AppLanguage.entries.firstOrNull { it.tag == tag } ?: AppLanguage.SYSTEM
    }

    fun saveLanguageSync(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language.tag)
            .apply()
    }

    fun wrapContext(base: Context, language: AppLanguage = getSavedLanguageSync(base)): Context {
        val targetLocale = resolveLocale(language)
        Locale.setDefault(targetLocale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(targetLocale)
        config.setLocales(LocaleList(targetLocale))
        config.setLayoutDirection(targetLocale)
        return base.createConfigurationContext(config)
    }

    fun resolveLocale(language: AppLanguage): Locale {
        return when (language) {
            AppLanguage.SYSTEM -> Resources.getSystem().configuration.locales[0] ?: Locale.ENGLISH
            AppLanguage.EN -> Locale.ENGLISH
            AppLanguage.ZH -> Locale.SIMPLIFIED_CHINESE
            AppLanguage.ZH_TW -> Locale.TRADITIONAL_CHINESE
            AppLanguage.FR -> Locale.FRENCH
            AppLanguage.DE -> Locale.GERMAN
            AppLanguage.ES -> Locale.forLanguageTag("es")
            AppLanguage.AR -> Locale.forLanguageTag("ar")
            AppLanguage.JA -> Locale.JAPANESE
            AppLanguage.KO -> Locale.KOREAN
            AppLanguage.PT -> Locale.forLanguageTag("pt")
            AppLanguage.IT -> Locale.ITALIAN
        }
    }
}
