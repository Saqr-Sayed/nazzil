package com.saqr.nazzil.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.saqr.nazzil.R
import com.saqr.nazzil.di.AppContainer
import com.saqr.nazzil.engine.EngineState
import com.saqr.nazzil.ui.components.NazzilBottomBar
import com.saqr.nazzil.ui.components.PaperBackground
import com.saqr.nazzil.ui.screens.EngineInitScreen
import kotlinx.coroutines.launch

@Composable
fun NazzilRoot(container: AppContainer) {
    val engineState by container.engine.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { container.engine.initialize() }
    PaperBackground {
        AnimatedContent(
            targetState = engineState is EngineState.Ready,
            transitionSpec = { fadeIn(tween(320)) togetherWith fadeOut(tween(200)) },
            label = "engineGate",
        ) { ready ->
            if (ready) {
                // T9–T13 replace this shell with the real tab screens and pushed destinations.
                val version = (engineState as? EngineState.Ready)?.version
                TabShellPlaceholder(version = version)
            } else {
                EngineInitScreen(
                    phase = (engineState as? EngineState.Initializing)?.phase,
                    failedDetail = (engineState as? EngineState.Failed)?.detail,
                    onRetry = { scope.launch { container.engine.initialize() } },
                )
            }
        }
    }
}

@Composable
private fun TabShellPlaceholder(version: String?) {
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
        bottomBar = { NazzilBottomBar(selected = tab, onSelect = { tab = it }) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(
                        when (tab) {
                            Tab.HOME -> R.string.tab_home
                            Tab.DOWNLOADS -> R.string.tab_downloads
                            Tab.SETTINGS -> R.string.tab_settings
                        }
                    ),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.placeholder_coming_soon),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
