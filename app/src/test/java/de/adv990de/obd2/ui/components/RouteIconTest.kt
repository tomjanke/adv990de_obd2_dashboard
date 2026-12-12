package de.adv990de.obd2.ui.components

import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import androidx.compose.ui.graphics.vector.PathNode
import org.junit.Test
import java.security.MessageDigest

/**
 * [RouteIcon]: die Doppelkurve fuer „Fahrten“ (Leiste) — eine eigene Strichzeichnung aus zwei Kreisen und einer S-Kurve (Geometrie wie `ROUTE` im Mockup der Phase 5), **nicht** Teil von
 * [AppIcons] (dort halten Tests „ein schwarzer Fuellpfad, kopiert aus Material“).
 */
class RouteIconTest {

    private fun paths(): List<VectorPath> = RouteIcon.root.iterator().asSequence().map { it as VectorPath }.toList()

    @Test
    fun `the icon is a 24 dp stroke drawing with three paths`() {
        assertEquals(24.dp, RouteIcon.defaultWidth)
        assertEquals(24.dp, RouteIcon.defaultHeight)
        assertEquals(24f, RouteIcon.viewportWidth, 0f)
        assertEquals(24f, RouteIcon.viewportHeight, 0f)
        val all = paths()
        assertEquals(3, all.size)
        for (p in all) {
            assertNotNull("jeder Pfad ist ein Strich", p.stroke)
            assertNull("kein Fuellpfad", p.fill)
            assertEquals(2f, p.strokeLineWidth, 0f)
            assertEquals(StrokeCap.Round, p.strokeLineCap)
            assertEquals(StrokeJoin.Round, p.strokeLineJoin)
        }
    }

    @Test
    fun `the icon is built once and handed out again`() {
        assertSame(RouteIcon, RouteIcon)
    }

    /** Die Geometrie ist festgehalten: wer einen Knoten aendert, tut es mit Absicht und zieht den Fingerabdruck nach. `Close` hat kein stabiles `toString()` und steht deshalb als Wort. */
    @Test
    fun `the geometry is fixed`() {
        val text = paths().joinToString("#") { p -> p.pathData.joinToString("|") { if (it == PathNode.Close) "Close" else it.toString() } }
        val sha = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
        assertEquals("3f0018eb32b42ae5496bc22d7ac7a568a111f51689539ac07541469f786c1530", sha)
    }
}
