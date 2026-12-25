package com.saqr.nazzil.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/** Calm paper backdrop with no decoration, used by the minimal/tool-focused home variants. */
@Composable
fun PaperBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val background = MaterialTheme.colorScheme.background
    Box(modifier = modifier.fillMaxSize().background(background)) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) { content() }
    }
}
