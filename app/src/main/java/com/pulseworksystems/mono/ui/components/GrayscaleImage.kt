package com.pulseworksystems.mono.ui.components

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.pulseworksystems.mono.ui.theme.DarkCharcoal
import com.pulseworksystems.mono.ui.theme.HairlineBorder
import com.pulseworksystems.mono.ui.theme.PureWhite

@Composable
fun GrayscaleAlbumArt(
    albumArtUri: Uri?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    cornerRadius: Dp = 8.dp
) {
    val grayscaleFilter = ColorFilter.colorMatrix(
        ColorMatrix().apply { setToSaturation(0f) }
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(DarkCharcoal)
            .border(1.dp, HairlineBorder, RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        if (albumArtUri != null) {
            SubcomposeAsyncImage(
                model = albumArtUri,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                colorFilter = grayscaleFilter,
                modifier = Modifier.fillMaxSize(),
                error = {
                    FallbackArtworkIcon(size = size)
                },
                loading = {
                    FallbackArtworkIcon(size = size)
                }
            )
        } else {
            FallbackArtworkIcon(size = size)
        }
    }
}

@Composable
private fun FallbackArtworkIcon(size: Dp) {
    Icon(
        imageVector = Icons.Default.MusicNote,
        contentDescription = "Default Music Icon",
        tint = PureWhite.copy(alpha = 0.7f),
        modifier = Modifier.size(size * 0.45f)
    )
}
