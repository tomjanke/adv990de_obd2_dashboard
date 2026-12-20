package de.adv990de.obd2.ui.permission

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.content.PermissionChecker

// Lint's InlinedApi guard only recognizes a direct `Build.VERSION.SDK_INT >= ...` comparison —
// it can't see through `sdkInt` as a parameter, even though the real call sites below all use
// the default (the true Build.VERSION.SDK_INT) and only tests ever override it. The guard here
// is real, just not statically visible to that specific check.
/**
 * Die Berechtigungen, die das VERBINDEN mit einem Adapter braucht (und die Liste der gekoppelten Geraete). Sie sperren die App nicht mehr
 * (seit dem Demo-Modus gibt es kein globales Tor): Logbuch, Tracks, Nachfahren, Einstellungen und die Demo laufen ohne sie. Gefragt wird dort, wo
 * sie gebraucht wird (Einstellungen → Verbindung, [BluetoothPermissionPrompt]). `POST_NOTIFICATIONS` gehoert bewusst nicht dazu (s. [optionalPermissions]).
 */
@SuppressLint("InlinedApi")
internal fun requiredPermissions(sdkInt: Int = Build.VERSION.SDK_INT): Array<String> = buildList {
    // Die App verbindet sich nur mit gekoppelten Classic-Adaptern (kein BLE-Scan mehr, 1.24.9): das braucht
    // BLUETOOTH_CONNECT (ab API 31) bzw. BLUETOOTH (bis API 30). BLUETOOTH_SCAN, BLUETOOTH_ADMIN und der Standort bis
    // API 30 gehoerten nur zum entfernten BLE-Scan.
    if (sdkInt >= Build.VERSION_CODES.S) {
        add(Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        add(Manifest.permission.BLUETOOTH)
    }
}.toTypedArray()

/**
 * Wird mit angefragt, sperrt aber nie: Der Vordergrunddienst laeuft auch ohne `POST_NOTIFICATIONS`
 * (nur seine Benachrichtigung bleibt unsichtbar). Gefragt wird sie dort, wo eine Benachrichtigung entstehen kann: mit der Bluetooth-Berechtigung
 * beim ersten echten Verbinden und beim Einschalten der Wartungserinnerung (s. [shouldAskNotifications]) — nicht mehr beim Start.
 */
@SuppressLint("InlinedApi")
internal fun optionalPermissions(sdkInt: Int = Build.VERSION.SDK_INT): Array<String> =
    if (sdkInt >= Build.VERSION_CODES.TIRAMISU) arrayOf(Manifest.permission.POST_NOTIFICATIONS) else emptyArray()

/** Alles, was der System-Dialog abfragt: Pflicht plus optional, in einem Aufruf. */
internal fun requestedPermissions(sdkInt: Int = Build.VERSION.SDK_INT): Array<String> =
    requiredPermissions(sdkInt) + optionalPermissions(sdkInt)

/** Ob alles da ist, was das Verbinden braucht — haengt ausschliesslich an den Pflicht-Berechtigungen, nie an den optionalen. */
internal fun allRequiredGranted(
    sdkInt: Int = Build.VERSION.SDK_INT,
    isGranted: (String) -> Boolean,
): Boolean = requiredPermissions(sdkInt).all(isGranted)

/** Oeffnet die App-Detailseite der Systemeinstellungen — der Weg zurueck, wenn der Dialog nicht mehr erscheint. */
internal fun appSettingsIntent(packageName: String): Intent =
    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))

internal fun Context.isPermissionGranted(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PermissionChecker.PERMISSION_GRANTED
