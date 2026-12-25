package com.saqr.nazzil

import android.app.Application
import com.saqr.nazzil.di.AppContainer
import com.saqr.nazzil.downloads.DownloadNotifications

class NazzilApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        DownloadNotifications.createChannel(this)
    }
}
