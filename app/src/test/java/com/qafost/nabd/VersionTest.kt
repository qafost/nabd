package com.qafost.nabd

import com.qafost.nabd.updates.Updates
import org.junit.Assert.assertEquals
import org.junit.Test

class VersionTest {
    @Test
    fun tagFallsBackToANumericCode() {
        assertEquals(103, Updates.versionCodeFromTag("v1.3"))
        assertEquals(104, Updates.versionCodeFromTag("1.4"))
        assertEquals(200, Updates.versionCodeFromTag("v2.0"))
        assertEquals(0, Updates.versionCodeFromTag("nightly"))
    }

    @Test
    fun theTagFallbackLivesOnTheSameScaleAsVersionCode() {
        // versionCode follows major * 100 + minor, so a release without version.json still compares correctly.
        val installed = 104
        assertEquals(104, Updates.versionCodeFromTag("v1.4"))
        assertEquals(false, Updates.versionCodeFromTag("v1.3") > installed)
        assertEquals(false, Updates.versionCodeFromTag("v1.4") > installed)
        assertEquals(true, Updates.versionCodeFromTag("v1.5") > installed)
    }
}
