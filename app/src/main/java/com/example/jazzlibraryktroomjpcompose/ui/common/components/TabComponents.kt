package com.example.jazzlibraryktroomjpcompose.ui.common.components

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.jazzlibraryktroomjpcompose.presentation.player.PlayerViewModel
import com.example.jazzlibraryktroomjpcompose.presentation.player.PlaylistItem
import com.example.jazzlibraryktroomjpcompose.ui.common.util.extractYouTubeVideoId
import com.example.jazzlibraryktroomjpcompose.ui.main.MainTab
import com.example.jazzlibraryktroomjpcompose.ui.main.MainViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import com.example.jazzlibraryktroomjpcompose.ui.playlist.PlaylistIcon
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally

@Composable
fun TabText(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    count: Int,
    showCount: Boolean = true
) {
    val countAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(700.milliseconds)
        countAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2000)
        )
    }

    Column(
        modifier = Modifier
            .clickable { onClick() }
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface
        )
        if (showCount) {
            Text(
                text = count.toString(),
                modifier = Modifier.alpha(countAlpha.value),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )
        }
        else{
            Text(
                text = "",
                modifier = Modifier.alpha(countAlpha.value),
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )
        }
    }
}

@Composable
fun VideoStatsRow(
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    onTabSelected: (MainTab) -> Unit,
    onVideoTabClick: () -> Unit,
    onAlbumTabClick: () -> Unit,
    onReturnToPlayingCard: () -> Unit = {},
    viewModel: MainViewModel = hiltViewModel(),
    playerViewModel: PlayerViewModel = hiltViewModel()
) {
    val currentTab by viewModel.currentTab.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val filterState by viewModel.filterState.collectAsState()

    val currentFilterPath by viewModel.currentFilterPath.collectAsState()
    val currentFilterPathId by viewModel.currentFilterPathId.collectAsState()
    val currentAlbumId by viewModel.currentAlbumId.collectAsState()
    val currentAlbumSongs by viewModel.albumSongs.collectAsState()
    val playerUiState by playerViewModel.uiState.collectAsState()
    val playerSession by playerViewModel.playerSession.collectAsState()
    val isActiveCardVisible by playerViewModel.isActiveCardVisible.collectAsState()
    val enrichedHistory by viewModel.enrichedHistory.collectAsState()

    val videoCount = if (filterState.currentFilterPath.isEmpty()) uiState.videos.size else uiState.filteredVideos.size
    val artistCount = uiState.availableArtists.size
    val albumCount = uiState.filteredAlbums.size
    val historyCount = enrichedHistory.size

    val videos = if (filterState.currentFilterPath.isEmpty())
        uiState.videos else uiState.filteredVideos


    val canGoPrev = playerSession?.let { it.currentIndex > 0 } ?: false
    val canGoNext = playerSession?.let { it.currentIndex < it.playlist.size - 1 } ?: false

// isPlaying gated on isVisible so a stale isPlaying=true after closePlayer
// (which doesn't reset it) can never show the Pause icon with no loaded player.
    val isPlaying = playerUiState.isVisible && playerUiState.isPlaying
    val canPause  = playerUiState.isVisible && playerUiState.currentVideoId != null
    val canPlay   = videos.isNotEmpty() || canPause
    val canClose  = canPause   // Close enabled only when a video is loaded

    fun isVideoIndexVisible(index: Int): Boolean {
        return if (index in 0 until videos.size) {
            val visibleIndices = listState.layoutInfo.visibleItemsInfo.map { it.index }
            index in visibleIndices
        } else false
    }

    val loadFirstVideo: () -> Unit = {
        if (videos.isNotEmpty()) {
            val firstVideo = videos.first()
            val videoId = extractYouTubeVideoId(firstVideo.path)
            if (videoId != null) {
                val startInMiniMode = when {
                    currentTab != MainTab.VIDEOS -> true
                    else -> !isVideoIndexVisible(0)   // index 0 for first video
                }
                val playlist = videos.map { PlaylistItem.VideoItem(it) }
                val startIndex = 0
                playerViewModel.loadVideo(
                    videoId = videoId,
                    cardId = firstVideo.locationId,
                    currentFilterPath = currentFilterPath,
                    startInMiniMode = startInMiniMode,
                    mediaDbId = firstVideo.id,
                    filterPathId = currentFilterPathId,
                    typeOfMedia = 0,
                    playlist = playlist,
                    startIndex = startIndex
                )
            }
        }
    }


    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Tab row (unchanged)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TabText(
                text = "Videos",
                selected = currentTab == MainTab.VIDEOS,
                onClick = {
                    onTabSelected(MainTab.VIDEOS)
                    if (currentTab == MainTab.VIDEOS) {  // already on Videos tab
                        onVideoTabClick()
                    }
                },
                count = videoCount
            )
//            * ALBUMS TAB BUTTON HIDDEN FOR v1.0.0 GOOGLE PLAY RELEASE
//            * ============================================================
//            * The button is removed from the tab row entirely.
//            * Album screen, models, sync, and navigation are preserved.
//            * Restore by uncommenting the block below.
//            * ============================================================
//            TabText(
//                text = "Albums",
//                selected = currentTab == MainTab.ALBUMS,
//                onClick = {
//                    onTabSelected(MainTab.ALBUMS)
//                    if (currentTab == MainTab.ALBUMS) {
//                        onAlbumTabClick()
//                    }
//                },
//                count = albumCount   // placeholder count, you can replace later
//            )
            TabText(
                text = "Artists",
                selected = currentTab == MainTab.ARTISTS,
                onClick = { onTabSelected(MainTab.ARTISTS) },
                count = artistCount
            )
            TabText(
                text = "History",
                selected = currentTab == MainTab.HISTORY,
                onClick = { onTabSelected(MainTab.HISTORY) },
                count = historyCount,
                showCount = false
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PlayerControlCard(
                isPlaying  = isPlaying,
                isExpanded = playerUiState.isVisible,
                canPlay    = canPlay,
                canGoPrev  = canGoPrev,
                canGoNext  = canGoNext,
                canClose   = canClose,
                onPlayPause = {
                    when {
                        canPause -> playerViewModel.togglePlayPause()
                        else     -> loadFirstVideo()
                    }
                },
                onPrevious = {
                    val shouldStartInMini = when {
                        currentTab != MainTab.ARTISTS -> true
                        else -> !isActiveCardVisible
                    }
                    playerViewModel.previousVideo(shouldStartInMini)
                },
                onNext = {
                    val shouldStartInMini = when {
                        currentTab != MainTab.ARTISTS -> true
                        else -> !isActiveCardVisible
                    }
                    playerViewModel.nextVideo(shouldStartInMini)
                },
                onClose = { playerViewModel.closePlayer(viewModel.currentFilterPathId.value) }
            )

            IconToggleButton(
                checked = currentTab == MainTab.PLAYLISTS,
                onCheckedChange = { checked ->
                    if (checked) onTabSelected(MainTab.PLAYLISTS)
                    else onTabSelected(viewModel.tabBeforePlaylists)
                }
            ) {
                Icon(
                    imageVector = PlaylistIcon,
                    contentDescription = if (currentTab == MainTab.PLAYLISTS) "Close playlists"
                    else "Open playlists",
                    tint = if (currentTab == MainTab.PLAYLISTS) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Compact rounded card holding Play/Pause, Previous, Next, Close.
 * Card tint matches VideoCard: Card defaults → CardDefaults.cardColors().containerColor.
 * No dividers: Box+clickable gives the ripple, disabled suppresses ripple + click.
 */
@Composable
private fun PlayerControlCard(
    isPlaying: Boolean,
    isExpanded: Boolean,
    canPlay: Boolean,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    canClose: Boolean,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = CardDefaults.cardColors().containerColor.copy(alpha = 0.45f),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Left group: X, <, >. Collapses horizontally when player is closed.
            // Anchored at End so the Close (X) disappears first, then <, then > —
            // matching "collapse from left to right". Play stays put on the right.
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandHorizontally(expandFrom = Alignment.End) + fadeIn(),
                exit  = shrinkHorizontally(shrinkTowards = Alignment.End) + fadeOut()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ControlIcon(Icons.Default.Close,        "Close",    canClose,  onClose)
                    ControlIcon(Icons.Default.SkipPrevious, "Previous", canGoPrev, onPrevious)
                    ControlIcon(Icons.Default.SkipNext,     "Next",     canGoNext, onNext)
                }
            }

            // Play/Pause always visible — the "collapsed pill" is just this one icon.
            ControlIcon(
                icon = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                description = if (isPlaying) "Pause" else "Play",
                enabled = canPlay,
                onClick = onPlayPause
            )
        }
    }
}

/**
 * Mini-player-style control: 36dp Box, 24dp Icon, 8dp corner clip so the
 * ripple stays inside a rounded footprint. Disabled: no ripple, no click,
 * 38% alpha tint (same alpha as MiniPlayerControl in MainScreen.kt).
 */
@Composable
private fun ControlIcon(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f)
        )
    }
}