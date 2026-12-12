package de.adv990de.obd2.ui.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import de.adv990de.obd2.R
import de.adv990de.obd2.fuel.FuelGaugeState
import de.adv990de.obd2.ui.components.AppHorizontalDivider
import de.adv990de.obd2.ui.components.AppVerticalDivider
import de.adv990de.obd2.ui.components.FuelGauge
import de.adv990de.obd2.ui.components.LiveValueText
import de.adv990de.obd2.ui.components.SEGMENT_GAP
import de.adv990de.obd2.ui.components.segmentWidthPx
import de.adv990de.obd2.ui.theme.AppTypography
import de.adv990de.obd2.ui.theme.GearIndicatorStyle
import de.adv990de.obd2.ui.theme.StatusColors
import de.adv990de.obd2.ui.theme.amberColorScheme
import de.adv990de.obd2.ui.theme.blueColorScheme
import kotlinx.coroutines.delay
import kotlin.math.ceil

/** Oberes Ende der Drehzahl-Skala; entspricht der maxValue-Angabe des RPM-PID. */
private const val RPM_BAR_MAX = 10_000f

/** Eine Stufe der Segmentanzeige. 200 rpm ergeben 50 Segmente ueber die volle Breite. */
private const val RPM_SEGMENT = 200f

/** Test-only selectors: der Gangkasten und die Linie mit Oel (und Tank) unter dem Band. */
internal const val GEAR_BOX_TEST_TAG = "gear_box"
internal const val GAUGE_LINE_TEST_TAG = "gauge_line"

// ── Masse des Kopfes (Phase 5, Entwurf „Eine Linie“; Spec 2026-12-12-dashboard-phase5-design.md) ──

/** Hoehe des Kopfes mit der 1-dp-Haarlinie unten: 87 dp Inhalt + 1 dp. */
internal val HEADER_HEIGHT = 88.dp
internal val HEADER_TOP_PADDING = 8.dp
internal val HEADER_BOTTOM_PADDING = 11.dp
/** Das Drehzahlband (y 8 bis 48). */
internal val RPM_BAND_HEIGHT = 40.dp
internal val BAND_TO_LINE_GAP = 12.dp
/** Die Linie mit Oel (und Tank) unter dem Band (y 60 bis 76): 16 dp hohe Balken. */
internal val GAUGE_LINE_HEIGHT = 16.dp
internal val GEAR_BOX_WIDTH = 40.dp
/** Vom Oberrand des Bandes bis zur Unterkante der Linie: 40 + 12 + 16. */
internal val GEAR_BOX_HEIGHT = 68.dp
/** Linker Rand der Linie: die Oelkanne beginnt 11 dp vom Rand, ihre Zeichnung 1 dp weiter (sichtbare Kante bei 12 dp). */
internal val LINE_START_PADDING = 11.dp
/** Luecke zwischen der Oel- und der Tank-Haelfte der Linie. */
internal val LINE_HALVES_GAP = 28.dp

/** Wie weit die Beruehrflaeche der Tankanzeige ueber die Oberkante der Linie (y 60) reicht: quer bis y 50 (rund 390 × 37 dp), hoch bis y 56 direkt unter den Statuszellen (rund 177 × 31 dp). Unten reicht sie bis zur Haarlinie ([HEADER_BOTTOM_PADDING]). */
internal val FUEL_TOUCH_TOP_LANDSCAPE = 10.dp
internal val FUEL_TOUCH_TOP_PORTRAIT = 4.dp

/**
 * Die rechten Raender der Teile des Kopfes (Abstand zum rechten Rand): alles haengt am rechten Rand, die Breite des Bandes ergibt sich daraus. **Querformat (997 dp):** Statuszellen 21 dp vom Rand (ausserhalb der
 * Display-Rundung), Gangkasten 133 dp (= 21 + 112), Band und Linie enden 181 dp (= 133 + 40 + 8) vom Rand. **Hochformat (448 dp):** Gangkasten 8 dp vom Rand, die Zellen direkt links davon (48 dp), das Band endet 176 dp
 * (= 48 + 112 + 16) vom Rand, die Linie 56 dp (= 8 + 40 + 8), also unter den Zellen. [cellsTop]: Oberkante der Zellen (quer 12 dp, Symbolmitte y 40; hoch 0 dp, Symbolmitte y 28).
 */
internal data class HeaderInsets(val cellsEnd: Dp, val cellsTop: Dp, val gearEnd: Dp, val bandEnd: Dp, val lineEnd: Dp)

internal fun headerInsets(isLandscape: Boolean): HeaderInsets =
    if (isLandscape) HeaderInsets(cellsEnd = 21.dp, cellsTop = 12.dp, gearEnd = 133.dp, bandEnd = 181.dp, lineEnd = 181.dp)
    else HeaderInsets(cellsEnd = 48.dp, cellsTop = 0.dp, gearEnd = 8.dp, bandEnd = 176.dp, lineEnd = 56.dp)

@Composable
internal fun RpmBar(
    rpm: Float,
    threshold: Int,
    gear: Int?,
    modifier: Modifier = Modifier,
    /** Ohne Verbindung zeigt der Balken nur die Demo-Bewegung: kein Alarmrot, kein Blinken
     *  und keine Zahl, die eine Drehzahl vortaeuscht, die es nicht gibt. */
    isLive: Boolean = true,
    /** Ob der Balken ab der Schwelle rot faerbt und blinkt. Standard: wie [isLive]. Nur die Start-Animation setzt es ohne Verbindung auf `true`
     *  (Nutzerwunsch 2026-10-30, s. [rpmAlertsEnabled]); Beschreibung fuer TalkBack, Gang-Box und Oelstreifen haengen weiter allein an [isLive]. */
    alertsEnabled: Boolean = isLive,
    /** Ob die Drehzahl als Ziffern links im Balken steht (Nutzerwunsch 2026-11-01, s. [rpmDigitsEnabled]). Standard: wie [isLive]. `DashboardScreen` blendet sie waehrend der Start-Animation
     *  aus, auch bei bestehender Verbindung: der Balken zeigt dort eine Bewegung, keine Drehzahl. */
    digitsEnabled: Boolean = isLive,
    /** Simulierte Oel-Temperatur-Farbe (s. [OilTemperatureBarStrip]) — `null` zeigt die Leiste
     *  grau, genau wie `isLive = false`.
     *
     *  Steht bewusst hier, nach `isLive` und vor `trailingContent`, und nicht direkt nach `gear`:
     *  Ein Parameter mit Default zwischen `gear` und `modifier` machte `modifier` zum zweiten statt
     *  zum ersten optionalen Parameter und verletzte die Compose-Lint-Regel "Modifier parameter
     *  should be the first optional parameter" (bei der Einfuehrung gemessen: 31 statt 30
     *  Lint-Warnungen). `trailingContent` bleibt der letzte Parameter (Trailing-Lambda-Konvention).
     *  Alle Call-Sites nutzen benannte Argumente, die Position aendert fuer sie nichts. */
    oilBarColor: OilBarColor? = null,
    /** Restzeit bis der Streifen gruen wird (Timerphase als Farbwechsel, s. [oilBarGreenShare]); die volle Dauer = Timer laeuft nicht. */
    oilBarGreenInMillis: Long = OIL_BAR_GREEN_HOLD_MS,
    /** Fahrzeug steht und Motor laeuft: die Gang-Box zeigt ein gruenes "N" statt eines Gangs
     *  (s. [gearBoxContent] fuer die Praezedenz). Position wie [oilBarColor] aus Lint-Gruenden. */
    isNeutral: Boolean = false,
    /** Die Tankanzeige: die rechte Haelfte der Linie unter dem Band (s. [FuelGauge]); `null` = keine Reichweite hinterlegt, dann nimmt das Oel die ganze Linie. */
    fuel: FuelGaugeState? = null,
    /** Long-Press auf die Tankanzeige (Rueckfrage zum Zuruecksetzen stellt der Aufrufer). */
    onFuelResetRequested: () -> Unit = {},
    /** Quer- oder Hochformat: bestimmt, wo die Statuszellen stehen (s. [headerInsets]). Standard Querformat. */
    isLandscape: Boolean = true,
    /** Die Statuszellen (Track, dann Bluetooth), je 56 × 56 dp; sie stehen rechts im Kopf. */
    trailingContent: @Composable (() -> Unit)? = null
) {
    val blinkPeriodMs: Long = rpmBlinkPeriodMs(rpm, threshold, alertsEnabled)

    // rememberUpdatedState lets the coroutine read the latest period on each iteration
    // without restarting the effect — crucial during animated RPM sweeps where blinkPeriodMs
    // changes every frame and a key-based restart would prevent the delay from ever firing.
    val blinkPeriodRef = rememberUpdatedState(blinkPeriodMs)
    // Der Effekt haengt nur an "blinkt ueberhaupt?", nicht an der Periode: sie aendert sich bei der Demo-Bewegung in jedem Frame,
    // ein Neustart je Aenderung liesse das delay nie ablaufen. Ohne Blinken laeuft gar keine Schleife — vorher weckte ein
    // `delay(50)` die Coroutine dauerhaft mit 20 Hz, um `value = true` zu wiederholen (UID-22).
    val blinking = blinkPeriodMs > 0L
    val visible by produceState(initialValue = true, blinking) {
        value = true
        if (!blinking) return@produceState
        while (true) {
            val period = blinkPeriodRef.value
            // Die Periode kann zwischen Komposition und Coroutine auf 0 gefallen sein; der Schluessel startet den Effekt gleich neu.
            if (period <= 0L) return@produceState
            delay(period)
            value = !value
        }
    }

    val isAlert = alertsEnabled && threshold > 0 && rpm > threshold
    val litColor = if (isAlert) StatusColors.Critical else MaterialTheme.colorScheme.primary
    // Segmente oberhalb des Schwellwerts sind schon vor dem Erreichen als Grenzbereich
    // erkennbar — wie die Schaltblitz-Skala eines Cockpit-Drehzahlmessers.
    val redlineColor = StatusColors.Critical
    val idleColor = MaterialTheme.colorScheme.surfaceVariant
    val redlineFrom = if (alertsEnabled && threshold > 0) threshold.toFloat() else Float.MAX_VALUE
    // Die Ziffern links im Balken (Fenster, s. RpmDigits.kt): kein Text, kein Fenster.
    val digitsText = rpmDigitsText(rpm, digitsEnabled)
    val textMeasurer = rememberTextMeasurer()
    val digitsStyle = rpmDigitsTextStyle(MaterialTheme.typography)
    val digitsPlateColor = MaterialTheme.colorScheme.background
    val digitsTextColor = MaterialTheme.colorScheme.onSurface

    val insets = headerInsets(isLandscape)
    val rpmDescription = if (isLive) {
        stringResource(R.string.dashboard_rpm_bar_desc, rpmForSpeech(rpm))
    } else {
        stringResource(R.string.dashboard_rpm_bar_unavailable_desc)
    }
    val gearBox = gearBoxContent(gear, isNeutral, isLive)
    val gearDescription = when (gearBox) {
        GearBoxContent.Neutral -> stringResource(R.string.dashboard_gear_neutral_desc)
        is GearBoxContent.Engaged -> stringResource(R.string.dashboard_gear_desc, gearBox.gear)
        GearBoxContent.Unknown -> stringResource(R.string.dashboard_gear_unknown_desc)
    }

    // Der Kopf (Phase 5, Entwurf „Eine Linie“): eine Box, deren Teile **rechts verankert** sind ([headerInsets]) — die absoluten Masse der Spec gelten nur fuer 997 dp quer und 448 dp hoch, auf anderen
    // Breiten waechst das Band mit. Unten eine 1-dp-Haarlinie in `outline`.
    Column(modifier = modifier.fillMaxWidth().height(HEADER_HEIGHT)) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().height(HEADER_HEIGHT - 1.dp)) {
            // Die Linie: von x 11 bis zum rechten Rand der Linie; mit Tankanzeige zwei gleich breite Haelften mit 28 dp Luecke, sonst nimmt das Oel die ganze Linie.
            val lineWidth = maxWidth - LINE_START_PADDING - insets.lineEnd
            val halfWidth = if (fuel != null) (lineWidth - LINE_HALVES_GAP) / 2 else lineWidth
            val lineTop = HEADER_TOP_PADDING + RPM_BAND_HEIGHT + BAND_TO_LINE_GAP
            // Das Band: 50 Segmente à 200 rpm, buendig am linken Rand (Nutzerwunsch 2026-10-15), 40 dp hoch ab y 8. Der Segmentbalken war ein nacktes Canvas — fuer TalkBack unsichtbar (UID-13); die Beschreibung nennt
            // die Drehzahl auf 100 gerundet, damit der Screenreader bei der 20-Hz-Demo-Bewegung nicht bei jedem Schritt spricht; ohne Verbindung gibt es keine Drehzahl, die man ansagen koennte.
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(top = HEADER_TOP_PADDING, end = insets.bandEnd)
                    .height(RPM_BAND_HEIGHT)
                    .semantics { contentDescription = rpmDescription },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surface)
                )
                // Segmentanzeige statt durchgehendem Balken: 50 Stufen à 200 rpm. Die Skala bleibt
                // auch bei 0 rpm sichtbar, sodass der Fahrer die Position der Drehzahl im Band
                // ablesen kann, ohne die Zahl zu lesen.
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val count = (RPM_BAR_MAX / RPM_SEGMENT).toInt()
                    val gap = SEGMENT_GAP.toPx()
                    val segmentWidth = segmentWidthPx(size.width, gap, count)
                    val lit = if (visible) {
                        ceil(rpm / RPM_SEGMENT).toInt().coerceIn(0, count)
                    } else 0
                    for (i in 0 until count) {
                        val color = rpmSegmentColor(
                            segmentIndex = i,
                            litSegments = lit,
                            segmentStartRpm = i * RPM_SEGMENT,
                            redlineFromRpm = redlineFrom,
                            litColor = litColor,
                            redlineColor = redlineColor,
                            idleColor = idleColor,
                        )
                        drawRect(
                            color = color,
                            topLeft = Offset(i * (segmentWidth + gap), 0f),
                            size = Size(segmentWidth, size.height),
                        )
                    }
                    // Zuletzt gezeichnet: das Fenster liegt ueber den ersten Segmenten und bleibt auch in der dunklen Phase des Blinkens stehen.
                    if (digitsText != null) {
                        drawRpmDigits(textMeasurer, digitsText, digitsStyle, digitsPlateColor, digitsTextColor)
                    }
                }
            }
            // Die eine Linie unter dem Band (y 60 bis 76, 16 dp hohe Balken): links die Oelkanne vor dem Streifen (die Zeichnung beginnt 1 dp im Kasten: sichtbare Kante bei 12 dp), rechts die
            // Tankanzeige (unten). Das Symbol ist neutral (onSurfaceVariant), nur der Streifen traegt die Farbe. Der Wrapper mit dem Test-Tag ist die ganze Linie.
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(start = LINE_START_PADDING, end = insets.lineEnd, top = lineTop)
                    .height(GAUGE_LINE_HEIGHT)
                    .testTag(GAUGE_LINE_TEST_TAG),
            ) {
                Row(modifier = Modifier.align(Alignment.CenterStart).width(halfWidth), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.ic_oil_can),
                        contentDescription = null,
                        modifier = Modifier.height(OIL_ICON_HEIGHT).testTag(OIL_BAR_ICON_TEST_TAG),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.width(OIL_ICON_GAP))
                    OilTemperatureBarStrip(
                        color = oilBarColor,
                        isLive = isLive,
                        greenInMillis = oilBarGreenInMillis,
                        modifier = Modifier.weight(1f).height(OIL_BAR_HEIGHT).testTag(OIL_BAR_STRIP_TEST_TAG),
                    )
                }
                if (fuel != null) {
                    // Die Trennlinie in der Luecke der Haelften: 1 dp, 20 dp hoch (2 dp ueber und unter der Linie), `outline`.
                    AppVerticalDivider(Modifier.align(Alignment.Center).requiredHeight(20.dp))
                }
            }
            // Die Tankanzeige: rechte Haelfte der Linie. Ihre Beruehrflaeche reicht von der Oberkante der Zone (quer y 50, hoch y 56 — direkt unter den Statuszellen) bis zur Haarlinie unten.
            if (fuel != null) {
                val touchTop = if (isLandscape) FUEL_TOUCH_TOP_LANDSCAPE else FUEL_TOUCH_TOP_PORTRAIT
                FuelGauge(
                    state = fuel,
                    onResetRequested = onFuelResetRequested,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = LINE_START_PADDING + halfWidth + LINE_HALVES_GAP, top = lineTop - touchTop)
                        .width(halfWidth),
                    touchTopExtension = touchTop,
                    touchBottomExtension = HEADER_BOTTOM_PADDING,
                )
            }
            // Der Gangkasten: 40 × 68 dp ab y 8 (vom Oberrand des Bandes bis zur Unterkante der Linie), 1 dp Rahmen in `outline`.
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = insets.gearEnd, top = HEADER_TOP_PADDING)
                    .size(GEAR_BOX_WIDTH, GEAR_BOX_HEIGHT)
                    .border(1.dp, MaterialTheme.colorScheme.outline)
                    .testTag(GEAR_BOX_TEST_TAG)
                    .semantics { contentDescription = gearDescription },
                contentAlignment = Alignment.Center,
            ) {
                // Diese Ziffer lebt in einer fest dimensionierten Box (s. GearIndicatorStyle-KDoc)
                // — mit dem System-Schriftskalierungsfaktor mitzuwachsen wuerde sie darin abschneiden.
                // fontScale hier lokal auf 1f zu fixieren betrifft nur diese eine Ziffer, nicht den Rest
                // der App; der contentDescription oben bleibt unveraendert lesbar (TalkBack liest Text,
                // nicht Pixelgroesse).
                val fixedScaleDensity = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(fixedScaleDensity.density, fontScale = 1f)) {
                    LiveValueText(
                        value = when (gearBox) {
                            GearBoxContent.Neutral -> stringResource(R.string.dashboard_gear_neutral_symbol)
                            is GearBoxContent.Engaged -> gearBox.gear.toString()
                            GearBoxContent.Unknown -> "–"
                        },
                        style = GearIndicatorStyle,
                        color = gearBoxColor(
                            gearBox,
                            engagedColor = MaterialTheme.colorScheme.primary,
                            unknownColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        textAlign = TextAlign.Center,
                    )
                }
            }
            // Die Statuszellen (Track, dann Bluetooth, je 56 × 56 dp): quer rechts neben dem Gangkasten, hochkant links davon.
            Row(modifier = Modifier.align(Alignment.TopEnd).padding(end = insets.cellsEnd, top = insets.cellsTop)) {
                trailingContent?.invoke()
            }
        }
        AppHorizontalDivider()
    }
}

@Preview(name = "RpmBar · gear locked (blue)", showBackground = true)
@Composable
private fun PreviewRpmBarGearLocked() {
    MaterialTheme(colorScheme = blueColorScheme, typography = AppTypography) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RpmBar(rpm = 4500f, threshold = 7000, gear = 3, oilBarColor = OilBarColor.Green, modifier = Modifier.fillMaxWidth())
                RpmBar(rpm = 4500f, threshold = 7000, gear = null, oilBarColor = OilBarColor.Yellow, modifier = Modifier.fillMaxWidth())
                // Timerphase: 40 % der zehn Minuten sind verstrichen, die ersten 40 % des gelben Streifens sind gruen.
                RpmBar(rpm = 4500f, threshold = 7000, gear = 3, oilBarColor = OilBarColor.Yellow, oilBarGreenInMillis = OIL_BAR_GREEN_HOLD_MS * 6 / 10, modifier = Modifier.fillMaxWidth())
                RpmBar(rpm = 1100f, threshold = 7000, gear = null, isNeutral = true, oilBarColor = OilBarColor.Green, modifier = Modifier.fillMaxWidth())
                RpmBar(rpm = 0f, threshold = 7000, gear = null, oilBarColor = OilBarColor.Red, isLive = false, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Preview(name = "RpmBar · gear locked (amber)", showBackground = true)
@Composable
private fun PreviewRpmBarGearLockedAmber() {
    MaterialTheme(colorScheme = amberColorScheme, typography = AppTypography) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RpmBar(rpm = 6200f, threshold = 7000, gear = 5, oilBarColor = OilBarColor.Yellow, modifier = Modifier.fillMaxWidth())
                RpmBar(rpm = 1100f, threshold = 7000, gear = null, isNeutral = true, oilBarColor = OilBarColor.Green, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Preview(name = "RpmBar · neutral (default light)", showBackground = true)
@Composable
private fun PreviewRpmBarNeutralDefaultLight() {
    MaterialTheme(colorScheme = lightColorScheme(), typography = AppTypography) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.padding(16.dp)) {
                RpmBar(rpm = 1100f, threshold = 7000, gear = null, isNeutral = true, oilBarColor = OilBarColor.Green, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
