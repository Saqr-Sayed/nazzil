package com.saqr.nazzil

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.saqr.nazzil.di.AppContainer
import com.saqr.nazzil.downloads.DownloadNotifications

class NazzilApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        DownloadNotifications.createChannel(this)
        // Arabic is the product's default language; English is opt-in from Settings.
        AppCompatDelegate.setApplicationLocales(
            LocaleListCompat.forLanguageTags(container.settings.settings.value.language),
        )
    }
}
