package com.qafost.nabd

import com.qafost.nabd.data.Qibla
import org.junit.Assert.assertEquals
import org.junit.Test

class QiblaTest {
    @Test
    fun cairoMatchesTheDesignNumbers() {
        val bearing = Qibla.bearing(30.0444, 31.2357)
        assertEquals(136.1, bearing, 0.15)
        assertEquals(1287.0, Qibla.distanceKm(30.0444, 31.2357), 2.0)
    }

    @Test
    fun atTheKaabaTheDistanceIsZero() {
        assertEquals(0.0, Qibla.distanceKm(21.4225, 39.8262), 0.5)
    }

    @Test
    fun bearingIsAlwaysNormalised() {
        val places = listOf(30.0444 to 31.2357, -6.2 to 106.8, 51.5 to -0.12, 40.7 to -74.0, -33.9 to 151.2)
        places.forEach { (lat, lon) ->
            val b = Qibla.bearing(lat, lon)
            assertEquals(true, b >= 0.0 && b < 360.0)
        }
    }
}
