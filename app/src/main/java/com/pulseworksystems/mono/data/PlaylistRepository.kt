package com.pulseworksystems.mono.data

import android.content.Context
import android.content.SharedPreferences

class PlaylistRepository(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("mono_playlist_prefs", Context.MODE_PRIVATE)

    fun getPlaylists(): List<Playlist> {
        val serialized = prefs.getStringSet("playlists_set", emptySet()) ?: emptySet()
        return serialized.mapNotNull { item ->
            try {
                val parts = item.split("|||")
                if (parts.size >= 2) {
                    val id = parts[0]
                    val name = parts[1]
                    val trackIdsStr = if (parts.size > 2) parts[2] else ""
                    val trackIds = if (trackIdsStr.isBlank()) emptyList() else trackIdsStr.split(",").mapNotNull { it.toLongOrNull() }
                    Playlist(id = id, name = name, trackIds = trackIds)
                } else null
            } catch (e: Exception) {
                null
            }
        }.sortedBy { it.name }
    }

    fun savePlaylists(playlists: List<Playlist>) {
        val serialized = playlists.map { playlist ->
            val trackIdsStr = playlist.trackIds.joinToString(",")
            "${playlist.id}|||${playlist.name}|||$trackIdsStr"
        }.toSet()
        prefs.edit().putStringSet("playlists_set", serialized).apply()
    }

    fun createPlaylist(name: String): List<Playlist> {
        val current = getPlaylists().toMutableList()
        val trimmedName = name.trim()
        if (trimmedName.isNotBlank()) {
            val newPlaylist = Playlist(name = trimmedName)
            current.add(newPlaylist)
            savePlaylists(current)
        }
        return getPlaylists()
    }

    fun deletePlaylist(id: String): List<Playlist> {
        val current = getPlaylists().toMutableList()
        current.removeAll { it.id == id }
        savePlaylists(current)
        return getPlaylists()
    }

    fun addTrackToPlaylist(playlistId: String, trackId: Long): List<Playlist> {
        val current = getPlaylists().toMutableList()
        val index = current.indexOfFirst { it.id == playlistId }
        if (index != -1) {
            val playlist = current[index]
            if (!playlist.trackIds.contains(trackId)) {
                val updatedTracks = playlist.trackIds + trackId
                current[index] = playlist.copy(trackIds = updatedTracks)
                savePlaylists(current)
            }
        }
        return getPlaylists()
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: Long): List<Playlist> {
        val current = getPlaylists().toMutableList()
        val index = current.indexOfFirst { it.id == playlistId }
        if (index != -1) {
            val playlist = current[index]
            val updatedTracks = playlist.trackIds.filter { it != trackId }
            current[index] = playlist.copy(trackIds = updatedTracks)
            savePlaylists(current)
        }
        return getPlaylists()
    }

    fun reorderTracks(playlistId: String, fromIndex: Int, toIndex: Int): List<Playlist> {
        val current = getPlaylists().toMutableList()
        val index = current.indexOfFirst { it.id == playlistId }
        if (index != -1) {
            val playlist = current[index]
            val mutableTracks = playlist.trackIds.toMutableList()
            if (fromIndex in mutableTracks.indices && toIndex in mutableTracks.indices) {
                val item = mutableTracks.removeAt(fromIndex)
                mutableTracks.add(toIndex, item)
                current[index] = playlist.copy(trackIds = mutableTracks)
                savePlaylists(current)
            }
        }
        return getPlaylists()
    }
}
