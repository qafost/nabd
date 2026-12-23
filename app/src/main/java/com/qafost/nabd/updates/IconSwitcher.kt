package com.qafost.nabd.updates

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** One activity-alias per accent colour; switching keeps the app running (DONT_KILL_APP). */
object IconSwitcher {
    private val aliases = mapOf(
        "pink" to ".IconPink",
        "navy" to ".IconNavy",
        "maroon" to ".IconMaroon",
        "green" to ".IconGreen",
        "gold" to ".IconGold",
    )

    fun apply(context: Context, accentId: String) {
        val target = if (aliases.containsKey(accentId)) accentId else "pink"
        val pm = context.packageManager
        aliases.forEach { (id, alias) ->
            val component = ComponentName(context.packageName, context.packageName + alias)
            val state = if (id == target) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            runCatching { pm.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP) }
        }
    }
}
