package de.adv990de.obd2.ui.permission

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.os.Build

/**
 * Ob die App jetzt nach `POST_NOTIFICATIONS` fragen soll: nur ab Android 13 (davor gibt es die Berechtigung nicht), nur solange sie fehlt und nur einmal je Prozess
 * ([NotificationPromptMemory]) — Android zeigt den Dialog nach zwei Ablehnungen ohnehin nicht mehr, und eine Frage bei jedem Tipp waere Laerm. Die Berechtigung ist optional und sperrt nie:
 * ohne sie laeuft alles, nur die Benachrichtigungen (Alarme, Wartungserinnerung) bleiben unsichtbar; die Hinweiszeilen der Einstellungen sagen es.
 */
internal fun shouldAskNotifications(sdkInt: Int, granted: Boolean, alreadyAskedThisProcess: Boolean): Boolean =
    sdkInt >= Build.VERSION_CODES.TIRAMISU && !granted && !alreadyAskedThisProcess

/**
 * Ob in diesem Prozess schon nach den Benachrichtigungen gefragt wurde (Speicher, nicht persistiert: ein neuer Start darf wieder fragen, wenn noch nichts entschieden ist).
 * Gesetzt von jeder Stelle, die [optionalPermissions] mit anfragt.
 */
internal object NotificationPromptMemory {
    @Volatile
    var askedThisProcess: Boolean = false
}

/** Ist `POST_NOTIFICATIONS` erteilt? Vor Android 13 gibt es die Berechtigung nicht — dann gilt sie als erteilt (es gibt nichts zu fragen). */
@SuppressLint("InlinedApi")
internal fun notificationPermissionGranted(context: Context, sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
    sdkInt < Build.VERSION_CODES.TIRAMISU || context.isPermissionGranted(Manifest.permission.POST_NOTIFICATIONS)

/**
 * Der Schalter „Wartungserinnerung“: schreibt den Wert und fragt beim EINSCHALTEN die Benachrichtigungen an, wenn [askNotifications] es verlangt (s. [shouldAskNotifications]).
 * Ein Nutzer, der nur das Logbuch benutzt, wuerde sonst nie gefragt (die Frage beim Start gibt es nicht mehr).
 */
internal fun handleReminderSwitch(
    on: Boolean,
    askNotifications: Boolean,
    setEnabled: (Boolean) -> Unit,
    requestNotifications: () -> Unit,
) {
    setEnabled(on)
    if (on && askNotifications) requestNotifications()
}
