package com.saqr.nazzil

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.saqr.nazzil.di.AppContainer
import com.saqr.nazzil.ui.NazzilRoot
import com.saqr.nazzil.ui.theme.NazzilTheme

class MainActivity : AppCompatActivity() {
    private val container: AppContainer
        get() = (application as NazzilApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle()
            NazzilTheme(theme = settings.theme) {
                NazzilRoot(container)
            }
        }
    }
}
