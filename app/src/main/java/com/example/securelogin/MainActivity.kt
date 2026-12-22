package com.example.securelogin

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.lifecycleScope
import com.example.securelogin.conditions.BatteryMonitor
import com.example.securelogin.conditions.ClipboardChecker
import com.example.securelogin.conditions.CompassSensor
import com.example.securelogin.conditions.ContactsChecker
import com.example.securelogin.conditions.GeofenceChecker
import com.example.securelogin.conditions.VolumeComboDetector
import com.example.securelogin.ui.SecureLoginApp
import com.example.securelogin.ui.theme.SecureLoginTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    private val viewModel: LoginViewModel by viewModels()

    private lateinit var batteryMonitor: BatteryMonitor
    private lateinit var compassSensor: CompassSensor
    private lateinit var geofenceChecker: GeofenceChecker
    private lateinit var contactsChecker: ContactsChecker
    private lateinit var clipboardChecker: ClipboardChecker

    private var isActivityResumed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        batteryMonitor = BatteryMonitor(this, viewModel::onBatteryPercent)
        compassSensor = CompassSensor(this, viewModel::onAzimuth)
        geofenceChecker = GeofenceChecker(this) { viewModel.onLocation(it.latitude, it.longitude) }
        contactsChecker = ContactsChecker(this)
        clipboardChecker = ClipboardChecker(this)
        viewModel.onCompassAvailability(compassSensor.isAvailable)

        setContent {
            SecureLoginTheme {
                SecureLoginApp(
                    viewModel = viewModel,
                    onPermissionsChanged = ::refreshPermissionGatedConditions,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        batteryMonitor.start()
        compassSensor.start()
        refreshPermissionGatedConditions()
        clipboardChecker.startListening(::checkClipboard)
        // Android 10+: the clipboard is readable only with input focus; otherwise
        // onWindowFocusChanged(true) will follow and do the check.
        if (hasWindowFocus()) checkClipboard()
    }

    override fun onPause() {
        isActivityResumed = false
        batteryMonitor.stop()
        compassSensor.stop()
        geofenceChecker.stop()
        clipboardChecker.stopListening()
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) checkClipboard()
    }

    private fun checkClipboard() {
        viewModel.onClipboard(clipboardChecker.containsKeyword())
    }

    /** Contacts (re-checked on every onResume) and location, both depend on runtime permissions. */
    private fun refreshPermissionGatedConditions() {
        if (contactsChecker.hasPermission()) {
            lifecycleScope.launch {
                val found = withContext(Dispatchers.IO) { contactsChecker.hasMatchingContact() }
                viewModel.onContactsResult(permissionGranted = true, found = found)
            }
        } else {
            viewModel.onContactsResult(permissionGranted = false, found = false)
        }

        val locationGranted = geofenceChecker.hasPermission()
        viewModel.onLocationPermission(locationGranted)
        if (locationGranted && isActivityResumed) geofenceChecker.start() else geofenceChecker.stop()
    }

    // ---- Condition 6: secret volume combo -------------------------------------------------

    private fun isVolumeKey(keyCode: Int) =
        keyCode == KeyEvent.KEYCODE_VOLUME_UP || keyCode == KeyEvent.KEYCODE_VOLUME_DOWN

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (viewModel.isOnLoginScreen && isVolumeKey(keyCode)) {
            if (event.repeatCount == 0) {
                viewModel.onVolumeKey(
                    if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) VolumeComboDetector.Key.UP
                    else VolumeComboDetector.Key.DOWN,
                )
            }
            return true // consume: don't change the volume while on the login screen
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (viewModel.isOnLoginScreen && isVolumeKey(keyCode)) return true
        return super.onKeyUp(keyCode, event)
    }
}
