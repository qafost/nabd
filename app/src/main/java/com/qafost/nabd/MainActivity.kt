package com.qafost.nabd

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.qafost.nabd.data.Prefs
import com.qafost.nabd.notify.AdhkarNotifications
import com.qafost.nabd.updates.UpdateCenter
import com.qafost.nabd.updates.UpdateWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Hand the splash over immediately: nothing is read from disk or the network before the first frame.
        Startup.begin()
        installSplashScreen()
        super.onCreate(savedInstanceState)
        Startup.mark("onCreate")
        WindowCompat.setDecorFitsSystemWindows(window, false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
                .launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent { NabdRoot(this) }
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
}
