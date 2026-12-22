package com.example.jazzlibraryktroomjpcompose.ui.common.player

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.jazzlibraryktroomjpcompose.presentation.player.PlayerViewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.example.jazzlibraryktroomjpcompose.ui.common.components.PlaylistChipCircular

private const val PLAYER_CARD_MIN_VISIBLE_FRACTION = 0.2f

@Composable
fun FullscreenControlsColumn(
    onClose: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    hasPlaylists: Boolean,
    onPlaylistClick: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    @Composable
    fun Control(
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        desc: String,
        onClick: () -> Unit,
        enabled: Boolean = true
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clickable(
                    enabled = enabled,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = desc,
                modifier = Modifier.size(25.dp),
                tint = MaterialTheme.colorScheme.onSurface.copy(
                    alpha = if (enabled) 1f else 0.38f
                )
            )
        }
    }

    Column(
        modifier = modifier
            .width(36.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant)
        .padding(top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top-right group: Close / Back
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp) ){
            Control(Icons.Default.Close, "Close", onClose)
            //Control(Icons.Default.ArrowBack, "Back", onBack)
            if (hasPlaylists) {
                var chipPos by remember { mutableStateOf(Offset.Zero) }
                PlaylistChipCircular(
                    onClick = { onPlaylistClick(chipPos) },
                    modifier = Modifier.onGloballyPositioned { chipPos = it.positionInRoot() }
                )
            }
        }
        // Bottom-right group: Previous / Next
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp) ) {
            Control(Icons.Default.SkipPrevious, "Previous video", onPrevious, enabled = canGoPrevious)
            Control(Icons.Default.SkipNext, "Next video", onNext, enabled = canGoNext)
        }
    }
}

@Composable
fun PlayerCardVisibilityMonitor(
    listState: LazyListState,
    activeCardId: String?,
    playerViewModel: PlayerViewModel
) {
    LaunchedEffect(listState, activeCardId) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val activeItem = activeCardId?.let { cardId ->
                layoutInfo.visibleItemsInfo.firstOrNull {
                    it.key.toString() == cardId
                }
            }

            val visiblePixels = activeItem?.let { item ->
                (
                        minOf(item.offset + item.size, layoutInfo.viewportEndOffset) -
                                maxOf(item.offset, layoutInfo.viewportStartOffset)
                        ).coerceAtLeast(0)
            } ?: 0

            activeItem != null &&
                    activeItem.size > 0 &&
                    visiblePixels.toFloat() / activeItem.size >
                    PLAYER_CARD_MIN_VISIBLE_FRACTION
        }.collect { isVisible ->
            playerViewModel.onCardVisibilityChanged(isVisible)
        }
    }
}