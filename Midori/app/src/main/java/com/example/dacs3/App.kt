package com.example.dacs3

import android.app.Application
import android.content.Context
import com.example.dacs3.util.LocaleHelper

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        LocaleHelper.applyLanguage(this)
    }

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleHelper.applyLanguage(base))
    }
}
