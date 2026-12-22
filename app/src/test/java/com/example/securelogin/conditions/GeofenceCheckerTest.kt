package com.example.securelogin.conditions

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GeofenceCheckerTest {

    @Test
    fun afekaAddress_isInside() {
        assertTrue(GeofenceChecker.isInsideAfeka(32.11322, 34.81803))
    }

    @Test
    fun readmeDemoPoint_isInside() {
        assertTrue(GeofenceChecker.isInsideAfeka(32.1132, 34.8180))
    }

    @Test
    fun azrieli_isOutside() {
        assertFalse(GeofenceChecker.isInsideAfeka(32.0745, 34.7920))
    }

    @Test
    fun pointsJustOutsideEachSide_areOutside() {
        assertFalse(GeofenceChecker.isInsideAfeka(32.1150, 34.8180)) // north
        assertFalse(GeofenceChecker.isInsideAfeka(32.1110, 34.8180)) // south
        assertFalse(GeofenceChecker.isInsideAfeka(32.1132, 34.8160)) // west
        assertFalse(GeofenceChecker.isInsideAfeka(32.1132, 34.8200)) // east
    }

    @Test
    fun cornerCutOutsideConcaveEdge_isOutside() {
        // Inside the bounding box but south-west of the edge (32.1118,34.8182)-(32.1126,34.8165).
        assertFalse(GeofenceChecker.isInsideAfeka(32.1119, 34.8167))
    }

    @Test
    fun unitSquare() {
        val square = listOf(GeoPoint(0.0, 0.0), GeoPoint(0.0, 1.0), GeoPoint(1.0, 1.0), GeoPoint(1.0, 0.0))
        assertTrue(GeofenceChecker.isPointInPolygon(GeoPoint(0.5, 0.5), square))
        assertFalse(GeofenceChecker.isPointInPolygon(GeoPoint(1.5, 0.5), square))
        assertFalse(GeofenceChecker.isPointInPolygon(GeoPoint(0.5, -0.1), square))
    }

    @Test
    fun degeneratePolygon_isAlwaysOutside() {
        val line = listOf(GeoPoint(0.0, 0.0), GeoPoint(1.0, 1.0))
        assertFalse(GeofenceChecker.isPointInPolygon(GeoPoint(0.5, 0.5), line))
    }
}
