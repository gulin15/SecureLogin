package com.example.securelogin.conditions

import android.os.SystemClock

/**
 * Condition 6 – secret volume combo: UP, UP, DOWN within 5 seconds.
 * A wrong key or a timeout resets the progress. Once completed it stays completed until [reset].
 */
class VolumeComboDetector(
    private val timeoutMs: Long = DEFAULT_TIMEOUT_MS,
    private val clock: () -> Long = { SystemClock.uptimeMillis() },
) {
    enum class Key { UP, DOWN }

    private val sequence = listOf(Key.UP, Key.UP, Key.DOWN)
    private var progress = 0
    private var startedAt = 0L

    var isCompleted = false
        private set

    /** Feeds one key press. Returns true when the combo is (or already was) completed. */
    fun onKey(key: Key): Boolean {
        if (isCompleted) return true
        val now = clock()
        if (progress > 0 && now - startedAt > timeoutMs) progress = 0

        if (key == sequence[progress]) {
            if (progress == 0) startedAt = now
            progress++
        } else {
            // Wrong key: start over (the wrong key may itself be the first key of a new attempt).
            progress = 0
            if (key == sequence[0]) {
                startedAt = now
                progress = 1
            }
        }

        if (progress == sequence.size) {
            isCompleted = true
            progress = 0
        }
        return isCompleted
    }

    fun reset() {
        progress = 0
        startedAt = 0L
        isCompleted = false
    }

    companion object {
        const val DEFAULT_TIMEOUT_MS = 5_000L
    }
}
