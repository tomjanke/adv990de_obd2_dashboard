package de.adv990de.obd2.ui.settings

import androidx.annotation.StringRes
import de.adv990de.obd2.R

/**
 * Warum die Demo gerade nicht gestartet werden kann: es steht eine Verbindung, ein Verbindungsversuch oder eine Wiederverbindung. Jede Ursache hat ihren eigenen Text
 * ("erst trennen"). Die Demo ersetzt nie eine echte Verbindung — ein Fahrzeug wird nie versehentlich getrennt.
 */
enum class DemoBlock(@param:StringRes val messageRes: Int) {
    Connected(R.string.demo_start_blocked_connected),
    Connecting(R.string.demo_start_blocked_connecting),
    Reconnecting(R.string.demo_start_blocked_reconnecting),
}

/**
 * Die Regel des Einstiegs "Demo": frei (`null`) nur, wenn nichts verbunden ist, nichts verbindet und keine Wiederverbindung laeuft. Bei mehreren Ursachen gilt die staerkste
 * (eine stehende Verbindung vor einem Versuch vor einer Wiederverbindung). Rein, ohne Android; `SettingsViewModel.startDemo` wendet sie auf die Werte des Repositorys an.
 */
fun demoStartBlockedReason(isConnected: Boolean, isConnecting: Boolean, isReconnecting: Boolean): DemoBlock? = when {
    isConnected -> DemoBlock.Connected
    isConnecting -> DemoBlock.Connecting
    isReconnecting -> DemoBlock.Reconnecting
    else -> null
}
