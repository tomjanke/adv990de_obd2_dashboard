package de.adv990de.obd2.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Das Teilen eines Textes (der Verbindungsbericht): der Intent ist reiner Text ohne Datei, ein fehlender Empfaenger ist ein `false`, kein Absturz. */
class ShareTextDeviceTest {

    private class RecordingContext(base: Context, private val failWith: Exception? = null) : ContextWrapper(base) {
        var started: Intent? = null
        override fun startActivity(intent: Intent) {
            failWith?.let { throw it }
            started = intent
        }
    }

    private val base: Context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun theIntentCarriesPlainTextAndNoFile() {
        val intent = shareTextIntent("line one\nline two")

        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("text/plain", intent.type)
        assertEquals("line one\nline two", intent.getStringExtra(Intent.EXTRA_TEXT))
        assertFalse("kein Anhang: der Text verlaesst die App nur als Text", intent.hasExtra(Intent.EXTRA_STREAM))
        assertEquals("kein Leserecht auf irgendeine Datei", 0, intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    @Test
    fun theChooserWrapsTheTextIntentWithTheGivenTitle() {
        val context = RecordingContext(base)

        val shared = shareText(context, "report", "Share report")

        assertTrue(shared)
        val chooser = context.started
        assertNotNull(chooser)
        assertEquals(Intent.ACTION_CHOOSER, chooser!!.action)
        assertEquals("Share report", chooser.getCharSequenceExtra(Intent.EXTRA_TITLE)?.toString())
        @Suppress("DEPRECATION") // die typisierte Variante gibt es erst ab API 33, minSdk ist 26
        val inner = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertEquals("report", inner?.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun noAppToTakeTheTextIsFalseNotACrash() {
        val context = RecordingContext(base, failWith = ActivityNotFoundException("no receiver"))

        assertFalse(shareText(context, "report", "Share report"))
    }
}
