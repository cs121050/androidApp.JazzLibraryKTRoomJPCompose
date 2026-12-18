package com.example.jazzlibraryktroomjpcompose.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.jazzlibraryktroomjpcompose.domain.models.FilterPath
import com.example.jazzlibraryktroomjpcompose.domain.models.Video
import com.example.jazzlibraryktroomjpcompose.presentation.player.PlayerStableState
import com.example.jazzlibraryktroomjpcompose.presentation.player.PlayerViewModel
import com.example.jazzlibraryktroomjpcompose.ui.common.components.FilterPathChip
import com.example.jazzlibraryktroomjpcompose.ui.common.components.SearchChip
import com.example.jazzlibraryktroomjpcompose.ui.common.player.PlayerCardVisibilityMonitor
import com.example.jazzlibraryktroomjpcompose.ui.common.util.extractYouTubeVideoId
import com.example.jazzlibraryktroomjpcompose.ui.common.util.formatDate
import com.example.jazzlibraryktroomjpcompose.ui.common.util.getStartOfDay
import com.example.jazzlibraryktroomjpcompose.ui.main.MainViewModel
import com.example.jazzlibraryktroomjpcompose.ui.theme.Dimens
import com.example.jazzlibraryktroomjpcompose.ui.playlist.PlaylistIcon
import android.widget.Toast
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.example.jazzlibraryktroomjpcompose.ui.playlist.PlaylistCardSegment
import com.example.jazzlibraryktroomjpcompose.ui.playlist.playlistCardOutline
import com.example.jazzlibraryktroomjpcompose.ui.playlist.playlistVideoRowBackground
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.compositeOver
import com.example.jazzlibraryktroomjpcompose.ui.playlist.CardCorner

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.compositeOver
import com.example.jazzlibraryktroomjpcompose.ui.playlist.CardCorner
import com.example.jazzlibraryktroomjpcompose.ui.playlist.drawSegmentOutline

@Composable
fun HistoryContent(
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    viewModel: MainViewModel = hiltViewModel(),
    playerViewModel: PlayerViewModel = hiltViewModel(),
    onHeaderLongPress: (MainViewModel.HistoryGroupItem, Offset) -> Unit = { _, _ -> },
    onVideoLongPress: (Video, Offset) -> Unit = { _, _ -> },
    onRefresh: () -> Unit
) {
    val enrichedHistory by viewModel.enrichedHistory.collectAsState()
    val context = LocalContext.current

    val playerUiState by playerViewModel.stableState.collectAsState()


    val rawCurrentPlayingDbId by playerViewModel.currentVideoDbIdState.collectAsState()
    val activeCardId = playerUiState.activeCardId

    val currentPlayingDbId = if (activeCardId != null) rawCurrentPlayingDbId else null
    val isPlayerVisible by viewModel.isPlayerVisible.collectAsState()

    val currentFilterPathId by viewModel.currentFilterPathId.collectAsState()

    // Load data when this screen appears
    LaunchedEffect(Unit) {
        viewModel.loadEnrichedHistory()
        playerViewModel.videoChangedEvent.collect {
            viewModel.loadEnrichedHistory()
        }
    }

    // Group by date (today, yesterday, older)
    val groupedByDate = remember(enrichedHistory) {
        val now = System.currentTimeMillis()
        val todayStart = getStartOfDay(now)
        val yesterdayStart = todayStart - 24 * 60 * 60 * 1000L
        enrichedHistory.groupBy { item ->
            when {
                item.timestamp >= todayStart -> "Today"
                item.timestamp >= yesterdayStart -> "Yesterday"
                else -> formatDate(item.timestamp)
            }
        }.toList().sortedByDescending { (key, _) ->
            when (key) {
                "Today" -> 3
                "Yesterday" -> 2
                else -> 1
            }
        }
    }

    // --- Sliding filter bar (collapsible) ---
    val filterBarHeightPx = remember { mutableIntStateOf(0) }
    var filterBarOffset by remember { mutableFloatStateOf(0f) }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                val newOffset = (filterBarOffset + delta).coerceIn(
                    -filterBarHeightPx.intValue.toFloat(),
                    0f
                )
                val consumed = newOffset - filterBarOffset
                filterBarOffset = newOffset
                return Offset(0f, consumed)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
    ) {

        // History List
        LazyColumn(
            state = listState,   // ADD THIS
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            groupedByDate.forEach { (date, items) ->
                item {
                    Text(
                        text = date,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                items(items) { historyItem ->
                    HistoryCard(
                        item = historyItem,
                        currentPlayingDbId = currentPlayingDbId,
                        currentFilterPathId = currentFilterPathId,
                        isPlayerVisible = isPlayerVisible,
                        onFilterPathClick = {
                            if (historyItem.filterPaths.any { it.isDeletedPlaylist }) {
                                Toast.makeText(
                                    context,
                                    "This playlist has been deleted",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                viewModel.restoreFilterPathFromGroupItem(historyItem)
                            }
                        },
                        onHeaderLongPress = { offset -> onHeaderLongPress(historyItem, offset) },
                        onVideoLongPress = onVideoLongPress,
                        onVideoClick = { video ->
                            // Play video in mini mode without changing filter path
                            val youtubeId = extractYouTubeVideoId(video.path)
                            if (youtubeId != null) {
                                playerViewModel.loadVideo(
                                    videoId = youtubeId,
                                    cardId = video.locationId,
                                    currentFilterPath = null, // keep current filter
                                    startInMiniMode = true,
                                    mediaDbId = video.id,
                                    filterPathId = null, // no filter path change
                                    typeOfMedia = null
                                )
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

            }
            // Add spacer at bottom
            item {
                Spacer(modifier = Modifier.height(220.dp))
            }
        }

        PlayerCardVisibilityMonitor(
            listState = listState,
            activeCardId = playerUiState.activeCardId,
            playerViewModel = playerViewModel
        )

    }
}

@Composable
fun HistoryCard(
    item: MainViewModel.HistoryGroupItem,
    isPlayerVisible: Boolean,
    currentPlayingDbId: Int?,
    onFilterPathClick: () -> Unit,
    currentFilterPathId: Int?,
    onVideoClick: (Video) -> Unit,
    onVideoLongPress: (Video, Offset) -> Unit,
    onHeaderLongPress: (Offset) -> Unit
) {
    val context = LocalContext.current
    val isCurrentFilterPath = item.filterPathId == currentFilterPathId
    var headerRootPosition by remember { mutableStateOf(Offset.Zero) }

    val colors = MaterialTheme.colorScheme
    val base = CardDefaults.cardColors().containerColor
    val shape = RoundedCornerShape(CardCorner)

    val container by animateColorAsState(
        targetValue = if (isCurrentFilterPath)
            colors.primary.copy(alpha = 0.04f).compositeOver(base)
        else base,
        animationSpec = tween(200),
        label = "historyCardContainer"
    )
    val outlineAlpha by animateFloatAsState(
        targetValue = if (isCurrentFilterPath) 1f else 0f,
        animationSpec = tween(200),
        label = "historyCardOutline"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .background(container, shape)
            .drawBehind {
                if (outlineAlpha > 0f) {
                    drawSegmentOutline(
                        first = true,
                        last = true,
                        radius = CardCorner.toPx(),
                        stroke = 1.5.dp.toPx(),
                        color = colors.primary.copy(alpha = outlineAlpha)
                    )
                }
            }
    ) {
        Column {
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { headerRootPosition = it.positionInRoot() }
                        .pointerInput(item.filterPathId) {
                            detectTapGestures(
                                onTap = { onFilterPathClick() },
                                onLongPress = { local -> onHeaderLongPress(headerRootPosition + local) }
                            )
                        }
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (item.filterPaths.isEmpty()) {
                        // Dimmed "No Filter" chip
                        Box(
                            modifier = Modifier
                                .wrapContentWidth()
                                .clip(RoundedCornerShape(Dimens.chipRoundedCorner))
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 1f)
                                )
                                .padding(
                                    horizontal = Dimens.chiptextHorizontalPadding,
                                    vertical = 6.dp
                                )
                        ) {
                            Text(
                                text = "  *  ",
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        item.filterPaths.forEach { filter ->
                            if (filter.categoryId == FilterPath.CATEGORY_SEARCH) {
                                SearchChip(
                                    text = filter.entityName,
                                    onClick = onFilterPathClick,
                                    interactive = false,
                                    modifier = Modifier.shadow(
                                        elevation = 0.dp,
                                        shape = RoundedCornerShape(Dimens.chipRoundedCorner)
                                    )
                                )

                            } else if (filter.categoryId == FilterPath.CATEGORY_PLAYLIST) {
                                if (filter.isDeletedPlaylist) {
                                    // Chip is dimmed and non-restoring: tapping only tells the user the playlist is gone.
                                    // It intentionally does NOT call onFilterPathClick — restoring a path that references
                                    // a deleted playlist would just leave an orphan filter in the active path.
                                    SearchChip(
                                        text = "Deleted playlist",
                                        onClick = {
                                            Toast.makeText(
                                                context,
                                                "This playlist has been deleted",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        interactive = false,
                                        modifier = Modifier
                                            .shadow(
                                                elevation = 0.dp,
                                                shape = RoundedCornerShape(Dimens.chipRoundedCorner)
                                            )
                                            .graphicsLayer { alpha = 0.5f },
                                        icon = PlaylistIcon
                                    )
                                } else {
                                    SearchChip(
                                        text = filter.entityName,
                                        onClick = onFilterPathClick,
                                        modifier = Modifier.shadow(
                                            elevation = 0.dp,
                                            shape = RoundedCornerShape(Dimens.chipRoundedCorner)
                                        ),
                                        interactive = false,            // header Row owns gesture; toast handled by Row logic below
                                        icon = PlaylistIcon
                                    )
                                }
                            } else {
                                FilterPathChip(
                                    text = filter.entityName,
                                    isSelected = false,
                                    onClick = onFilterPathClick,
                                    interactive = false,
                                    modifier = Modifier.shadow(
                                        elevation = 0.dp,
                                        shape = RoundedCornerShape(Dimens.chipRoundedCorner)
                                    )
                                )
                            }
                        }
                    }
                }
            }
            Column {
                // ... existing header Box ...
                if (isPlayerVisible && item.videos.isNotEmpty()) {
                    item.videos.forEach { video ->
                        HistoryVideoRow(
                            video = video,
                            currentPlayingDbId = currentPlayingDbId,
                            onClick = { onVideoClick(video) },
                            onLongClick = { offset -> onVideoLongPress(video, offset) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun HistoryVideoRow(
    video: Video,
    currentPlayingDbId: Int?,
    onClick: () -> Unit,
    onLongClick: (Offset) -> Unit = {}
) {
    val isCurrentlyPlaying = video.id == currentPlayingDbId
    var rowRootPosition by remember { mutableStateOf(Offset.Zero) }

    // Elevate only the playing row, so the pill floats above the card's outline.
    val shadowElevation by animateDpAsState(
        targetValue = if (isCurrentlyPlaying) 6.dp else 0.dp,
        animationSpec = tween(200),
        label = "historyRowShadow"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .playlistVideoRowBackground(highlighted = isCurrentlyPlaying)
            .onGloballyPositioned { rowRootPosition = it.positionInRoot() }
            .pointerInput(video.id) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { local -> onLongClick(rowRootPosition + local) }
                )
            }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val thumbnailUrl = video.getThumbnailUrl()
        Box(
            Modifier
                .size(width = 68.dp, height = 42.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surface)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(thumbnailUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = video.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Text(
            text = video.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}