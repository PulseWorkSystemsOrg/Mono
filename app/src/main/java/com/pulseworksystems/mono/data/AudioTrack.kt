package com.pulseworksystems.mono.data

import android.net.Uri

data class AudioTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val contentUri: Uri,
    val albumArtUri: Uri? = null,
    val fileSize: Long = 0L,
    val dateAdded: Long = 0L
) {
    val formattedDuration: String
        get() = formatTime(durationMs)

    companion object {
        fun formatTime(milliseconds: Long): String {
            if (milliseconds <= 0) return "00:00"
            val totalSeconds = milliseconds / 1000
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return String.format("%02d:%02d", minutes, seconds)
        }

        fun formatRemainingTime(currentMs: Long, totalMs: Long): String {
            val remaining = (totalMs - currentMs).coerceAtLeast(0L)
            return "-${formatTime(remaining)}"
        }
    }
}
