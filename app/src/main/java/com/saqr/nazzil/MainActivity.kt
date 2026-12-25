package com.saqr.nazzil

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.saqr.nazzil.data.SettingsRepository
import com.saqr.nazzil.di.AppContainer
import com.saqr.nazzil.ui.MainViewModel
import com.saqr.nazzil.ui.NazzilRoot
import com.saqr.nazzil.ui.Tab
import com.saqr.nazzil.ui.theme.NazzilTheme
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val container: AppContainer
        get() = (application as NazzilApp).container

    /** Arabic is the default regardless of device language; English is opt-in from Settings. */
    override fun attachBaseContext(newBase: Context) {
        val tag = SettingsRepository.savedLanguage(newBase)
        val locale = Locale.forLanguageTag(tag)
        val config = Configuration(newBase.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle()
            NazzilTheme(theme = settings.theme) {
                NazzilRoot(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-apply after an Activity relaunch (language switch); the recreated window can lose edge-to-edge.
        WindowCompat.setDecorFitsSystemWindows(window, false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(EXTRA_OPEN_DOWNLOADS, false)) {
            intent.removeExtra(EXTRA_OPEN_DOWNLOADS)
            viewModel.showDownloads()
            return
        }
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            intent.removeExtra(Intent.EXTRA_TEXT)
            if (!text.isNullOrBlank()) viewModel.openSharedText(text)
        }
    }

    companion object {
        const val EXTRA_OPEN_DOWNLOADS = "open_downloads"
    }
}
