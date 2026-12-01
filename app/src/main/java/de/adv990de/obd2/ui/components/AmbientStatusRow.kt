package de.adv990de.obd2.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import de.adv990de.obd2.R
import de.adv990de.obd2.map.StreetName
import de.adv990de.obd2.track.FollowStatus
import de.adv990de.obd2.track.streetStatusLabel
import de.adv990de.obd2.track.formatFollowDistance
import de.adv990de.obd2.ui.theme.StatusColors
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.ui.theme.AppTypography
import de.adv990de.obd2.ui.theme.amberColorScheme
import de.adv990de.obd2.ui.theme.asLiveValue
import de.adv990de.obd2.ui.theme.blueColorScheme
import kotlinx.coroutines.delay

/**
 * Ersetzt `BottomNav`s `NavigationBar` genau dann, wenn sie waehrend der Fahrt ausgeblendet wird
 * (`DriveStateViewModel.isNavHidden` — Fahrzeug bewegt sich UND `hideNavOnDrive`-Einstellung an).
 * Erscheint auf jedem Screen, nicht nur dem Dashboard, weil `BottomNav` in der einen app-weiten
 * `Scaffold` sitzt (s. `AppNavHost.kt`) — User-bestaetigte Design-Entscheidung, kein Uebersehen.
 *
 * Datum/Uhrzeit links, Aussentemperatur rechts, **in der Mitte beim Nachfahren die Statuszeile** ([FollowStatus]: „Auf dem Track · 12,4 km“, „Abseits · 85 m“; nur in einer breiten Zeile, ab
 * [FOLLOW_STATUS_MIN_ROW_WIDTH], im Hochformat entfaellt sie) (Temperatur nur wenn vorhanden — `WeatherRepository` liefert
 * `null` statt zu werfen, s. dessen KDoc). Die Temperatur folgt der Einstellung "Imperiale
 * Einheiten" ([useImperial] -> °F) ueber dieselbe `convertUnit`-Konvention wie `SensorCard`
 * (s. [formatOutsideTemperature]). Aufbau exakt wie die `NavigationBar`, die diese Row ersetzt
 * (s. `BottomNav.kt`): `HorizontalDivider` darueber, 64dp hohe `surface`-Flaeche (die NavigationBar
 * setzt `surface` dort ausdruecklich), `navigationBarsPadding()` VOR der Hoehe und damit ausserhalb
 * der Flaeche — der System-Inset-Streifen darunter zeigt bei beiden denselben Scaffold-Hintergrund.
 * So erzeugt der `AnimatedContent`-Wechsel weder einen Sprung in Hoehe/Inset-Handling noch einen
 * Farbwechsel.
 *
 * Farbe bewusst `onSurfaceVariant` fuer beide Werte statt `LiveValueText`s Default `primary`: diese
 * Zeile ersetzt Chrome (die Navigationsleiste) und ist keine dashboard-kritische Live-Ablesung wie
 * RPM/Kuehlmitteltemperatur in einer Kachel — per CLAUDE.md-Farbtabelle ist das hier "Sekundär"-
 * Information, nicht der "Primärer Live-Wert"-Akzent. (Matches, wie jede andere Produktions-Callsite
 * von `LiveValueText` in diesem Projekt bereits `color` explizit setzt statt den Default zu erben.)
 *
 * **Korrektur (2026-09-28, Feldbericht nach Release v1.17.0):** Schriftgroesse war urspruenglich
 * `labelSmall.asLiveValue()` (~13sp effektiv) — die kleinste Textrolle im ganzen Typografie-System,
 * mit der Begruendung "sekundaer, kein Live-Wert". Das widersprach in der Praxis Design-Prinzip 1
 * (Glanceability, 0,5s-Blick): unlesbar waehrend der Fahrt, unabhaengig von der Sekundaer/Primaer-
 * Einstufung. Jetzt `titleLarge.asLiveValue()` (~26sp effektiv) — deutlich groesser, aber weiterhin
 * klar kleiner als `ValueTileStyle` (~53sp) der echten Sensor-Kacheln, da diese Zeile Ambient-Info
 * bleibt, kein primaerer Messwert.
 */
/** Test-Tag des Textes der Nachfahren-Statuszeile in der Mitte. */
const val FOLLOW_STATUS_TEST_TAG = "ambient_follow_status"

/**
 * Ab dieser Breite der Zeile steht die Nachfahren-Statuszeile in der Mitte. Datum und Temperatur brauchen zusammen rund 350 dp (Plex Mono 26 sp), der laengste Text („Auf dem Track · 12,4 km“)
 * rund 360 dp: im Hochformat (448 dp) bleiben nur rund 62 dp frei, im Querformat (rund 1000 dp) reicht es. **Im Hochformat entfaellt die Anzeige** (Entscheidung nach Rueckfrage).
 */
val FOLLOW_STATUS_MIN_ROW_WIDTH: Dp = 720.dp

@Composable
fun AmbientStatusRow(outsideTempC: Float?, useImperial: Boolean, followStatus: FollowStatus? = null, followStreet: StreetName? = null) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        // Tick genau auf den Minutenwechsel (die Anzeige hat keine Sekunden) statt in festem
        // Abstand ab dem Einblenden — sonst sprang die Minute bis zu einem Intervall zu spaet um.
        // Jede Runde rechnet neu von der aktuellen Uhrzeit aus, gleicht also verspaetete Ticks
        // und Uhr-Umstellungen von selbst aus.
        //
        // Bekannte, geringfuegige Grenze (gleiche Ursache wie WeatherViewModels 30-Minuten-
        // Haltefenster vor dessen elapsedRealtime-Fix, s. dortiges KDoc auf
        // `elapsedRealtimeSource` — kleinere Auswirkung hier): `delay()` plant intern gegen eine
        // schlafpausierende Uhr (unter der Haube z. B. Handler.postDelayed -> SystemClock.
        // uptimeMillis()), nicht gegen elapsedRealtime. Nach einem Tiefschlaf kann die Anzeige
        // daher bis zu einem Taktintervall (~60 s) hinter der echten Uhrzeit zurueckbleiben, bis
        // der naechste Tick nachholt — nie eine FALSCHE Zeit, nur kurzzeitig eine veraltete, die
        // sich beim naechsten Tick von selbst korrigiert. Bewusst NICHT mit demselben
        // elapsedRealtimeNanos()-Ansatz behoben: anders als bei WeatherViewModel (ein injizierbarer
        // TimeSource-Parameter fuer eine reine Dauer-Berechnung) steckt das Problem hier in
        // `delay()`s eigenem Scheduling-Primitiv selbst — eine andere Uhr fuer die Wartezeit-
        // Berechnung aendert nichts daran, wie `delay()` intern wartet. Ein echter Fix (z. B.
        // AlarmManager statt delay()) waere fuer diesen kleinen, selbstheilenden Effekt
        // unverhaeltnismaessig.
        while (true) {
            delay(millisUntilNextMinute(System.currentTimeMillis()))
            nowMillis = System.currentTimeMillis()
        }
    }
    // NOT Locale.getDefault(): that reads a non-observable global (Compose lint "NonObservableLocale")
    // and would not recompose if the user changes the system locale without restarting the app.
    val locale = LocalLocale.current.platformLocale

    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider()
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(64.dp),
            shape = RectangleShape,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val showFollowStatus = followStatus != null && maxWidth >= FOLLOW_STATUS_MIN_ROW_WIDTH
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LiveValueText(
                        value = formatDashboardHeader(nowMillis, locale),
                        style = MaterialTheme.typography.titleLarge.asLiveValue(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (showFollowStatus && followStatus != null) {
                        // Die Mitte nimmt den Rest der Zeile; ein zu langer Text endet mit Auslassung, statt Datum oder Temperatur zu verdraengen.
                        BoxWithConstraints(Modifier.weight(1f).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                            val style = MaterialTheme.typography.titleLarge.asLiveValue()
                            val measurer = rememberTextMeasurer()
                            val available = constraints.maxWidth
                            // Auf dem Track steht der Name der Strasse statt „Auf dem Track“, aber nur, wenn „Name · Rest“ auf einer Zeile bleibt; sonst der bisherige Trackstatus.
                            val streetText = if (followStatus is FollowStatus.OnTrack) streetStatusLabel(followStreet)?.let { stringResource(R.string.follow_status_street, it, formatFollowDistance(followStatus.remainingM, locale)) } else null
                            val text = if (streetText != null && measurer.measure(streetText, style, maxLines = 1, softWrap = false).size.width <= available) streetText else followStatusText(followStatus, locale)
                            LiveValueText(
                                value = text,
                                modifier = Modifier.testTag(FOLLOW_STATUS_TEST_TAG),
                                style = MaterialTheme.typography.titleLarge.asLiveValue(),
                                color = followStatusColor(followStatus),
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    formatOutsideTemperature(outsideTempC, useImperial)?.let { temperature ->
                        LiveValueText(
                            value = temperature,
                            style = MaterialTheme.typography.titleLarge.asLiveValue(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** Der Text der Statuszeile in der Sprache des Geraetes. */
@Composable
internal fun followStatusText(status: FollowStatus, locale: Locale): String = when (status) {
    FollowStatus.NoLocation -> stringResource(R.string.follow_status_no_location)
    FollowStatus.Waiting -> stringResource(R.string.follow_status_waiting)
    FollowStatus.Arrived -> stringResource(R.string.follow_status_arrived)
    is FollowStatus.OnTrack -> stringResource(R.string.follow_status_on_track, formatFollowDistance(status.remainingM, locale))
    is FollowStatus.OffTrack -> stringResource(R.string.follow_status_off_track, formatFollowDistance(status.distanceM, locale))
}

/** Abseits in der Warnfarbe (Text, deshalb `warningOn`), alles andere wie Datum und Temperatur — die Farbe traegt nichts allein, der Text sagt es. */
@Composable
internal fun followStatusColor(status: FollowStatus): Color =
    if (status is FollowStatus.OffTrack) StatusColors.warningOn(MaterialTheme.colorScheme.surface) else MaterialTheme.colorScheme.onSurfaceVariant

// region — Previews

@Preview(name = "AmbientStatusRow · with temperature (blue)", showBackground = true)
@Composable
private fun PreviewAmbientStatusRowWithTemp() {
    MaterialTheme(colorScheme = blueColorScheme, typography = AppTypography) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AmbientStatusRow(outsideTempC = 18.4f, useImperial = false)
        }
    }
}

@Preview(name = "AmbientStatusRow · no temperature yet (blue)", showBackground = true)
@Composable
private fun PreviewAmbientStatusRowNoTemp() {
    MaterialTheme(colorScheme = blueColorScheme, typography = AppTypography) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AmbientStatusRow(outsideTempC = null, useImperial = false)
        }
    }
}

@Preview(name = "AmbientStatusRow · amber theme, imperial", showBackground = true)
@Composable
private fun PreviewAmbientStatusRowAmber() {
    MaterialTheme(colorScheme = amberColorScheme, typography = AppTypography) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AmbientStatusRow(outsideTempC = -3.2f, useImperial = true)
        }
    }
}

@Preview(name = "AmbientStatusRow · default light", showBackground = true)
@Composable
private fun PreviewAmbientStatusRowDefaultLight() {
    // Das Default-Farbschema bietet Hell/Dunkel/System (CLAUDE.md, Design-Prinzip 2) — die Zeile
    // erscheint dort also auch auf heller Flaeche.
    MaterialTheme(colorScheme = lightColorScheme(), typography = AppTypography) {
        Surface(color = MaterialTheme.colorScheme.background) {
            AmbientStatusRow(outsideTempC = 18.4f, useImperial = false)
        }
    }
}

// Die Statuszeile des Nachfahrens steht nur in einer breiten Zeile (Querformat); die Vorschauen erzwingen die Breite, weil die Testumgebung des Renderns die Fenstergroesse des Geraetes hat.

@Preview(name = "AmbientStatusRow · following, on the track (blue)", showBackground = true, widthDp = 900)
@Composable
private fun PreviewAmbientStatusRowOnTrack() {
    MaterialTheme(colorScheme = blueColorScheme, typography = AppTypography) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(Modifier.requiredWidth(900.dp)) {
                AmbientStatusRow(outsideTempC = 18.4f, useImperial = false, followStatus = FollowStatus.OnTrack(12_400.0))
            }
        }
    }
}

@Preview(name = "AmbientStatusRow · following, street name (amber)", showBackground = true, widthDp = 900)
@Composable
private fun PreviewAmbientStatusRowStreet() {
    MaterialTheme(colorScheme = amberColorScheme, typography = AppTypography) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(Modifier.requiredWidth(900.dp)) {
                AmbientStatusRow(outsideTempC = 18.4f, useImperial = false, followStatus = FollowStatus.OnTrack(12_400.0), followStreet = StreetName("Hanauer Landstraße", "B 8"))
            }
        }
    }
}

@Preview(name = "AmbientStatusRow · following, off the track (amber)", showBackground = true, widthDp = 900)
@Composable
private fun PreviewAmbientStatusRowOffTrack() {
    MaterialTheme(colorScheme = amberColorScheme, typography = AppTypography) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(Modifier.requiredWidth(900.dp)) {
                AmbientStatusRow(outsideTempC = 18.4f, useImperial = false, followStatus = FollowStatus.OffTrack(85.0))
            }
        }
    }
}

@Preview(name = "AmbientStatusRow · following, waiting for GPS (default light)", showBackground = true, widthDp = 900)
@Composable
private fun PreviewAmbientStatusRowFollowWaiting() {
    MaterialTheme(colorScheme = lightColorScheme(), typography = AppTypography) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(Modifier.requiredWidth(900.dp)) {
                AmbientStatusRow(outsideTempC = null, useImperial = false, followStatus = FollowStatus.Waiting)
            }
        }
    }
}

@Preview(name = "AmbientStatusRow · following, off the track (default light)", showBackground = true, widthDp = 900)
@Composable
private fun PreviewAmbientStatusRowOffTrackLight() {
    MaterialTheme(colorScheme = lightColorScheme(), typography = AppTypography) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(Modifier.requiredWidth(900.dp)) {
                AmbientStatusRow(outsideTempC = 18.4f, useImperial = false, followStatus = FollowStatus.OffTrack(185.0))
            }
        }
    }
}

// endregion
