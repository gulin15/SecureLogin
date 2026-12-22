package com.example.securelogin.conditions

import android.content.ClipboardManager
import android.content.Context

/**
 * Condition 7 – the primary clip contains "afeka".
 * Since Android 10 only the app that has input focus may read the clipboard, so MainActivity checks
 * from onWindowFocusChanged(true) / onResume and while focused via a primary-clip listener.
 */
class ClipboardChecker(context: Context) {
    private val appContext = context.applicationContext
    private val clipboard = appContext.getSystemService(ClipboardManager::class.java)
    private var listener: ClipboardManager.OnPrimaryClipChangedListener? = null

    fun containsKeyword(): Boolean = try {
        val clip = clipboard?.primaryClip
        clip != null && (0 until clip.itemCount).any { i ->
            containsKeyword(clip.getItemAt(i).coerceToText(appContext)?.toString())
        }
    } catch (e: SecurityException) {
        false
    }

    fun startListening(onChanged: () -> Unit) {
        stopListening()
        val l = ClipboardManager.OnPrimaryClipChangedListener { onChanged() }
        clipboard?.addPrimaryClipChangedListener(l)
        listener = l
    }

    fun stopListening() {
        listener?.let { clipboard?.removePrimaryClipChangedListener(it) }
        listener = null
    }

    companion object {
        const val KEYWORD = "afeka"

        fun containsKeyword(text: String?): Boolean =
            text?.contains(KEYWORD, ignoreCase = true) == true
    }
}
