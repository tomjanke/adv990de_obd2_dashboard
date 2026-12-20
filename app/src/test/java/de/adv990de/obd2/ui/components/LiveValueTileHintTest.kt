package de.adv990de.obd2.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Die Regel, wann der Hinweis einer "--"-Kachel neben Beschriftung (oben) und Wert (unten) Platz hat. Zahlen in Bildpunkten, frei gewaehlt: Beschriftung 40, Wert 120, Abstand 8,
 * Hinweis 40 (eine Zeile) bzw. 80 (zwei Zeilen) — Beschriftung + Abstand + Wert = 168 sind der feste Teil.
 */
class LiveValueTileHintTest {

    private val twoLines = listOf(40, 80)

    private fun fit(available: Int, hint: List<Int> = twoLines) = hintLinesThatFit(available, labelPx = 40, valuePx = 120, gapPx = 8, hintPxByLines = hint)

    @Test
    fun `with room for two lines the hint keeps both`() {
        assertEquals(2, fit(168 + 80))
        assertEquals(2, fit(1_000))
    }

    @Test
    fun `without room for the second line it falls back to one line`() {
        assertEquals(1, fit(168 + 79))
        assertEquals(1, fit(168 + 40))
    }

    @Test
    fun `without room for even one line there is no hint`() {
        assertEquals(0, fit(168 + 39))
        assertEquals(0, fit(168))
        assertEquals(0, fit(0))
    }

    @Test
    fun `a hint that fits on one line stays one line however many lines are allowed`() {
        // Der Hinweis braucht nur eine Zeile: auf zwei Zeilen begrenzt ist er genauso hoch, die Entscheidung "zwei" ist dann ein Hinweis mit einer Zeile.
        assertEquals(2, fit(168 + 40, hint = listOf(40, 40)))
        assertEquals(0, fit(168 + 39, hint = listOf(40, 40)))
    }

    @Test
    fun `exactly filling the tile counts as fitting, one pixel less does not`() {
        assertEquals(1, fit(168 + 40))
        assertEquals(0, fit(168 + 39))
    }

    @Test
    fun `the documented minimum tile of 120 dp has no room - by the numbers of the review`() {
        // 120 dp Kachel, 12 dp Rand oben und unten = 96 dp innen; Beschriftung ~19 dp, Abstand 4, Hinweiszeile ~19, Wert ~61: 103 > 96 (Rechnung der Durchsicht, in dp).
        assertEquals(0, hintLinesThatFit(96, labelPx = 19, valuePx = 61, gapPx = 4, hintPxByLines = listOf(19, 38)))
        // Eine 170-dp-Kachel (146 dp innen) hat Platz fuer zwei Zeilen: 19 + 4 + 38 + 61 = 122.
        assertEquals(2, hintLinesThatFit(146, labelPx = 19, valuePx = 61, gapPx = 4, hintPxByLines = listOf(19, 38)))
    }
}
