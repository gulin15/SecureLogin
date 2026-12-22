package com.example.securelogin.conditions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.core.content.ContextCompat

/**
 * Condition 2 – a contact whose name contains "Kobi" and that has a phone number containing "777".
 * Requires the READ_CONTACTS runtime permission. Call [hasMatchingContact] off the main thread.
 */
class ContactsChecker(context: Context) {
    private val appContext = context.applicationContext

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    fun hasMatchingContact(): Boolean {
        if (!hasPermission()) return false
        return try {
            appContext.contentResolver.query(
                Phone.CONTENT_URI,
                arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER),
                "${Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$NAME%"),
                null,
            )?.use { cursor ->
                val nameIdx = cursor.getColumnIndexOrThrow(Phone.DISPLAY_NAME)
                val numberIdx = cursor.getColumnIndexOrThrow(Phone.NUMBER)
                while (cursor.moveToNext()) {
                    if (matches(cursor.getString(nameIdx), cursor.getString(numberIdx))) return true
                }
                false
            } ?: false
        } catch (e: SecurityException) {
            false
        }
    }

    companion object {
        const val NAME = "Kobi"
        const val DIGITS = "777"

        fun matches(displayName: String?, number: String?): Boolean {
            if (displayName == null || number == null) return false
            val normalized = number.replace(" ", "").replace("-", "")
            return displayName.contains(NAME, ignoreCase = true) && normalized.contains(DIGITS)
        }
    }
}
