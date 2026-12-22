package com.example.securelogin.conditions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat

data class GeoPoint(val lat: Double, val lng: Double)

/**
 * Condition 4 – the device is inside the Afeka College campus polygon.
 * Uses the platform LocationManager (GPS_PROVIDER) – no Google Play Services – so it works with the
 * emulator's Extended Controls > Location. Call [start] in onResume and [stop] in onPause.
 */
class GeofenceChecker(
    context: Context,
    private val onLocation: (Location) -> Unit,
) {
    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(LocationManager::class.java)
    private var running = false

    private val listener = LocationListener { location -> onLocation(location) }

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun start() {
        if (running || locationManager == null || !hasPermission()) return
        try {
            val last = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            last?.let(onLocation)
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                MIN_TIME_MS,
                0f,
                listener,
                Looper.getMainLooper(),
            )
            running = true
        } catch (e: SecurityException) {
            running = false
        } catch (e: IllegalArgumentException) {
            // GPS provider missing on this device.
            running = false
        }
    }

    fun stop() {
        if (!running) return
        locationManager?.removeUpdates(listener)
        running = false
    }

    companion object {
        private const val MIN_TIME_MS = 1000L

        /** Afeka College of Engineering, Mivtsa Kadesh St 38, Tel Aviv. */
        val AFEKA_POLYGON = listOf(
            GeoPoint(32.1145, 34.8168),
            GeoPoint(32.1144, 34.8194),
            GeoPoint(32.1128, 34.8197),
            GeoPoint(32.1118, 34.8182),
            GeoPoint(32.1126, 34.8165),
        )

        fun isInsideAfeka(lat: Double, lng: Double): Boolean =
            isPointInPolygon(GeoPoint(lat, lng), AFEKA_POLYGON)

        /**
         * Ray casting: cast a horizontal ray from the point (x = lng, y = lat) and count how many
         * polygon edges it crosses. An odd number of crossings means the point is inside.
         */
        fun isPointInPolygon(point: GeoPoint, polygon: List<GeoPoint>): Boolean {
            if (polygon.size < 3) return false
            var inside = false
            var j = polygon.lastIndex
            for (i in polygon.indices) {
                val yi = polygon[i].lat
                val xi = polygon[i].lng
                val yj = polygon[j].lat
                val xj = polygon[j].lng
                val crossesLatitude = (yi > point.lat) != (yj > point.lat)
                if (crossesLatitude) {
                    val xIntersection = xi + (point.lat - yi) * (xj - xi) / (yj - yi)
                    if (point.lng < xIntersection) inside = !inside
                }
                j = i
            }
            return inside
        }
    }
}
