package com.qafost.nabd

import android.os.SystemClock
import android.util.Log

/** Cold-start marks: `adb logcat -s NabdStartup` prints each step in milliseconds. */
object Startup {
    private var start = 0L
    private const val TAG = "NabdStartup"

    fun begin() {
        start = SystemClock.elapsedRealtime()
        Log.i(TAG, "0 ms · process + activity start")
    }

    fun mark(label: String) {
        if (start == 0L) start = SystemClock.elapsedRealtime()
        Log.i(TAG, "${SystemClock.elapsedRealtime() - start} ms · $label")
    }
}
