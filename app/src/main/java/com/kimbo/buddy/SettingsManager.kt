package com.kimbo.buddy

import android.content.Context

class SettingsManager(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("kimbo", Context.MODE_PRIVATE)

    var visible: Boolean
        get() = prefs.getBoolean("visible", true)
        set(value) = prefs.edit().putBoolean("visible", value).apply()

    /** Horizontal position as a fraction (0..1) so it survives rotation. */
    var positionFraction: Float
        get() = prefs.getFloat("position", 0.5f)
        set(value) = prefs.edit().putFloat("position", value).apply()
}
