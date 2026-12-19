package de.adv990de.obd2.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper

/**
 * Nur Debug-Build: loest auf Zuruf einen echten Absturz aus, damit sich die lokalen Absturzberichte am Geraet pruefen lassen
 * (`adb shell am broadcast -n de.adv990de.obd2.debug/de.adv990de.obd2.debug.DebugCrashReceiver`). Der Release-Build kennt die Klasse nicht.
 * Der Fehler wird auf dem Hauptfaden geworfen (nicht im Receiver selbst, den das System sonst abfaengt und als ANR-nahe Meldung behandelt).
 */
class DebugCrashReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Handler(Looper.getMainLooper()).post { throw RuntimeException("Debug crash test") }
    }
}
