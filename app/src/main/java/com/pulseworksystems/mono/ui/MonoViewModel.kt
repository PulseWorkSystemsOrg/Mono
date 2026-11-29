package com.pulseworksystems.mono.ui

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.pulseworksystems.mono.data.AudioPreferences
import com.pulseworksystems.mono.data.AudioRepository
import com.pulseworksystems.mono.data.AudioTrack
import com.pulseworksystems.mono.data.Playlist
import com.pulseworksystems.mono.data.PlaylistRepository
import com.pulseworksystems.mono.service.PlaybackService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MonoUiState(
    val tracks: List<AudioTrack> = emptyList(),
    val filteredTracks: List<AudioTrack> = emptyList(),
    val searchQuery: String = "",
    val currentTrack: AudioTrack? = null,
    val isPlaying: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val permissionGranted: Boolean = false,
    val isLoading: Boolean = true,
    val isFullPlayerExpanded: Boolean = false,
    // Playlist state
    val selectedTab: Int = 0, // 0 = Library, 1 = Playlists
    val playlists: List<Playlist> = emptyList(),
    val selectedPlaylist: Playlist? = null,
    val isCreatePlaylistDialogShown: Boolean = false,
    val isAddToPlaylistDialogShown: Boolean = false,
    val trackToAddToPlaylist: AudioTrack? = null
)

class MonoViewModel(
    private val context: Context,
    private val repository: AudioRepository = AudioRepository(context),
    private val preferences: AudioPreferences = AudioPreferences(context),
    private val playlistRepository: PlaylistRepository = PlaylistRepository(context)
) : ViewModel() {

    private val _uiState = MutableStateFlow(MonoUiState())
    val uiState: StateFlow<MonoUiState> = _uiState.asStateFlow()

    private var mediaControllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressUpdateJob: Job? = null

    init {
        initMediaController()
        loadPreferences()
        loadPlaylists()
    }

    private fun loadPlaylists() {
        val loaded = playlistRepository.getPlaylists()
        _uiState.update { state ->
            val updatedSelected = state.selectedPlaylist?.let { current ->
                loaded.find { it.id == current.id }
            }
            state.copy(playlists = loaded, selectedPlaylist = updatedSelected)
        }
    }

    fun setSelectedTab(tab: Int) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun createPlaylist(name: String) {
        val updated = playlistRepository.createPlaylist(name)
        _uiState.update { it.copy(playlists = updated, isCreatePlaylistDialogShown = false) }
    }

    fun deletePlaylist(id: String) {
        val updated = playlistRepository.deletePlaylist(id)
        _uiState.update { state ->
            val clearedDetail = if (state.selectedPlaylist?.id == id) null else state.selectedPlaylist
            state.copy(playlists = updated, selectedPlaylist = clearedDetail)
        }
    }

    fun openPlaylist(playlist: Playlist?) {
        _uiState.update { it.copy(selectedPlaylist = playlist) }
    }

    fun showCreatePlaylistDialog(show: Boolean) {
        _uiState.update { it.copy(isCreatePlaylistDialogShown = show) }
    }

    fun showAddToPlaylistDialog(show: Boolean, track: AudioTrack? = null) {
        _uiState.update { it.copy(isAddToPlaylistDialogShown = show, trackToAddToPlaylist = track) }
    }

    fun addTrackToPlaylist(playlistId: String, trackId: Long) {
        val updated = playlistRepository.addTrackToPlaylist(playlistId, trackId)
        _uiState.update { state ->
            val updatedSelected = state.selectedPlaylist?.let { updated.find { p -> p.id == it.id } }
            state.copy(
                playlists = updated,
                selectedPlaylist = updatedSelected,
                isAddToPlaylistDialogShown = false,
                trackToAddToPlaylist = null
            )
        }
    }

    fun createPlaylistAndAddTrack(name: String, trackId: Long) {
        val updatedPlaylists = playlistRepository.createPlaylist(name)
        val newPlaylist = updatedPlaylists.maxByOrNull { it.id } ?: updatedPlaylists.lastOrNull()
        if (newPlaylist != null) {
            val finalPlaylists = playlistRepository.addTrackToPlaylist(newPlaylist.id, trackId)
            _uiState.update { state ->
                val updatedSelected = state.selectedPlaylist?.let { finalPlaylists.find { p -> p.id == it.id } }
                state.copy(
                    playlists = finalPlaylists,
                    selectedPlaylist = updatedSelected,
                    isAddToPlaylistDialogShown = false,
                    trackToAddToPlaylist = null
                )
            }
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: Long) {
        val updated = playlistRepository.removeTrackFromPlaylist(playlistId, trackId)
        _uiState.update { state ->
            val updatedSelected = state.selectedPlaylist?.let { updated.find { p -> p.id == it.id } }
            state.copy(playlists = updated, selectedPlaylist = updatedSelected)
        }
    }

    fun moveTrackInPlaylist(playlistId: String, fromIndex: Int, toIndex: Int) {
        val updated = playlistRepository.reorderTracks(playlistId, fromIndex, toIndex)
        _uiState.update { state ->
            val updatedSelected = state.selectedPlaylist?.let { updated.find { p -> p.id == it.id } }
            state.copy(playlists = updated, selectedPlaylist = updatedSelected)
        }
    }

    fun playPlaylist(playlist: Playlist, startTrack: AudioTrack? = null) {
        val tracksInPlaylist = playlist.trackIds.mapNotNull { id -> _uiState.value.tracks.find { it.id == id } }
        if (tracksInPlaylist.isEmpty()) return

        val targetTrack = startTrack ?: tracksInPlaylist.first()
        _uiState.update { it.copy(currentTrack = targetTrack) }
        val player = controller ?: return

        val mediaItems = tracksInPlaylist.map { t ->
            MediaItem.Builder()
                .setMediaId(t.contentUri.toString())
                .setUri(t.contentUri)
                .setMediaMetadata(
                    androidx.media3.common.MediaMetadata.Builder()
                        .setTitle(t.title)
                        .setArtist(t.artist)
                        .setAlbumTitle(t.album)
                        .setArtworkUri(t.albumArtUri)
                        .build()
                )
                .build()
        }

        val startIndex = tracksInPlaylist.indexOf(targetTrack).coerceAtLeast(0)
        player.setMediaItems(mediaItems, startIndex, 0L)
        player.prepare()
        player.play()
    }

    private fun initMediaController() {
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        mediaControllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        mediaControllerFuture?.addListener({
            try {
                val controller = mediaControllerFuture?.get()
                this.controller = controller
                setupPlayerListener(controller)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, MoreExecutors.directExecutor())
    }

    private fun setupPlayerListener(player: MediaController?) {
        player?.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _uiState.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) {
                    startProgressTracker()
                } else {
                    stopProgressTracker()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    _uiState.update {
                        it.copy(
                            durationMs = player.duration.coerceAtLeast(0L),
                            isPlaying = player.isPlaying
                        )
                    }
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                mediaItem?.let { item ->
                    val uri = item.mediaId
                    val matchedTrack = _uiState.value.tracks.find { it.contentUri.toString() == uri }
                    if (matchedTrack != null) {
                        _uiState.update { it.copy(currentTrack = matchedTrack) }
                        savePlaybackState(matchedTrack, player.currentPosition)
                    }
                }
            }
        })
    }

    private fun loadPreferences() {
        _uiState.update {
            it.copy(
                shuffleEnabled = preferences.shuffleEnabled,
                repeatMode = preferences.repeatMode
            )
        }
    }

    fun onPermissionGranted() {
        _uiState.update { it.copy(permissionGranted = true, isLoading = true) }
        scanAudioFiles()
    }

    fun scanAudioFiles() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val files = repository.fetchAudioFiles()

            var initialTrack: AudioTrack? = null
            val savedId = preferences.lastTrackId
            val savedUri = preferences.lastTrackUri
            if (savedId != -1L) {
                initialTrack = files.find { it.id == savedId }
            }
            if (initialTrack == null && savedUri != null) {
                initialTrack = files.find { it.contentUri.toString() == savedUri }
            }

            _uiState.update { state ->
                val query = state.searchQuery
                val filtered = filterTracks(files, query)
                state.copy(
                    tracks = files,
                    filteredTracks = filtered,
                    currentTrack = initialTrack ?: files.firstOrNull(),
                    currentPositionMs = preferences.lastPositionMs,
                    isLoading = false
                )
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { state ->
            val filtered = filterTracks(state.tracks, query)
            state.copy(searchQuery = query, filteredTracks = filtered)
        }
    }

    private fun filterTracks(tracks: List<AudioTrack>, query: String): List<AudioTrack> {
        if (query.isBlank()) return tracks
        return tracks.filter {
            it.title.contains(query, ignoreCase = true) ||
            it.artist.contains(query, ignoreCase = true) ||
            it.album.contains(query, ignoreCase = true)
        }
    }

    fun playTrack(track: AudioTrack) {
        _uiState.update { it.copy(currentTrack = track) }
        val player = controller ?: return

        val mediaItems = _uiState.value.filteredTracks.map {
            MediaItem.Builder()
                .setMediaId(it.contentUri.toString())
                .setUri(it.contentUri)
                .setMediaMetadata(
                    androidx.media3.common.MediaMetadata.Builder()
                        .setTitle(it.title)
                        .setArtist(it.artist)
                        .setAlbumTitle(it.album)
                        .setArtworkUri(it.albumArtUri)
                        .build()
                )
                .build()
        }

        val startIndex = _uiState.value.filteredTracks.indexOf(track).coerceAtLeast(0)
        player.setMediaItems(mediaItems, startIndex, 0L)
        player.prepare()
        player.play()
    }

    fun addAndPlayPickedUri(uri: Uri) {
        viewModelScope.launch {
            val track = repository.getTrackFromUri(uri) ?: return@launch
            val updatedTracks = _uiState.value.tracks + track
            val updatedFiltered = filterTracks(updatedTracks, _uiState.value.searchQuery)

            _uiState.update {
                it.copy(
                    tracks = updatedTracks,
                    filteredTracks = updatedFiltered,
                    currentTrack = track
                )
            }

            val player = controller ?: return@launch
            val mediaItem = MediaItem.Builder()
                .setMediaId(track.contentUri.toString())
                .setUri(track.contentUri)
                .setMediaMetadata(
                    androidx.media3.common.MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .build()
                )
                .build()

            player.setMediaItem(mediaItem)
            player.prepare()
            player.play()
        }
    }

    fun togglePlayPause() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            val currentTrack = _uiState.value.currentTrack
            if (player.playbackState == Player.STATE_IDLE && currentTrack != null) {
                playTrack(currentTrack)
            } else {
                player.play()
            }
        }
    }

    fun skipNext() {
        controller?.seekToNextMediaItem()
    }

    fun skipPrevious() {
        controller?.seekToPreviousMediaItem()
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs)
        _uiState.update { it.copy(currentPositionMs = positionMs) }
    }

    fun toggleShuffle() {
        val player = controller ?: return
        val newShuffle = !player.shuffleModeEnabled
        player.shuffleModeEnabled = newShuffle
        preferences.shuffleEnabled = newShuffle
        _uiState.update { it.copy(shuffleEnabled = newShuffle) }
    }

    fun toggleRepeat() {
        val player = controller ?: return
        val nextMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        player.repeatMode = nextMode
        preferences.repeatMode = nextMode
        _uiState.update { it.copy(repeatMode = nextMode) }
    }

    fun setFullPlayerExpanded(expanded: Boolean) {
        _uiState.update { it.copy(isFullPlayerExpanded = expanded) }
    }

    private fun startProgressTracker() {
        progressUpdateJob?.cancel()
        progressUpdateJob = viewModelScope.launch {
            while (true) {
                controller?.let { player ->
                    if (player.isPlaying) {
                        _uiState.update {
                            it.copy(
                                currentPositionMs = player.currentPosition.coerceAtLeast(0L),
                                durationMs = player.duration.coerceAtLeast(0L)
                            )
                        }
                    }
                }
                delay(500)
            }
        }
    }

    private fun stopProgressTracker() {
        progressUpdateJob?.cancel()
        progressUpdateJob = null
    }

    private fun savePlaybackState(track: AudioTrack, positionMs: Long) {
        preferences.lastTrackId = track.id
        preferences.lastTrackUri = track.contentUri.toString()
        preferences.lastPositionMs = positionMs
    }

    override fun onCleared() {
        stopProgressTracker()
        mediaControllerFuture?.let {
            MediaController.releaseFuture(it)
        }
        super.onCleared()
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MonoViewModel(context) as T
        }
    }
}
