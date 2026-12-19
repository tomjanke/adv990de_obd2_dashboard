package de.adv990de.obd2.crash

import android.content.Context
import android.os.Build
import android.os.Process
import android.os.SystemClock
import de.adv990de.obd2.BuildConfig
import de.adv990de.obd2.report.phoneName
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

/** Der Ordner der Absturzberichte im privaten Speicher der App (ein Name, damit Handler und Hilt-Bindung denselben nehmen). */
internal fun crashLogDir(context: Context): File = File(context.filesDir, "crash_reports")

/**
 * Haelt jeden unbehandelten Absturz als Textbericht fest und gibt ihn dann **immer** an den vorherigen Handler weiter (Systemdialog, Sentry, Prozessende) —
 * auch wenn das Schreiben scheitert, der Kopf nicht zu bauen ist oder der Speicher knapp wird (`Throwable`, auch `OutOfMemoryError`). Ein Lauf zurzeit:
 * stuerzt es im Handler selbst ab oder gleichzeitig auf einem anderen Thread, wird das nicht noch einmal geschrieben, sondern nur weitergereicht.
 * Der Prozess stirbt, deshalb wird synchron in eine Datei geschrieben (keine Coroutine, keine Datenbank, kein Hilt).
 */
class CrashLogHandler(
    private val previous: Thread.UncaughtExceptionHandler?,
    private val store: CrashLogStore,
    private val header: (Thread) -> CrashLogHeader,
) : Thread.UncaughtExceptionHandler {

    private val running = AtomicBoolean(false)

    override fun uncaughtException(thread: Thread, error: Throwable) {
        try {
            if (running.compareAndSet(false, true)) {
                try {
                    val head = header(thread)
                    store.write(formatCrashLog(head, error), head.atMillis)
                } catch (_: Throwable) {
                    // Der Absturz selbst zaehlt, nicht der Bericht darueber.
                } finally {
                    running.set(false)
                }
            }
        } finally {
            previous?.uncaughtException(thread, error)
        }
    }
}

/** Setzt den Handler als Standard fuer alle Threads; einmal (ein zweiter Aufruf, etwa in einem Test, laesst den ersten stehen). */
fun installCrashLogHandler(context: Context) {
    val previous = Thread.getDefaultUncaughtExceptionHandler()
    if (previous is CrashLogHandler) return
    val store = CrashLogStore(crashLogDir(context)) { System.currentTimeMillis() }
    Thread.setDefaultUncaughtExceptionHandler(
        CrashLogHandler(previous, store) { thread ->
            val now = System.currentTimeMillis()
            CrashLogHeader(
                appVersion = BuildConfig.VERSION_NAME,
                androidApi = Build.VERSION.SDK_INT,
                phone = phoneName(Build.MANUFACTURER, Build.MODEL),
                atMillis = now,
                processAgeSeconds = ((SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime()) / 1000).coerceAtLeast(0),
                threadName = thread.name,
            )
        },
    )
}
