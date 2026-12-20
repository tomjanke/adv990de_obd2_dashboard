package de.adv990de.obd2

import de.adv990de.obd2.data.ObdRepository
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

/**
 * Ein [ObdRepository] fuer JVM-Tests einer Sitzung: nicht verbunden, ohne Nutzer-Trennung, ohne bekannte PIDs, ohne FIN und
 * ohne Fehlercodes (hart gelesen: leere Liste; weich unterwegs gelesen: keine Antwort) — die Stubs, die ViewModel und Pipeline bei jeder Sitzung brauchen und die vorher in ueber 50 Testbloecken
 * Zeile fuer Zeile standen. [configure] ueberschreibt oder ergaenzt: ein spaeteres `every` gewinnt.
 *
 * Streng (kein `relaxed`): alles, was hier nicht steht und der Test nicht stubbt, scheitert — der Test sieht, wenn die Produktion
 * etwas Neues vom Repository will. Innerhalb von [configure] heisst der Bezug `this@fakeObdRepository` (nicht `this@mockk`).
 */
internal fun fakeObdRepository(configure: ObdRepository.() -> Unit = {}): ObdRepository =
    mockk<ObdRepository> {
        every { isConnectedFlow } returns MutableStateFlow(false)
        every { userDisconnectCount } returns MutableStateFlow(0)
        // Keine Demo (die Abschirmung der Demo-Sitzung fragt es; die Tests der Demo ueberschreiben es).
        every { isDemo } returns false
        // Ausloeser fuer eine neue Sitzung der Pipeline bei einem Wechsel echt <-> Demo; der Wert selbst kommt aus isDemo.
        every { isDemoFlow } returns flowOf(false)
        every { reconnecting } returns MutableStateFlow(false)
        // Der Koordinator meldet seine Wiederverbindungs-Runden an.
        every { setReconnecting(any()) } just Runs
        every { supportedPidIds } returns MutableStateFlow(null)
        // Der Koordinator schreibt die Antwort auf ATZ in die Zeile "Connected to ..."; "keine" ist der neutrale Standard.
        every { adapterInit } returns null
        every { setMoving(any()) } just Runs
        coEvery { readVin() } returns null
        coEvery { readDtcs() } returns emptyList()
        // Die Fehlerwache (ReadingsPipeline) liest unterwegs weich nach; "keine Antwort" ist der neutrale Standard (kein Alarm, keine Meldung).
        coEvery { readDtcsOrSkip() } returns null
    }.apply(configure)
