package de.adv990de.obd2.crash

import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/** Merkt sich, dass der Hinweis "Die App wurde unerwartet beendet" in diesem Prozess schon gezeigt wurde (einmal je Prozess, nicht je Bildschirm oder ViewModel). */
@Singleton
class CrashNotice @Inject constructor() {
    private val shown = AtomicBoolean(false)

    /** `true` genau beim ersten Aufruf. */
    fun consume(): Boolean = shown.compareAndSet(false, true)
}
