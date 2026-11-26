package com.example.dacs3.util

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import com.example.dacs3.Token.TokenManager
import java.util.Locale

object LocaleHelper {

    fun setLocale(context: Context, language: String): Context {
        val locale = getLocaleForLanguage(language)
        Locale.setDefault(locale)

        val resources = context.resources
        val configuration = Configuration(resources.configuration)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.setLocales(LocaleList(locale))
        } else {
            @Suppress("DEPRECATION")
            configuration.locale = locale
        }

        @Suppress("DEPRECATION")
        resources.updateConfiguration(configuration, resources.displayMetrics)

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            context.createConfigurationContext(configuration)
        } else {
            context
        }
    }

    fun applyLanguage(context: Context): Context {
        val tokenManager = TokenManager(context)
        val lang = tokenManager.getLanguage()
        return setLocale(context, lang)
    }

    fun getLocaleForLanguage(lang: String): Locale {
        return when (lang.lowercase()) {
            "vi" -> Locale("vi")
            "ja" -> Locale.JAPANESE
            "ko" -> Locale.KOREAN
            "zh", "cn" -> Locale.SIMPLIFIED_CHINESE
            else -> Locale.ENGLISH
        }
    }
}
