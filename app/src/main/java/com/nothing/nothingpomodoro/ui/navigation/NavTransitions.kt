package com.nothing.nothingpomodoro.ui.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable

private const val NAV_MS = 240

private val screenEnter =
    fadeIn(tween(NAV_MS)) + slideInHorizontally(tween(NAV_MS)) { fullWidth -> fullWidth / 5 }

private val screenExit =
    fadeOut(tween(NAV_MS)) + slideOutHorizontally(tween(NAV_MS)) { fullWidth -> -fullWidth / 5 }

private val screenPopEnter =
    fadeIn(tween(NAV_MS)) + slideInHorizontally(tween(NAV_MS)) { fullWidth -> -fullWidth / 5 }

private val screenPopExit =
    fadeOut(tween(NAV_MS)) + slideOutHorizontally(tween(NAV_MS)) { fullWidth -> fullWidth / 5 }

/** Standard forward/back transitions for secondary screens (dashboard, settings). */
fun NavGraphBuilder.smoothComposable(
    route: String,
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit
) {
    composable(
        route = route,
        enterTransition = { screenEnter },
        exitTransition = { screenExit },
        popEnterTransition = { screenPopEnter },
        popExitTransition = { screenPopExit },
        content = content
    )
}
