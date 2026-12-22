package com.example.securelogin.conditions

import android.content.res.Configuration

/**
 * Condition 5 – the system dark theme is on.
 * MainActivity declares configChanges="uiMode|…", so the activity is not recreated; Compose's
 * LocalConfiguration delivers the new Configuration and the UI re-evaluates [isDarkTheme] live.
 */
object ThemeChecker {
    fun isDarkTheme(configuration: Configuration): Boolean =
        isNightMode(configuration.uiMode)

    fun isNightMode(uiMode: Int): Boolean =
        (uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
}
