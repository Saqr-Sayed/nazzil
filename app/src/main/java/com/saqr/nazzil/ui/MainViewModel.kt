package com.saqr.nazzil.ui

/** Top-level tabs shown in the bottom bar. */
enum class Tab { HOME, DOWNLOADS, SETTINGS }

/** Full-screen destinations pushed over the tab shell. */
sealed interface Screen {
    data object None : Screen
    data object Analyze : Screen
    data object Options : Screen
}

data class NavState(val tab: Tab = Tab.HOME, val screen: Screen = Screen.None)
