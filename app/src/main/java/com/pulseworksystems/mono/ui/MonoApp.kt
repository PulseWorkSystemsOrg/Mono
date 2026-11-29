package com.pulseworksystems.mono.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulseworksystems.mono.ui.components.AddToPlaylistDialog
import com.pulseworksystems.mono.ui.components.CreatePlaylistDialog
import com.pulseworksystems.mono.ui.components.MiniPlayer
import com.pulseworksystems.mono.ui.components.NowPlayingScreen
import com.pulseworksystems.mono.ui.components.PermissionRequestView
import com.pulseworksystems.mono.ui.components.PlaylistDetailScreen
import com.pulseworksystems.mono.ui.components.PlaylistOverviewScreen
import com.pulseworksystems.mono.ui.components.TrackListItem
import com.pulseworksystems.mono.ui.theme.DarkCharcoal
import com.pulseworksystems.mono.ui.theme.GrayTextMuted
import com.pulseworksystems.mono.ui.theme.GrayTextSecondary
import com.pulseworksystems.mono.ui.theme.HairlineBorder
import com.pulseworksystems.mono.ui.theme.PureBlack
import com.pulseworksystems.mono.ui.theme.PureWhite

@Composable
fun MonoApp(
    viewModel: MonoViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Document picker for selecting individual MP3 files
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            try {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}
            viewModel.addAndPlayPickedUri(it)
        }
    }

    // Permissions launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val audioGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions[Manifest.permission.READ_MEDIA_AUDIO] == true
        } else {
            permissions[Manifest.permission.READ_EXTERNAL_STORAGE] == true
        }
        if (audioGranted) {
            viewModel.onPermissionGranted()
        }
    }

    LaunchedEffect(Unit) {
        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.checkSelfPermission(Manifest.permission.READ_MEDIA_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }

        if (hasPermission) {
            viewModel.onPermissionGranted()
        }
    }

    fun requestPermissions() {
        val permissionsToRequest = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionsToRequest.add(Manifest.permission.READ_MEDIA_AUDIO)
            permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        permissionLauncher.launch(permissionsToRequest.toTypedArray())
    }

    Scaffold(
        containerColor = PureBlack
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (!uiState.permissionGranted) {
                PermissionRequestView(
                    onRequestPermission = { requestPermissions() },
                    onPickFileManually = { documentPickerLauncher.launch(arrayOf("audio/*", "audio/mpeg")) }
                )
            } else {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Header Bar with Tabs (Library vs Playlists)
                    HeaderBar(
                        searchQuery = uiState.searchQuery,
                        selectedTab = uiState.selectedTab,
                        onTabSelected = viewModel::setSelectedTab,
                        onSearchQueryChange = viewModel::onSearchQueryChange,
                        onOpenFilePicker = { documentPickerLauncher.launch(arrayOf("audio/*", "audio/mpeg")) },
                        onClearSearch = {
                            viewModel.onSearchQueryChange("")
                            keyboardController?.hide()
                        }
                    )

                    // Content based on selected tab
                    if (uiState.selectedTab == 0) {
                        // Library Track List
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${uiState.filteredTracks.size} TRACKS FOUND",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = GrayTextSecondary,
                                letterSpacing = 1.sp
                            )

                            Text(
                                text = if (uiState.isPlaying) "STATUS // PLAYING" else "STATUS // IDLE",
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = GrayTextMuted
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            if (uiState.isLoading) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = PureWhite)
                                }
                            } else if (uiState.filteredTracks.isEmpty()) {
                                EmptyTrackState(
                                    onOpenFilePicker = { documentPickerLauncher.launch(arrayOf("audio/*", "audio/mpeg")) }
                                )
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(bottom = if (uiState.currentTrack != null) 80.dp else 16.dp)
                                ) {
                                    itemsIndexed(
                                        items = uiState.filteredTracks,
                                        key = { _, track -> track.id }
                                    ) { index, track ->
                                        val isSelected = uiState.currentTrack?.id == track.id
                                        TrackListItem(
                                            track = track,
                                            index = index,
                                            isSelected = isSelected,
                                            isPlaying = isSelected && uiState.isPlaying,
                                            onClick = { viewModel.playTrack(track) },
                                            onAddToPlaylist = { viewModel.showAddToPlaylistDialog(true, track) }
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Playlists Tab
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            if (uiState.selectedPlaylist != null) {
                                PlaylistDetailScreen(
                                    playlist = uiState.selectedPlaylist!!,
                                    allTracks = uiState.tracks,
                                    currentTrack = uiState.currentTrack,
                                    isPlaying = uiState.isPlaying,
                                    onBack = { viewModel.openPlaylist(null) },
                                    onPlayPlaylist = { viewModel.playPlaylist(uiState.selectedPlaylist!!) },
                                    onPlayTrack = { track -> viewModel.playPlaylist(uiState.selectedPlaylist!!, track) },
                                    onRemoveTrack = { trackId -> viewModel.removeTrackFromPlaylist(uiState.selectedPlaylist!!.id, trackId) },
                                    onMoveTrack = { from, to -> viewModel.moveTrackInPlaylist(uiState.selectedPlaylist!!.id, from, to) },
                                    onAddSongsClick = {
                                        viewModel.setSelectedTab(0)
                                    }
                                )
                            } else {
                                PlaylistOverviewScreen(
                                    playlists = uiState.playlists,
                                    allTracks = uiState.tracks,
                                    currentPlayingTrack = uiState.currentTrack,
                                    isPlaying = uiState.isPlaying,
                                    onPlaylistClick = { viewModel.openPlaylist(it) },
                                    onCreatePlaylist = { viewModel.showCreatePlaylistDialog(true) },
                                    onDeletePlaylist = { viewModel.deletePlaylist(it) },
                                    onPlayPlaylist = { viewModel.playPlaylist(it) }
                                )
                            }
                        }
                    }
                }

                // Dialogs
                if (uiState.isCreatePlaylistDialogShown) {
                    CreatePlaylistDialog(
                        onDismiss = { viewModel.showCreatePlaylistDialog(false) },
                        onCreate = { name -> viewModel.createPlaylist(name) }
                    )
                }

                if (uiState.isAddToPlaylistDialogShown && uiState.trackToAddToPlaylist != null) {
                    AddToPlaylistDialog(
                        playlists = uiState.playlists,
                        track = uiState.trackToAddToPlaylist,
                        onDismiss = { viewModel.showAddToPlaylistDialog(false, null) },
                        onSelectPlaylist = { playlistId ->
                            viewModel.addTrackToPlaylist(playlistId, uiState.trackToAddToPlaylist!!.id)
                        },
                        onCreateNewAndAdd = { newName ->
                            viewModel.createPlaylistAndAddTrack(newName, uiState.trackToAddToPlaylist!!.id)
                        }
                    )
                }

                // Mini Player Anchored at Bottom
                if (uiState.currentTrack != null && !uiState.isFullPlayerExpanded) {
                    AnimatedVisibility(
                        visible = true,
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut(),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        MiniPlayer(
                            track = uiState.currentTrack!!,
                            isPlaying = uiState.isPlaying,
                            currentPositionMs = uiState.currentPositionMs,
                            durationMs = uiState.durationMs,
                            onPlayPauseToggle = viewModel::togglePlayPause,
                            onSkipNext = viewModel::skipNext,
                            onOpenFullPlayer = { viewModel.setFullPlayerExpanded(true) }
                        )
                    }
                }

                // Full Screen Now Playing Screen
                AnimatedVisibility(
                    visible = uiState.isFullPlayerExpanded,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut()
                ) {
                    NowPlayingScreen(
                        track = uiState.currentTrack,
                        isPlaying = uiState.isPlaying,
                        currentPositionMs = uiState.currentPositionMs,
                        durationMs = uiState.durationMs,
                        shuffleEnabled = uiState.shuffleEnabled,
                        repeatMode = uiState.repeatMode,
                        onPlayPauseToggle = viewModel::togglePlayPause,
                        onSkipPrevious = viewModel::skipPrevious,
                        onSkipNext = viewModel::skipNext,
                        onSeekTo = viewModel::seekTo,
                        onToggleShuffle = viewModel::toggleShuffle,
                        onToggleRepeat = viewModel::toggleRepeat,
                        onCollapse = { viewModel.setFullPlayerExpanded(false) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderBar(
    searchQuery: String,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onOpenFilePicker: () -> Unit,
    onClearSearch: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkCharcoal)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "MONO // PLAYER",
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp,
                    color = PureWhite
                )
            }

            IconButton(onClick = onOpenFilePicker) {
                Icon(
                    imageVector = Icons.Default.FolderOpen,
                    contentDescription = "Pick Storage File",
                    tint = PureWhite
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tabs Row (Library vs Playlists)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TabButton(
                title = "LIBRARY",
                isSelected = selectedTab == 0,
                onClick = { onTabSelected(0) },
                modifier = Modifier.weight(1f)
            )
            TabButton(
                title = "PLAYLISTS",
                isSelected = selectedTab == 1,
                onClick = { onTabSelected(1) },
                modifier = Modifier.weight(1f)
            )
        }

        // Search Bar (Only shown on Library tab)
        if (selectedTab == 0) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(PureBlack, RoundedCornerShape(8.dp))
                    .border(1.dp, HairlineBorder, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = GrayTextSecondary,
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search title, artist, album...",
                                fontSize = 12.sp,
                                color = GrayTextMuted
                            )
                        }

                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            cursorBrush = SolidColor(PureWhite),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = PureWhite,
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Default
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onClearSearch() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = onClearSearch,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear search",
                                tint = GrayTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabButton(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .background(if (isSelected) PureWhite else PureBlack, RoundedCornerShape(6.dp))
            .border(1.dp, if (isSelected) PureWhite else HairlineBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = if (isSelected) PureBlack else GrayTextSecondary
        )
    }
}

@Composable
private fun EmptyTrackState(
    onOpenFilePicker: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.MusicNote,
                contentDescription = null,
                tint = GrayTextMuted,
                modifier = Modifier.size(64.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "NO MP3 FILES FOUND",
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = GrayTextSecondary,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Make sure local MP3 files are saved on device storage or pick a file manually.",
                fontSize = 12.sp,
                color = GrayTextMuted,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = onOpenFilePicker,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkCharcoal,
                    contentColor = PureWhite
                ),
                border = BorderStroke(1.dp, HairlineBorder),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SELECT MP3 FILE",
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite
                    )
                }
            }
        }
    }
}
