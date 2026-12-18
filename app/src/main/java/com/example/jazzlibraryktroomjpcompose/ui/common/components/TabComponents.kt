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
    val isPlayerVisible by viewModel.isPlayerVisible.collectAsState()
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
    val canClose = playerSession?.playlist?.isNotEmpty() == true

    val isVideoPlaying = playerUiState.isVisible && playerUiState.currentVideoId != null
    val controlsAccessible = isPlayerVisible && isVideoPlaying

    val pagerState = rememberPagerState(
        initialPage = if (controlsAccessible) 1 else 2,
        pageCount = { 3 }
    )
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    // Type of media: null by default, becomes 0 when (page 0 or 1) are visible
    var currentTypeOfMedia by remember { mutableStateOf<Int?>(null) }

// --- Pager bookkeeping ----------------------------------------------------
// Last page the pager settled on, so we can detect a 2 -> 1 transition.
    var lastSettledPage by remember { mutableIntStateOf(pagerState.settledPage) }

// When the pager is moved programmatically (playback started, player closed,
// playback hidden), we set the target page here. The settled-page effect will
// consume it and skip the "start playback" branch. This is what prevents the
// programmatic move in (iii) from triggering the swipe-in effect in (i).
    var pendingProgrammaticTarget by remember { mutableStateOf<Int?>(null) }


// (ii) + (iii): when the player state flips, move the pager programmatically.
// Mark the move so the settled-page effect knows not to treat it as a swipe.
    LaunchedEffect(controlsAccessible) {
        if (controlsAccessible) {
            // (iii) Playback became accessible: move to page 1, but do not
            // let this count as a user swipe for the auto-start effect.
            if (pagerState.currentPage != 1) {
                pendingProgrammaticTarget = 1
                pagerState.animateScrollToPage(1)
            }
        } else {
            // (ii) Controls are not accessible (player closed / hidden):
            // return to page 2. Snap, don't animate, so we never pass through 1.
            if (pagerState.currentPage != 2) {
                pendingProgrammaticTarget = 2
                pagerState.scrollToPage(2)
            }
        }
    }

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

    // (i) Start playback only when the user swipes from page 2 -> page 1.
// This effect is keyed on settledPage (not currentPage) so the decision
// matches the value being read.
    LaunchedEffect(pagerState.settledPage) {
        val settled = pagerState.settledPage

        // Consume any pending programmatic move first.
        if (settled == pendingProgrammaticTarget) {
            pendingProgrammaticTarget = null
            lastSettledPage = settled
            return@LaunchedEffect
        }

        // A genuine settle. Only fire the auto-start on 2 -> 1.
        if (settled == 1 && lastSettledPage == 2) {
            val nothingPlaying = !playerUiState.isVisible
            if (nothingPlaying) {
                when (currentTab) {
                    MainTab.VIDEOS,
                    MainTab.ARTISTS -> if (videos.isNotEmpty()) loadFirstVideo()
                    // Albums branch stays commented out as before.
                    else -> if (videos.isNotEmpty()) loadFirstVideo() // History
                }
            }
        }

        lastSettledPage = settled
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

        // Pager area (controls / minimise)
        // Width = widest page's content. Widest page has 3 IconButtons (48dp each).
        // Page 0 (Share/Cast/Back) and Page 1 (Prev/Next/Close) both use 3 buttons.
        // Page 2 (toggle) uses 1 button — it will sit at the right edge of the same slot.
        val pagerControlsWidth = 180.dp   // the fixed width of the page 0 and 1
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = true,
            modifier = Modifier.width(pagerControlsWidth)
        ) { page ->
            when (page) {
                0 -> {
                    // Extra controls (share, cast, back)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = {
                            Toast.makeText(context, "Share - to be implemented", Toast.LENGTH_SHORT)
                                .show()
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Share")
                        }
                        IconButton(onClick = {
                            Toast.makeText(context, "Cast - to be implemented", Toast.LENGTH_SHORT)
                                .show()
                        }) {
                            Icon(Icons.Default.Cast, contentDescription = "Cast")
                        }
                        IconButton(onClick = { onReturnToPlayingCard() }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    }
                }

                1 -> {
                    val currentType = playerUiState.currentTypeOfMedia
                    val isAlbumMode = currentType == 1

                    // Determine if previous/next are possible (reuse your existing logic)


                    Row(modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End) {
                        // Previous button
                        IconButton(
                            onClick = {
                                val shouldStartInMini = when {
                                    currentTab != MainTab.ARTISTS -> true
                                    else -> !isActiveCardVisible   // visibility of the active card (original album)
                                }
                                playerViewModel.previousVideo(shouldStartInMini)
                            },
                            enabled = canGoPrev
                        ) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Previous")
                        }

                        // Next button
                        IconButton(
                            onClick = {
                                val shouldStartInMini = when {
                                    currentTab != MainTab.ARTISTS -> true
                                    else -> !isActiveCardVisible   // visibility of the active card (original album)
                                }

                                playerViewModel.nextVideo(shouldStartInMini)
                                // and similarly for previous
                            },
                            enabled = canGoNext
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next")
                        }

                        // Close button (unchanged)
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    playerViewModel.closePlayer(viewModel.currentFilterPathId.value)
                                    currentTypeOfMedia = null
                                }
                            },
                            enabled = canClose
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }
                }

                2 -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconToggleButton(
                            checked = currentTab == MainTab.PLAYLISTS,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    onTabSelected(MainTab.PLAYLISTS)
                                } else {
                                    // Return to whatever tab was active before entering PLAYLISTS.
                                    onTabSelected(viewModel.tabBeforePlaylists)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = PlaylistIcon,
                                contentDescription = if (currentTab == MainTab.PLAYLISTS) {
                                    "Close playlists"
                                } else {
                                    "Open playlists"
                                },
                                tint = if (currentTab == MainTab.PLAYLISTS) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
