package com.qafost.nabd

import com.qafost.nabd.data.durationLabel
import com.qafost.nabd.data.formatClock
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun clockIsMinutesAndSeconds() {
        assertEquals("04:38", formatClock(278))
        assertEquals("00:29", formatClock(29))
        assertEquals("60:05", formatClock(3605))
    }

    @Test
    fun unknownDurationsAreDashedNotZero() {
        assertEquals("—", durationLabel(null))
        assertEquals("—", durationLabel(0))
        assertEquals("04:38", durationLabel(278))
    }
}
