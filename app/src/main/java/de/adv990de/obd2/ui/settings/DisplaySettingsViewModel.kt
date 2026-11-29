package de.adv990de.obd2.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import de.adv990de.obd2.data.AppPreferences
import de.adv990de.obd2.data.AppPreferences.Companion.THEME_SYSTEM
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import de.adv990de.obd2.track.RoadbookSensitivity
import javax.inject.Inject

@HiltViewModel
class DisplaySettingsViewModel @Inject constructor(
    private val appPreferences: AppPreferences
) : ViewModel() {

    val useImperial: StateFlow<Boolean> = appPreferences.useImperial
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val theme: StateFlow<String> = appPreferences.theme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), THEME_SYSTEM)

    val dimInDark: StateFlow<Boolean> = appPreferences.dimInDark
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun setDimInDark(enabled: Boolean) {
        viewModelScope.launch { appPreferences.setDimInDark(enabled) }
    }

    val trackMapsEnabled: StateFlow<Boolean> = appPreferences.trackMapsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun setTrackMapsEnabled(enabled: Boolean) {
        viewModelScope.launch { appPreferences.setTrackMapsEnabled(enabled) }
    }

    val roadbookEnabled: StateFlow<Boolean> = appPreferences.roadbookEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    fun setRoadbookEnabled(enabled: Boolean) {
        viewModelScope.launch { appPreferences.setRoadbookEnabled(enabled) }
    }

    val roadbookSensitivity: StateFlow<Int> = appPreferences.roadbookSensitivity
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RoadbookSensitivity.DEFAULT_LEVEL)

    fun setRoadbookSensitivity(level: Int) {
        viewModelScope.launch { appPreferences.setRoadbookSensitivity(level) }
    }

    val useGpsSpeed: StateFlow<Boolean> = appPreferences.useGpsSpeed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Wird erst gerufen, wenn die Standortberechtigung vorliegt — der Schalter in den
     *  Einstellungen fragt sie vorher an. */
    fun setUseGpsSpeed(enabled: Boolean) {
        viewModelScope.launch { appPreferences.setUseGpsSpeed(enabled) }
    }

    val weatherLocationPrompted: StateFlow<Boolean> = appPreferences.weatherLocationPrompted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setWeatherLocationPrompted(value: Boolean) {
        viewModelScope.launch { appPreferences.setWeatherLocationPrompted(value) }
    }

    fun toggleUseImperial() {
        viewModelScope.launch { appPreferences.setUseImperial(!useImperial.value) }
    }

    fun setTheme(value: String) {
        viewModelScope.launch { appPreferences.setTheme(value) }
    }

    // ── Drehzahl-Blinkgrenze — frueher eigene Seite "Dashboard konfigurieren", seit der
    // Einstellungs-Umstrukturierung Teil der Gruppe "Dashboard & Anzeige" ───────────────────────

    val rpmBlinkThreshold: StateFlow<Int> = appPreferences.rpmBlinkThreshold
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun setRpmBlinkThreshold(value: Int) {
        viewModelScope.launch { appPreferences.setRpmBlinkThreshold(value) }
    }

    val rpmDynamicThreshold: StateFlow<Boolean> = appPreferences.rpmDynamicThreshold
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setRpmDynamicThreshold(enabled: Boolean) {
        viewModelScope.launch { appPreferences.setRpmDynamicThreshold(enabled) }
    }
}
