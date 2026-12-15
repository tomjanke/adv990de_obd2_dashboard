package de.adv990de.obd2.report

import android.os.Build
import de.adv990de.obd2.BuildConfig
import java.time.Instant
import javax.inject.Inject

/**
 * Woher der Kopf des Berichts seine Angaben nimmt (App-Version, Android-Stufe, Telefonmodell, Zeitpunkt). Eine Naht, damit das ViewModel ohne Android testbar
 * ist; die Hilt-Bindung steht in `di/ReportModule` (eigenes Modul, damit sie auch in den Instrumentation-Tests gilt, wo `TestAppModule` `AppModule` ersetzt).
 */
fun interface ReportContextProvider {
    fun header(): ReportHeader
}

/** Hersteller und Modell als ein Name; beginnt das Modell schon mit dem Hersteller ("samsung SM-S911B" ist selten, "HUAWEI HUAWEI ..." kommt vor), steht der Hersteller nicht doppelt da. */
internal fun phoneName(manufacturer: String, model: String): String {
    val maker = manufacturer.trim()
    val name = model.trim()
    return when {
        name.isEmpty() -> maker.ifEmpty { "unknown" }
        maker.isEmpty() || name.startsWith(maker, ignoreCase = true) -> name
        else -> "$maker $name"
    }
}

/** Die Angaben dieses Telefons: nur Modellname und Android-Stufe, nie eine Kennung (keine Seriennummer, keine Android-ID). */
class AndroidReportContextProvider @Inject constructor() : ReportContextProvider {
    override fun header(): ReportHeader = ReportHeader(
        appVersion = BuildConfig.VERSION_NAME,
        androidApi = Build.VERSION.SDK_INT,
        phone = phoneName(Build.MANUFACTURER, Build.MODEL),
        createdAtUtc = Instant.now(),
    )
}
