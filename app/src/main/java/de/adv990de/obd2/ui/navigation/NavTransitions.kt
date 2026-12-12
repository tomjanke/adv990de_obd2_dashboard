package de.adv990de.obd2.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.EaseOutCubic
import androidx.navigation.NavBackStackEntry

/** Dauer des Schiebens einer Unterseite (Entscheidung des Nutzers 2026-12-06): 220 ms, `EaseOutCubic`, nie Spring. */
internal const val PAGE_SLIDE_MS = 220

/** Dauer der Ueberblendung beim Wechsel zwischen Reitern (Entscheidung des Nutzers 2026-12-06): 150 ms. */
internal const val TAB_FADE_MS = 150

/** Welcher Uebergang zwischen zwei Zielen des NavHost gespielt wird. */
internal enum class NavTransitionKind {
    /** Wechsel zwischen Reitern (oder unbekanntes Ziel): beide Seiten ueberblenden. */
    TabFade,

    /** Eine Unterseite desselben Reiters oeffnet sich: sie schiebt sich vom Ende her herein. */
    PageForward,

    /** Zurueck innerhalb desselben Reiters: die Seite schiebt sich zum Ende hinaus. */
    PageBack,
}

/**
 * Der Uebergang von [fromRoute] nach [toRoute] (die Muster aus `destination.route`). Gehoeren beide ueber [parentTab] zum selben Reiter, schiebt sich die Seite
 * ([NavTransitionKind.PageForward], bei [isPop] [NavTransitionKind.PageBack]); sonst — anderer Reiter, unbekannte oder fehlende Route — ueberblendet es. Rein, ohne
 * eigene Zuordnungstabelle: der Reiter einer Route steht nur in [parentTab].
 */
internal fun navTransitionKind(fromRoute: String?, toRoute: String?, isPop: Boolean): NavTransitionKind {
    val fromTab = parentTab(fromRoute) ?: return NavTransitionKind.TabFade
    if (fromTab != parentTab(toRoute)) return NavTransitionKind.TabFade
    return if (isPop) NavTransitionKind.PageBack else NavTransitionKind.PageForward
}

private val AnimatedContentTransitionScope<NavBackStackEntry>.kind: NavTransitionKind
    get() = navTransitionKind(initialState.destination.route, targetState.destination.route, isPop = false)

private val AnimatedContentTransitionScope<NavBackStackEntry>.popKind: NavTransitionKind
    get() = navTransitionKind(initialState.destination.route, targetState.destination.route, isPop = true)

private fun <T> pageSpec() = tween<T>(PAGE_SLIDE_MS, easing = EaseOutCubic)

private fun <T> fadeSpec() = tween<T>(TAB_FADE_MS)

internal val appEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    when (kind) {
        NavTransitionKind.PageForward -> slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, pageSpec())
        else -> fadeIn(fadeSpec())
    }
}

internal val appExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    when (kind) {
        NavTransitionKind.PageForward -> slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, pageSpec())
        else -> fadeOut(fadeSpec())
    }
}

internal val appPopEnterTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
    when (popKind) {
        NavTransitionKind.PageBack -> slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, pageSpec())
        else -> fadeIn(fadeSpec())
    }
}

internal val appPopExitTransition: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
    when (popKind) {
        NavTransitionKind.PageBack -> slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, pageSpec())
        else -> fadeOut(fadeSpec())
    }
}
