package de.adv990de.obd2.ui.welcome

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import de.adv990de.obd2.data.seedBlocking
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Wann der Willkommensbildschirm von selbst erscheint: nur bei einer **Neuinstallation** und nur, solange er nicht erledigt ist.
 *
 * "Neuinstallation" folgt aus `PackageInfo`: bei der ersten Installation sind `firstInstallTime` und `lastUpdateTime` gleich, jedes Update (auch `adb install -r`) setzt die zweite
 * spaeter. Es braucht keinen neuen Zustand, und ein Nutzer, der von einer frueheren Version aktualisiert, sieht den Bildschirm nie von selbst. **Geloeschte App-Daten setzen diese
 * Zeiten nicht zurueck:** wer die Daten einer aktualisierten App loescht, sieht ihn nicht von selbst (er erreicht ihn ueber Einstellungen → Info & Wartung → "Einfuehrung"); ein
 * "sicheres" Signal fuer "bestehender Nutzer" gibt es bei leeren Daten nicht, das ist so gewollt.
 */
fun shouldShowWelcome(onboardingDone: Boolean, firstInstallTime: Long, lastUpdateTime: Long): Boolean =
    !onboardingDone && firstInstallTime == lastUpdateTime

/** Die beiden Zeitstempel des Pakets in Millisekunden seit 1970. */
data class InstallTimes(val firstInstallTime: Long, val lastUpdateTime: Long)

/**
 * Die Naht zu `PackageInfo`: Tests ersetzen sie (Hilt-Modul `OnboardingModule`), die Entscheidung selbst ([shouldShowWelcome]) bleibt rein. `null` = nicht lesbar; dann gilt
 * "kein Willkommensbildschirm von selbst" (er darf nie wegen eines Lesefehlers erscheinen).
 */
interface InstallInfo {
    fun times(): InstallTimes?
}

class AndroidInstallInfo @Inject constructor(@ApplicationContext private val context: Context) : InstallInfo {
    override fun times(): InstallTimes? = try {
        val packageManager = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getPackageInfo(context.packageName, 0)
        }
        InstallTimes(info.firstInstallTime, info.lastUpdateTime)
    } catch (_: PackageManager.NameNotFoundException) {
        null
    } catch (_: RuntimeException) {
        null
    }
}

/**
 * Entscheidet vor der ersten Komposition, ob die App mit dem Willkommensbildschirm beginnt (ein synchroner Startwert wie das Farbschema, `seedBlocking`: so blitzt das Dashboard nicht
 * kurz auf). Kommt kein Wert (haengende Platte, Fehler), gilt der Bildschirm als erledigt — lieber keine Einfuehrung als eine, die jedem Start im Weg steht.
 */
fun welcomeAtStart(onboardingDone: Flow<Boolean>, installInfo: InstallInfo): Boolean {
    val times = installInfo.times() ?: return false
    val done = seedBlocking(default = true, source = onboardingDone)
    return shouldShowWelcome(done, times.firstInstallTime, times.lastUpdateTime)
}
