package com.qafost.nabd

import com.qafost.nabd.updates.Updates
import org.junit.Assert.assertEquals
import org.junit.Test

/** version.json بيحمل مسار نسبي — لازم يتحوّل لرابط raw كامل قبل التنزيل. */
class UpdatesResolveTest {
    @Test
    fun relativePathBecomesRawMainUrl() {
        assertEquals(
            "https://raw.githubusercontent.com/qafost/nabd/main/releases/1.11.26/nabd.apk",
            Updates.absoluteApk("releases/1.11.26/nabd.apk"),
        )
    }

    @Test
    fun absoluteStays() {
        val url = "https://raw.githubusercontent.com/qafost/nabd/dl/dl/nabd.apk"
        assertEquals(url, Updates.absoluteApk(url))
    }

    @Test
    fun blankFallsBackToMirror() {
        assertEquals(
            "https://raw.githubusercontent.com/qafost/nabd/dl/dl/nabd.apk",
            Updates.absoluteApk(""),
        )
    }
}
