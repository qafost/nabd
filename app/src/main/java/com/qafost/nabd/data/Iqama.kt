package com.qafost.nabd.data

/**
 * إقامة المسجد: for each prayer the user either gives the minutes between the adhan and the iqama,
 * or a fixed clock time, or leaves it off. The app turns the adhan time into the moment the prayer
 * actually starts, and that number is what the day screen and the athan screen show.
 */
object Iqama {
    const val OFFSET = "offset"
    const val FIXED = "fixed"
    const val OFF = "off"

    data class Rule(val mode: String = OFF, val minutes: Int = 15, val fixed: String = "") {
        val on: Boolean get() = mode != OFF
    }

    val prayers = listOf("fajr", "dhuhr", "asr", "maghrib", "isha")

    /** "05:14" + 15 minutes -> "05:29"; a fixed rule passes its own time through. */
    fun at(adhan: String, rule: Rule): String? = when (rule.mode) {
        OFFSET -> addMinutes(adhan, rule.minutes)
        FIXED -> rule.fixed.ifBlank { null }
        else -> null
    }

    fun addMinutes(time: String, minutes: Int): String? {
        val parts = time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: return null
        val total = ((hour * 60 + minute + minutes) % (24 * 60) + 24 * 60) % (24 * 60)
        return "%02d:%02d".format(total / 60, total % 60)
    }

    fun minutesBetween(from: String, to: String): Int? {
        val a = from.split(":").let { (it.getOrNull(0)?.toIntOrNull() ?: return null) * 60 + (it.getOrNull(1)?.toIntOrNull() ?: 0) }
        val b = to.split(":").let { (it.getOrNull(0)?.toIntOrNull() ?: return null) * 60 + (it.getOrNull(1)?.toIntOrNull() ?: 0) }
        return (b - a + 24 * 60) % (24 * 60)
    }

    fun read(prefs: Prefs): Map<String, Rule> {
        val raw = prefs.iqama
        if (raw.isBlank()) return prayers.associateWith { Rule() }
        return prayers.associateWith { key ->
            val piece = raw.split(";").firstOrNull { it.startsWith("$key:") }?.substringAfter(":") ?: return@associateWith Rule()
            val bits = piece.split(",")
            when (bits.getOrNull(0)) {
                OFFSET -> Rule(OFFSET, bits.getOrNull(1)?.toIntOrNull() ?: 15)
                FIXED -> Rule(FIXED, 15, bits.getOrNull(1) ?: "")
                else -> Rule()
            }
        }
    }

    fun write(prefs: Prefs, rules: Map<String, Rule>) {
        prefs.iqama = prayers.mapNotNull { key ->
            val rule = rules[key] ?: return@mapNotNull null
            when (rule.mode) {
                OFFSET -> "$key:offset,${rule.minutes}"
                FIXED -> "$key:fixed,${rule.fixed}"
                else -> null
            }
        }.joinToString(";")
    }

    fun set(prefs: Prefs, key: String, rule: Rule) {
        val current = read(prefs).toMutableMap()
        current[key] = rule
        write(prefs, current)
    }
}
