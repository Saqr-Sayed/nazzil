package com.saqr.nazzil.di

import android.content.Context
import com.saqr.nazzil.data.SettingsRepository
import com.saqr.nazzil.data.TaskStore
import com.saqr.nazzil.engine.EngineManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.io.File

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val settings = SettingsRepository(appContext)
    val engine = EngineManager(appContext)
    val taskStore = TaskStore(appContext, applicationScope)
    val archiveFile: String = File(appContext.filesDir, "archive.txt").absolutePath
    val tempDir: String = File(appContext.cacheDir, "ytdlp-tmp").apply { mkdirs() }.absolutePath
}
