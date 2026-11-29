package de.adv990de.obd2.ui

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import de.adv990de.obd2.ObdServiceController
import de.adv990de.obd2.track.FollowSession
import javax.inject.Inject

/**
 * Backs the "Beenden" item in [de.adv990de.obd2.ui.components.BottomNav]. [exitApp] is a plain
 * suspend fun rather than launching on [androidx.lifecycle.viewModelScope] itself (unlike the
 * otherwise identical [de.adv990de.obd2.ui.settings.SettingsViewModel.disconnect]): the caller needs
 * to await the disconnect before finishing the Activity, so it must own the coroutine.
 */
@HiltViewModel
class ExitAppViewModel @Inject constructor(
    private val serviceController: ObdServiceController,
    private val followSession: FollowSession,
) : ViewModel() {

    /**
     * Beendet die Sitzung und wirft nie (ein Fehler steht im App-Log): der Aufrufer schliesst danach die Activity (UID-20). **Auch die Nachfahren-Sitzung endet:** sie lebt als Singleton
     * im Speicher, solange der Prozess lebt, und Android haelt ihn nach „Beenden“ oft noch eine Weile — die neu gestartete App fuehrte sonst den alten Track weiter. Sie endet zuerst
     * und unabhaengig vom Trennen (ein Fehler dort aendert daran nichts).
     */
    suspend fun exitApp() {
        followSession.stop()
        serviceController.endSessionSafely()
    }
}
