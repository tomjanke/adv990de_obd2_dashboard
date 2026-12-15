package de.adv990de.obd2.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent

/** Der Intent, mit dem ein Text geteilt wird (`ACTION_SEND`, `text/plain`); eigene Funktion, damit ein Test ihn ohne Teilen-Menue lesen kann. */
internal fun shareTextIntent(text: String): Intent = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_TEXT, text)
}

/**
 * Oeffnet das Teilen-Menue des Systems fuer [text] (der Verbindungsbericht). Es entsteht keine Datei und kein Cache-Eintrag: der Text verlaesst die App nur, wenn der Nutzer
 * eine Empfaenger-App waehlt. Liefert `false`, wenn keine App ihn annehmen kann — der Aufrufer sagt das dann in einer Snackbar.
 */
internal fun shareText(context: Context, text: String, chooserTitle: String): Boolean =
    try {
        context.startActivity(Intent.createChooser(shareTextIntent(text), chooserTitle))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
