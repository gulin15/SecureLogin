package com.example.securelogin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.securelogin.conditions.BatteryMonitor
import com.example.securelogin.conditions.CompassSensor
import com.example.securelogin.conditions.GeofenceChecker
import com.example.securelogin.conditions.VolumeComboDetector
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalTime

data class LoginUiState(
    val password: String = "",
    val passwordOk: Boolean = false,
    val contactOk: Boolean = false,
    val contactsPermissionGranted: Boolean = true,
    val compassOk: Boolean = false,
    val azimuth: Float? = null,
    val compassAvailable: Boolean = true,
    val locationOk: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationPermissionGranted: Boolean = true,
    val darkThemeOk: Boolean = false,
    val volumeComboOk: Boolean = false,
    val clipboardOk: Boolean = false,
) {
    val allConditionsMet: Boolean
        get() = passwordOk && contactOk && compassOk && locationOk &&
            darkThemeOk && volumeComboOk && clipboardOk
}

class LoginViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    // Inputs of the dynamic password – kept out of the UI state so they are never displayed.
    private var batteryPercent: Int? = null
    private var currentMinute: Int = LocalTime.now().minute

    private val volumeCombo = VolumeComboDetector()

    /** Whether the login screen is showing (volume keys are consumed only there). */
    var isOnLoginScreen: Boolean = true

    init {
        // Re-evaluate the minute every second so the password condition follows the clock.
        viewModelScope.launch {
            while (isActive) {
                val minute = LocalTime.now().minute
                if (minute != currentMinute) {
                    currentMinute = minute
                    reevaluatePassword()
                }
                delay(1_000)
            }
        }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value) }
        reevaluatePassword()
    }

    fun onBatteryPercent(percent: Int) {
        batteryPercent = percent
        reevaluatePassword()
    }

    private fun reevaluatePassword() {
        val battery = batteryPercent
        _uiState.update { state ->
            val ok = battery != null &&
                state.password == BatteryMonitor.expectedPassword(battery, currentMinute)
            state.copy(passwordOk = ok)
        }
    }

    fun onContactsResult(permissionGranted: Boolean, found: Boolean) {
        _uiState.update {
            it.copy(contactsPermissionGranted = permissionGranted, contactOk = permissionGranted && found)
        }
    }

    fun onCompassAvailability(available: Boolean) {
        _uiState.update { it.copy(compassAvailable = available) }
    }

    fun onAzimuth(azimuth: Float) {
        _uiState.update { it.copy(azimuth = azimuth, compassOk = CompassSensor.isNorth(azimuth)) }
    }

    fun onLocationPermission(granted: Boolean) {
        _uiState.update {
            if (granted) it.copy(locationPermissionGranted = true)
            else it.copy(locationPermissionGranted = false, locationOk = false)
        }
    }

    fun onLocation(lat: Double, lng: Double) {
        _uiState.update {
            it.copy(
                latitude = lat,
                longitude = lng,
                locationOk = GeofenceChecker.isInsideAfeka(lat, lng),
            )
        }
    }

    fun onDarkTheme(isDark: Boolean) {
        _uiState.update { it.copy(darkThemeOk = isDark) }
    }

    fun onVolumeKey(key: VolumeComboDetector.Key) {
        val done = volumeCombo.onKey(key)
        if (done != _uiState.value.volumeComboOk) {
            _uiState.update { it.copy(volumeComboOk = done) }
        }
    }

    fun onClipboard(containsKeyword: Boolean) {
        _uiState.update { it.copy(clipboardOk = containsKeyword) }
    }

    /** Called from the success screen: reset the password field and the volume combo. */
    fun logout() {
        volumeCombo.reset()
        _uiState.update { it.copy(password = "", passwordOk = false, volumeComboOk = false) }
    }
}
