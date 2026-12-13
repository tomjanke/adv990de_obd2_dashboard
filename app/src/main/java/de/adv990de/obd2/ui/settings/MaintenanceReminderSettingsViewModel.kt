package de.adv990de.obd2.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.seedBlocking
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Der Schalter der Wartungserinnerung (Einstellungen → Fahrzeug & Tank). Er schreibt nur den Schlüssel `maintenance_reminders_enabled`; die Planung der täglichen Prüfung folgt dem Schalter von
 * selbst (`Obd2Application` hört auf denselben Fluss), auch bei einem Import. Der Schalter ist **standardmäßig aus** und wird nie still umgelegt.
 */
@HiltViewModel
class MaintenanceReminderSettingsViewModel @Inject constructor(
    private val appPreferences: AppPreferences,
) : ViewModel() {

    /** Startwert synchron gelesen: der Schalter springt nicht kurz auf „aus“, und die Hinweiszeile blitzt nicht auf. */
    val enabled: StateFlow<Boolean> = appPreferences.maintenanceRemindersEnabled.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        seedBlocking(false, source = appPreferences.maintenanceRemindersEnabled),
    )

    fun setEnabled(value: Boolean) {
        viewModelScope.launch { appPreferences.setMaintenanceRemindersEnabled(value) }
    }
}
