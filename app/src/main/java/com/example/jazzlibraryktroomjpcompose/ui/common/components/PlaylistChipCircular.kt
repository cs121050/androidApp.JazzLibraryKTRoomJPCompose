package com.example.jazzlibraryktroomjpcompose.ui.common.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.jazzlibraryktroomjpcompose.ui.playlist.PlaylistIcon
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import com.example.jazzlibraryktroomjpcompose.ui.playlist.PlaylistIconBalanced

/**
 * Circular playlist chip — always circular (icon only), regardless of how many
 * playlists the video belongs to. Matches the shape used on video cards when
 * count == 1. Intended for mini player and fullscreen player controls, where
 * the narrow column precludes the wider pill shape.
 */
@Composable
fun PlaylistChipCircular(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = CardDefaults.cardColors().containerColor.copy(alpha = 0.0f),
        modifier = modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier.padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                PlaylistIconBalanced,
                contentDescription = "In playlists",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}