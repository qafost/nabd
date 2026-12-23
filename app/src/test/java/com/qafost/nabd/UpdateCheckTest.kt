package com.qafost.nabd

import com.qafost.nabd.updates.LatestRelease
import com.qafost.nabd.updates.UpdateCenter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A release only counts as an update when its versionCode is strictly higher. */
class UpdateCheckTest {

    private fun release(code: Int) = LatestRelease(code, "$code", "https://example.invalid/n.apk", "", 0L)

    @Test
    fun aHigherCodeIsAnUpdate() {
        assertTrue(UpdateCenter.isNewer(release(201), installed = 200))
    }

    @Test
    fun theSameCodeIsNotAnUpdate() {
        assertFalse(UpdateCenter.isNewer(release(200), installed = 200))
    }

    @Test
    fun anOlderCodeIsNotAnUpdate() {
        assertFalse(UpdateCenter.isNewer(release(199), installed = 200))
    }
}
