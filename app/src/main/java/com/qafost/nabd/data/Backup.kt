package com.qafost.nabd.data

import android.content.Context
import org.json.JSONObject

/**
 * Backup for everything the app counts and remembers: adhkar counters, tasbih, wird, streak and
 * every setting. The file is plain JSON so it can be kept anywhere and read by a person.
 */
object Backup {

    private const val SCHEMA = 1
    private const val APP = "nabd"

    fun exportJson(context: Context): String {
        val all = context.getSharedPreferences("nabd", Context.MODE_PRIVATE).all
        val values = JSONObject()
        all.forEach { (key, value) ->
            when (value) {
                is Boolean -> values.put(key, value)
                is Int -> values.put(key, value)
                is Long -> values.put(key, value)
                is Float -> values.put(key, value.toDouble())
                is String -> values.put(key, value)
            }
        }
        return JSONObject()
            .put("app", APP)
            .put("schema", SCHEMA)
            .put("exportedAt", System.currentTimeMillis())
            .put("values", values)
            .toString(2)
    }

    /** Restores the values in [text]; returns how many keys were applied. Throws on a foreign file. */
    fun importJson(context: Context, text: String): Int {
        val root = JSONObject(text)
        require(root.optString("app") == APP) { "الملف ده مش نسخة احتياطية بتاعة نبض" }
        val values = root.optJSONObject("values") ?: throw IllegalArgumentException("الملف فاضي")
        val editor = context.getSharedPreferences("nabd", Context.MODE_PRIVATE).edit()
        var applied = 0
        values.keys().forEach { key ->
            when (val value = values.get(key)) {
                is Boolean -> { editor.putBoolean(key, value); applied++ }
                is Int -> { editor.putInt(key, value); applied++ }
                is Long -> { editor.putLong(key, value); applied++ }
                is Double -> { editor.putFloat(key, value.toFloat()); applied++ }
                is String -> { editor.putString(key, value); applied++ }
            }
        }
        editor.commit()
        return applied
    }
}
