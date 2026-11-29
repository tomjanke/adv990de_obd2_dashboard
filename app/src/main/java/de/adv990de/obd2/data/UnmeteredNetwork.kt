package de.adv990de.obd2.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn

/**
 * Ob gerade ein Netz da ist, ueber das die Karten geladen werden duerfen: eines mit Internet, das das System als geprueft fuehrt und **nicht getaktet** ist (ein WLAN; ein Hotspot des eigenen
 * Telefons und Mobilfunk gelten als getaktet). Nutzerentscheidung vom 2026-11-29: automatisch, nur im WLAN. Braucht die normale Berechtigung `ACCESS_NETWORK_STATE` (kein Dialog).
 */
internal fun isUnmeteredUsable(hasInternet: Boolean, notMetered: Boolean, validated: Boolean): Boolean = hasInternet && notMetered && validated

internal class UnmeteredNetwork(private val context: Context) {
    /** Folgt dem Standardnetz des Telefons; `false`, solange keines da ist. */
    fun state(scope: CoroutineScope): StateFlow<Boolean> {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        return callbackFlow {
            if (manager == null) {
                trySend(false)
                awaitClose { }
                return@callbackFlow
            }
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                    trySend(
                        isUnmeteredUsable(
                            hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
                            notMetered = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED),
                            validated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
                        ),
                    )
                }

                override fun onLost(network: Network) {
                    trySend(false)
                }
            }
            try {
                manager.registerDefaultNetworkCallback(callback)
            } catch (e: SecurityException) {
                // Ohne die Berechtigung (sie steht im Manifest) oder bei zu vielen Rueckrufen: kein Download, kein Absturz.
                trySend(false)
            } catch (e: RuntimeException) {
                trySend(false)
            }
            awaitClose { runCatching { manager.unregisterNetworkCallback(callback) } }
        }.distinctUntilChanged().stateIn(scope, SharingStarted.Eagerly, false)
    }
}
