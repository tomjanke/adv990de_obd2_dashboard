package de.adv990de.obd2.logbook

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Grenzen des Wartungsintervalls einer Art in ganzen Kilometern: von 50 (kurze Pflegeintervalle wie die Kette) bis 100 000. */
object MaintenanceIntervalLimits {
    const val MIN_KM = 50
    const val MAX_KM = 100_000

    /** Das Zeitintervall in ganzen Monaten: von 1 (Wiederholungen wie die Kettenpflege) bis 120 (zehn Jahre). */
    const val MIN_MONTHS = 1
    const val MAX_MONTHS = 120
}

/** Das Ergebnis der Eingabe des Intervalls: leer loescht es, sonst eine ganze Zahl in [MaintenanceIntervalLimits]. */
sealed interface MaintenanceIntervalInput {
    data object Cleared : MaintenanceIntervalInput
    data class Valid(val km: Int) : MaintenanceIntervalInput
    data object Invalid : MaintenanceIntervalInput
}

/** Hoechstens so viele Stellen hat die Eingabe ([MaintenanceIntervalLimits.MAX_KM] = 100000). */
private const val MAX_INPUT_DIGITS = 6

/** Hoechstens so viele Stellen hat die Eingabe der Monate ([MaintenanceIntervalLimits.MAX_MONTHS] = 120). */
private const val MAX_MONTHS_INPUT_DIGITS = 3

/**
 * Liest die Eingabe des Intervalls: nur ASCII-Ziffern, hoechstens sechs Stellen (keine Dezimalzahl, kein Vorzeichen, keine Einheit); fuehrende Nullen zaehlen als Stellen. Leer
 * (oder nur Leerzeichen) loescht das Intervall. Rein, JVM-getestet.
 */
fun parseMaintenanceInterval(raw: String): MaintenanceIntervalInput {
    val text = raw.trim()
    if (text.isEmpty()) return MaintenanceIntervalInput.Cleared
    if (text.length > MAX_INPUT_DIGITS || !text.all { it in '0'..'9' }) return MaintenanceIntervalInput.Invalid
    val km = text.toInt()
    return if (km in MaintenanceIntervalLimits.MIN_KM..MaintenanceIntervalLimits.MAX_KM) MaintenanceIntervalInput.Valid(km) else MaintenanceIntervalInput.Invalid
}

/**
 * Liest die Eingabe des Zeitintervalls in **Monaten**: wie [parseMaintenanceInterval] nur ASCII-Ziffern (hoechstens drei Stellen), leer loescht. [MaintenanceIntervalInput.Valid.km] traegt hier die
 * Monate (1 bis 120, [MaintenanceIntervalLimits.MIN_MONTHS]/[MaintenanceIntervalLimits.MAX_MONTHS]); der Feldname bleibt, damit beide Eingaben denselben Typ teilen. Rein, JVM-getestet.
 */
fun parseMaintenanceMonths(raw: String): MaintenanceIntervalInput {
    val text = raw.trim()
    if (text.isEmpty()) return MaintenanceIntervalInput.Cleared
    if (text.length > MAX_MONTHS_INPUT_DIGITS || !text.all { it in '0'..'9' }) return MaintenanceIntervalInput.Invalid
    val months = text.toInt()
    return if (months in MaintenanceIntervalLimits.MIN_MONTHS..MaintenanceIntervalLimits.MAX_MONTHS) MaintenanceIntervalInput.Valid(months) else MaintenanceIntervalInput.Invalid
}

/** Wie nah die Faelligkeit ist: [Ok], kurz davor ([Soon], im letzten Zehntel des Intervalls) oder erreicht und ueberschritten ([Overdue]). */
enum class DueState { Ok, Soon, Overdue }

/**
 * Die Faelligkeit einer Wartungsart: [NotSet] = der Nutzer hat kein Intervall festgelegt (es gibt keinen vorbelegten Wert), [NoBaseline] = Intervall festgelegt, aber kein Eintrag der Art
 * (oder kein Stand), von dem aus gezaehlt werden koennte, [Planned] = Rest bis zur Faelligkeit in km ([Planned.remainingKm] ist 0 oder negativ, sobald sie erreicht ist).
 */
sealed interface MaintenanceDue {
    data object NotSet : MaintenanceDue
    data object NoBaseline : MaintenanceDue
    data class Planned(val remainingKm: Int, val state: DueState) : MaintenanceDue
}

/**
 * Rechnet die Faelligkeit von [item] mit dem Intervall [intervalKm] (`null` oder 0 = nicht festgelegt) und dem aktuellen Stand [currentKm]: Rest = Stand des letzten Eintrags + Intervall −
 * [currentKm]. **Bald** ist der Rest im letzten Zehntel des Intervalls (mindestens 1 km), **ueberfaellig** ab 0 km Rest. Die Aufteilung "bald" ist eine Darstellung, kein Wert des Nutzers.
 */
fun maintenanceDue(item: MaintenanceItem, intervalKm: Int?, currentKm: Int?): MaintenanceDue {
    if (intervalKm == null || intervalKm <= 0) return MaintenanceDue.NotSet
    val last = item.last
    if (last == null || currentKm == null) return MaintenanceDue.NoBaseline
    val remaining = last.odometerKm + intervalKm - currentKm
    val state = when {
        remaining <= 0 -> DueState.Overdue
        remaining <= maxOf(1, intervalKm / 10) -> DueState.Soon
        else -> DueState.Ok
    }
    return MaintenanceDue.Planned(remaining, state)
}

/**
 * Die Faelligkeit einer Wartungsart **nach Zeit**, parallel zu [MaintenanceDue]: [NotSet] = kein Zeitintervall festgelegt, [NoBaseline] = Intervall festgelegt, aber kein Eintrag der Art,
 * [Planned] = Faelligkeitsdatum [Planned.dueDate] und Rest in Tagen ([Planned.remainingDays] ist 0 oder negativ, sobald sie erreicht ist).
 */
sealed interface TimeDue {
    data object NotSet : TimeDue
    data object NoBaseline : TimeDue
    data class Planned(val dueDate: LocalDate, val remainingDays: Int, val state: DueState) : TimeDue
}

/** Untergrenze der Stufe "bald" in Tagen: auch ein kurzes Intervall (ein Monat) warnt eine Woche vorher. */
private const val SOON_MIN_DAYS = 7L

/**
 * Rechnet die Faelligkeit nach Zeit: Datum = [MaintenanceItem.lastDate] plus [intervalMonths] Monate (`LocalDate.plusMonths` kuerzt Monatsenden: 31.01. + 1 Monat = 28./29.02.), Rest = Tage von
 * [today] bis dahin. **Ueberfaellig** ab Rest 0, **bald** im letzten Zehntel des Intervalls in Tagen (mindestens sieben Tage — eine Darstellungswahl, kein Wert des Nutzers). Steht die Uhr vor dem
 * letzten Eintrag, ist der Rest groesser als das Intervall (Stufe [DueState.Ok]); es gibt keinen Schutz gegen eine falsch gestellte Uhr. `null` oder 0 Monate = nicht festgelegt. Rein, JVM-getestet.
 */
fun timeDue(item: MaintenanceItem, intervalMonths: Int?, today: LocalDate): TimeDue {
    if (intervalMonths == null || intervalMonths <= 0) return TimeDue.NotSet
    val lastDate = item.lastDate ?: return TimeDue.NoBaseline
    val dueDate = lastDate.plusMonths(intervalMonths.toLong())
    val totalDays = ChronoUnit.DAYS.between(lastDate, dueDate)
    val remaining = ChronoUnit.DAYS.between(today, dueDate).toInt()
    val state = when {
        remaining <= 0 -> DueState.Overdue
        remaining <= maxOf(SOON_MIN_DAYS, totalDays / 10) -> DueState.Soon
        else -> DueState.Ok
    }
    return TimeDue.Planned(dueDate, remaining, state)
}

/**
 * Eine Zeile der Uebersicht: die Wartungsart mit ihrem Stand, das Intervall des Nutzers (`null` = nicht festgelegt), die Faelligkeit und [kmSince] — die Kilometer seit dem letzten Eintrag gegen
 * den **geschaetzten** Stand (`null` ohne Eintrag oder Stand). Dazu das Zeitintervall in Monaten [intervalMonths] und die Faelligkeit nach Zeit [timeDue] ([TimeDue.NotSet] ohne Intervall oder
 * ohne Datum fuer "heute").
 */
data class MaintenanceRow(
    val item: MaintenanceItem,
    val intervalKm: Int?,
    val due: MaintenanceDue,
    val kmSince: Int?,
    val intervalMonths: Int? = null,
    val timeDue: TimeDue = TimeDue.NotSet,
)

/**
 * Die Gesamtstufe einer Zeile: die schlechtere der beiden Faelligkeiten (Kilometer und Zeit, `Ok` < `Soon` < `Overdue`); eine Regel, die nicht [MaintenanceDue.Planned] bzw. [TimeDue.Planned]
 * ist (nicht festgelegt, kein Bezugseintrag), zaehlt nicht. `null`, wenn keine von beiden geplant ist.
 */
fun overallState(row: MaintenanceRow): DueState? {
    val km = (row.due as? MaintenanceDue.Planned)?.state
    val time = (row.timeDue as? TimeDue.Planned)?.state
    return listOfNotNull(km, time).maxOrNull()
}

/**
 * Die Zeilen der Uebersicht: je [items] das Intervall aus [intervals] und die Faelligkeit, gerechnet gegen den **geschaetzten** Stand [estimatedKm] (letzter Logbuch-Stand plus GPS-Kilometer, s.
 * [estimateKm]); ohne Schaetzung oder bei einem niedrigeren Wert gilt der Logbuch-Stand des Eintrags. [monthsIntervals] sind die Zeitintervalle je Art; die Faelligkeit nach Zeit
 * ([MaintenanceRow.timeDue]) wird nur mit einem Datum fuer [today] gerechnet, sonst ist sie [TimeDue.NotSet] ("heute" kommt vom Aufrufer, nie von der Uhr in der Rechnung).
 */
fun maintenanceRows(
    items: List<MaintenanceItem>,
    intervals: Map<LogType, Int>,
    estimatedKm: Int?,
    monthsIntervals: Map<LogType, Int> = emptyMap(),
    today: LocalDate? = null,
): List<MaintenanceRow> =
    items.map { item ->
        val current = listOfNotNull(item.currentKm, estimatedKm).maxOrNull()
        val interval = intervals[item.type]
        val months = monthsIntervals[item.type]
        MaintenanceRow(
            item = item,
            intervalKm = interval,
            due = maintenanceDue(item, interval, current),
            kmSince = item.last?.let { last -> current?.let { it - last.odometerKm } },
            intervalMonths = months,
            timeDue = if (today != null) timeDue(item, months, today) else TimeDue.NotSet,
        )
    }
