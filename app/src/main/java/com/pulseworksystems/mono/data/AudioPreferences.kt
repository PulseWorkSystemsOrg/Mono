package com.pulseworksystems.mono.data

import android.content.Context
import android.content.SharedPreferences

class AudioPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("mono_audio_prefs", Context.MODE_PRIVATE)

    var lastTrackId: Long
        get() = prefs.getLong("last_track_id", -1L)
        set(value) = prefs.edit().putLong("last_track_id", value).apply()

    var lastTrackUri: String?
        get() = prefs.getString("last_track_uri", null)
        set(value) = prefs.edit().putString("last_track_uri", value).apply()

    var lastPositionMs: Long
        get() = prefs.getLong("last_position_ms", 0L)
        set(value) = prefs.edit().putLong("last_position_ms", value).apply()

    var shuffleEnabled: Boolean
        get() = prefs.getBoolean("shuffle_enabled", false)
        set(value) = prefs.edit().putBoolean("shuffle_enabled", value).apply()

    var repeatMode: Int
        get() = prefs.getInt("repeat_mode", 0)
        set(value) = prefs.edit().putInt("repeat_mode", value).apply()
}
