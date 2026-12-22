package com.example.securelogin.conditions

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

/**
 * Condition 1 – dynamic password.
 * Listens to the sticky ACTION_BATTERY_CHANGED broadcast and reports the battery percentage live.
 */
class BatteryMonitor(
    context: Context,
    private val onBatteryPercent: (Int) -> Unit,
) {
    private val appContext = context.applicationContext
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            percentFrom(intent)?.let(onBatteryPercent)
        }
    }

    fun start() {
        if (registered) return
        // ACTION_BATTERY_CHANGED is sticky: registering returns the current value immediately.
        val sticky = ContextCompat.registerReceiver(
            appContext,
            receiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        registered = true
        sticky?.let { percentFrom(it)?.let(onBatteryPercent) }
    }

    fun stop() {
        if (!registered) return
        appContext.unregisterReceiver(receiver)
        registered = false
    }

    private fun percentFrom(intent: Intent): Int? {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return null
        return (level * 100f / scale).roundToInt()
    }

    companion object {
        /** Expected password = battery percentage followed by the current minute (2 digits). */
        fun expectedPassword(batteryPercent: Int, minute: Int): String =
            batteryPercent.toString() + minute.toString().padStart(2, '0')
    }
}
