package com.example.securelogin.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.securelogin.LoginViewModel
import com.example.securelogin.conditions.ThemeChecker

private const val ROUTE_LOGIN = "login"
private const val ROUTE_SUCCESS = "success"

private val CONTACTS_PERMISSIONS = arrayOf(Manifest.permission.READ_CONTACTS)
private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
)

@Composable
fun SecureLoginApp(
    viewModel: LoginViewModel,
    onPermissionsChanged: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val activity = LocalActivity.current

    // Condition 5: observe the system dark/light mode live (no activity recreation – see manifest).
    val isDark = ThemeChecker.isDarkTheme(LocalConfiguration.current)
    LaunchedEffect(isDark) { viewModel.onDarkTheme(isDark) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { onPermissionsChanged() }

    // Ask for contacts + location the first time the screen is shown.
    var askedOnLaunch by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!askedOnLaunch) {
            askedOnLaunch = true
            val missing = (CONTACTS_PERMISSIONS + LOCATION_PERMISSIONS).filter { perm ->
                activity != null && ContextCompat.checkSelfPermission(activity, perm) != PackageManager.PERMISSION_GRANTED
            }
            if (missing.isNotEmpty()) permissionLauncher.launch(missing.toTypedArray())
        }
    }

    // Tapping "נדרשת הרשאה – לחץ כאן": re-request, or open the app settings if the system
    // will no longer show the dialog (permission denied twice / "don't ask again").
    fun requestAgain(permissions: Array<String>) {
        val act = activity ?: return
        val canAsk = permissions.any { ActivityCompat.shouldShowRequestPermissionRationale(act, it) }
        if (canAsk) permissionLauncher.launch(permissions) else openAppSettings(act)
    }

    NavHost(navController = navController, startDestination = ROUTE_LOGIN) {
        composable(ROUTE_LOGIN) {
            DisposableEffect(Unit) {
                viewModel.isOnLoginScreen = true
                onDispose { viewModel.isOnLoginScreen = false }
            }
            LoginScreen(
                state = state,
                onPasswordChange = viewModel::onPasswordChange,
                onRequestContactsPermission = { requestAgain(CONTACTS_PERMISSIONS) },
                onRequestLocationPermission = { requestAgain(LOCATION_PERMISSIONS) },
                onLogin = {
                    if (state.allConditionsMet) {
                        navController.navigate(ROUTE_SUCCESS) { launchSingleTop = true }
                    }
                },
            )
        }
        composable(ROUTE_SUCCESS) {
            SuccessScreen(
                onExit = {
                    viewModel.logout()
                    navController.popBackStack(ROUTE_LOGIN, inclusive = false)
                },
            )
        }
    }
}

private fun openAppSettings(activity: Activity) {
    activity.startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", activity.packageName, null),
        ),
    )
}
