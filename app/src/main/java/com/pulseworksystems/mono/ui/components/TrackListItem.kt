package com.pulseworksystems.mono.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pulseworksystems.mono.data.AudioTrack
import com.pulseworksystems.mono.ui.theme.DarkCharcoal
import com.pulseworksystems.mono.ui.theme.GrayTextMuted
import com.pulseworksystems.mono.ui.theme.GrayTextSecondary
import com.pulseworksystems.mono.ui.theme.HairlineBorder
import com.pulseworksystems.mono.ui.theme.PureBlack
import com.pulseworksystems.mono.ui.theme.PureWhite

@Composable
fun TrackListItem(
    track: AudioTrack,
    index: Int,
    isSelected: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onAddToPlaylist: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (isSelected) DarkCharcoal else PureBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Index number or Playing Indicator
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .clickable(onClick = onClick),
                contentAlignment = Alignment.CenterStart
            ) {
                if (isSelected) {
                    MonoWaveformVisualizer(
                        isPlaying = isPlaying,
                        modifier = Modifier.size(width = 24.dp, height = 18.dp),
                        barCount = 4,
                        height = 18.dp
                    )
                } else {
                    Text(
                        text = String.format("%02d", index + 1),
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = GrayTextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Grayscale Thumbnail
            GrayscaleAlbumArt(
                albumArtUri = track.albumArtUri,
                contentDescription = track.title,
                size = 44.dp,
                cornerRadius = 6.dp
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Track details (clickable to play)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onClick)
            ) {
                Text(
                    text = track.title,
                    fontSize = 15.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${track.artist}  •  ${track.album}",
                    fontSize = 12.sp,
                    color = if (isSelected) PureWhite.copy(alpha = 0.8f) else GrayTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Add to Playlist Button
            IconButton(
                onClick = onAddToPlaylist,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlaylistAdd,
                    contentDescription = "Add to Playlist",
                    tint = GrayTextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Duration
            Text(
                text = track.formattedDuration,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                color = GrayTextMuted
            )
        }

        HorizontalDivider(
            color = HairlineBorder,
            thickness = 0.5.dp
        )
    }
}
