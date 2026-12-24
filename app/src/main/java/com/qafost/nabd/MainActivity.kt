package com.qafost.nabd

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.mutableStateOf
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.qafost.nabd.data.Prefs
import com.qafost.nabd.notify.AdhkarNotifications
import com.qafost.nabd.updates.UpdateCenter
import com.qafost.nabd.updates.UpdateWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    /** Which prayer the adhan notification opened the app for, if any. */
    private val adhanOpen = mutableStateOf<String?>(null)

    /**
     * The adhan must be seen, not only heard: the activity wakes the phone and shows itself over
     * the lock screen when it is opened by the prayer alarm.
     */
    private fun wakeUp() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
            )
        }
    }

    /** White bar icons on the dark theme, dark icons on the light one; the bars stay transparent. */
    private fun setBarIcons(dark: Boolean) {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        // Hand the splash over immediately: nothing is read from disk or the network before the first frame.
        Startup.begin()
        adhanOpen.value = intent?.getStringExtra(EXTRA_OPEN_ADHAN)
        if (adhanOpen.value != null) wakeUp()
        installSplashScreen()
        super.onCreate(savedInstanceState)
        Startup.mark("onCreate")
        // Edge to edge: the splash video runs under the status and navigation bars, with both
        // bars fully transparent, so the gradient reaches every edge of the screen.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isStatusBarContrastEnforced = false
            window.isNavigationBarContrastEnforced = false
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
                .launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent { NabdRoot(this, onTheme = { dark -> setBarIcons(dark) }, openAdhan = adhanOpen.value) }
        Startup.mark("setContent called")

        // Everything that is not needed for the first frame happens after it.
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { AdhkarNotifications.schedule(applicationContext, Prefs(applicationContext).adhkarNotify) }
            runCatching { com.qafost.nabd.updates.IconSwitcher.apply(applicationContext, Prefs(applicationContext).accent) }
            // Look for a newer release on open and every six hours, even when the app is closed.
            runCatching { UpdateWorker.schedule(applicationContext) }
            runCatching { UpdateCenter.check(applicationContext) }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val key = intent.getStringExtra(EXTRA_OPEN_ADHAN) ?: return
        wakeUp()
        adhanOpen.value = key
    }

    companion object {
        /** Set on the intent the adhan notification opens the app with; the value is the prayer key. */
        const val EXTRA_OPEN_ADHAN = "nabd_open_adhan"
    }
}
