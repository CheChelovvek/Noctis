package com.example.localization

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import com.example.domain.AppLanguage
import java.util.Locale

object LocaleHelper {
    private val supportedTags = setOf("ru", "en", "pl", "de", "fr", "es", "uk")

    fun resolveLanguageTag(selected: AppLanguage): String {
        if (selected != AppLanguage.SYSTEM) {
            return selected.tag
        }
        val systemLang = Locale.getDefault().language.lowercase(Locale.ROOT)
        return if (systemLang in supportedTags) systemLang else "ru"
    }

    fun wrapContext(base: Context, language: AppLanguage): Context {
        val tag = resolveLanguageTag(language)
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(base.resources.configuration)
        config.setLocales(LocaleList(locale))
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
