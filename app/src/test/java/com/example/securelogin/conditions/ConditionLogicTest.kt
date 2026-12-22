package com.example.securelogin.conditions

import com.example.securelogin.conditions.VolumeComboDetector.Key.DOWN
import com.example.securelogin.conditions.VolumeComboDetector.Key.UP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConditionLogicTest {

    @Test
    fun expectedPassword_padsMinute() {
        assertEquals("8507", BatteryMonitor.expectedPassword(85, 7))
        assertEquals("10059", BatteryMonitor.expectedPassword(100, 59))
        assertEquals("500", BatteryMonitor.expectedPassword(5, 0))
    }

    @Test
    fun compass_northWindow() {
        assertTrue(CompassSensor.isNorth(0f))
        assertTrue(CompassSensor.isNorth(20f))
        assertTrue(CompassSensor.isNorth(340f))
        assertTrue(CompassSensor.isNorth(359.9f))
        assertFalse(CompassSensor.isNorth(21f))
        assertFalse(CompassSensor.isNorth(339f))
        assertFalse(CompassSensor.isNorth(180f))
        assertTrue(CompassSensor.isNorth(-10f)) // normalized to 350
    }

    @Test
    fun contactMatching() {
        assertTrue(ContactsChecker.matches("Kobi", "050-7771234"))
        assertTrue(ContactsChecker.matches("kobi levi", "050 77 7 1234"))
        assertFalse(ContactsChecker.matches("Kobi", "050-1234567"))
        assertFalse(ContactsChecker.matches("Dana", "050-7771234"))
    }

    @Test
    fun clipboardKeyword() {
        assertTrue(ClipboardChecker.containsKeyword("I study at AFEKA"))
        assertFalse(ClipboardChecker.containsKeyword("afek"))
        assertFalse(ClipboardChecker.containsKeyword(null))
    }

    @Test
    fun volumeCombo_correctSequence_completes() {
        var now = 0L
        val d = VolumeComboDetector(clock = { now })
        assertFalse(d.onKey(UP)); now += 500
        assertFalse(d.onKey(UP)); now += 500
        assertTrue(d.onKey(DOWN))
        assertTrue(d.isCompleted)
        // stays completed until reset
        assertTrue(d.onKey(UP))
        d.reset()
        assertFalse(d.isCompleted)
    }

    @Test
    fun volumeCombo_wrongKey_resets() {
        var now = 0L
        val d = VolumeComboDetector(clock = { now })
        d.onKey(UP); d.onKey(DOWN) // wrong
        assertFalse(d.onKey(DOWN))
        assertFalse(d.isCompleted)
        d.onKey(UP); d.onKey(UP)
        assertTrue(d.onKey(DOWN))
    }

    @Test
    fun volumeCombo_timeout_resets() {
        var now = 0L
        val d = VolumeComboDetector(clock = { now })
        d.onKey(UP); now += 2_000
        d.onKey(UP); now += 3_500 // 5.5 s since the first key
        assertFalse(d.onKey(DOWN))
        assertFalse(d.isCompleted)
    }
}
