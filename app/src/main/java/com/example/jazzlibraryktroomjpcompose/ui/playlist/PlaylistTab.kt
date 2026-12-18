    @file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
    package com.example.jazzlibraryktroomjpcompose.ui.playlist

    import androidx.compose.animation.animateColorAsState
    import androidx.compose.animation.core.animateFloatAsState
    import androidx.compose.animation.core.tween
    import androidx.compose.foundation.Canvas
    import androidx.compose.foundation.background
    import androidx.compose.foundation.clickable
    import androidx.compose.foundation.gestures.detectTapGestures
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
    import androidx.compose.foundation.layout.widthIn
    import androidx.compose.foundation.lazy.LazyColumn
    import androidx.compose.foundation.lazy.itemsIndexed
    import androidx.compose.foundation.lazy.rememberLazyListState
    import androidx.compose.foundation.shape.CircleShape
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material.icons.Icons
    import androidx.compose.material.icons.filled.Add
    import androidx.compose.material3.Icon
    import androidx.compose.material3.MaterialTheme
    import androidx.compose.material3.Surface
    import androidx.compose.material3.Text
    import androidx.compose.material3.surfaceColorAtElevation
    import androidx.compose.runtime.Composable
    import androidx.compose.runtime.getValue
    import androidx.compose.runtime.mutableStateOf
    import androidx.compose.runtime.remember
    import androidx.compose.runtime.setValue
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.ui.draw.clip
    import androidx.compose.ui.draw.drawBehind
    import androidx.compose.ui.geometry.Offset
    import androidx.compose.ui.geometry.Rect
    import androidx.compose.ui.graphics.Color
    import androidx.compose.ui.graphics.Path
    import androidx.compose.ui.graphics.RectangleShape
    import androidx.compose.ui.graphics.compositeOver
    import androidx.compose.ui.graphics.drawscope.DrawScope
    import androidx.compose.ui.graphics.drawscope.Stroke
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.input.pointer.pointerInput
    import androidx.compose.ui.layout.ContentScale
    import androidx.compose.ui.layout.boundsInRoot
    import androidx.compose.ui.layout.onGloballyPositioned
    import androidx.compose.ui.layout.positionInRoot
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.platform.LocalDensity
    import androidx.compose.ui.res.painterResource
    import androidx.compose.ui.text.font.FontWeight
    import androidx.compose.ui.text.style.TextOverflow
    import androidx.compose.ui.unit.dp
    import androidx.compose.ui.zIndex
    import coil.compose.AsyncImage
    import coil.request.ImageRequest
    import com.example.jazzlibraryktroomjpcompose.R
    import androidx.compose.foundation.combinedClickable
    import androidx.compose.foundation.interaction.MutableInteractionSource
    import androidx.hilt.navigation.compose.hiltViewModel
    import com.example.jazzlibraryktroomjpcompose.ui.playlist.PlaylistViewModel
    import androidx.compose.ui.unit.Dp
    import androidx.compose.ui.draw.drawWithContent


    /**
     * What the playlist tab needs to draw one video row. Build it from your own Video in part 5.
     * [key] must be the same stable id stored in playlist_videos (Video.locationId).
     */
    data class PlaylistVideoUi(
        val key: String,
        val title: String,
        val artist: String?,
        val thumbnailUrl: String?
    )

    private val VideoRowHeight = 60.dp
    internal  val CardCorner = 12.dp
    private val DropdownWidth = 250.dp

    private enum class Segment { First, Middle, Last }

    /**
     * The independent Playlists tab (design A1).
     *
     * One visual card built from LazyColumn segments (header, rows, last row), so playlists with hundreds of
     * videos stay lazy. Top row: playlist chip (opens the dropdown) + "+". Tapping the empty part of that
     * top row highlights the card (onHeaderTap). Rows: thumbnail = drag handle, long press = row menu.
     *
     * This composable draws no player and starts no playback: onVideoClick is yours to decide (part 5).
     */
    @Composable
    fun PlaylistTab(
        state: PlaylistTabState,
        videos: List<PlaylistVideoUi>,
        menuAnchor: MenuAnchor,
        onHeaderTap: () -> Unit,
        onDropdownClick: () -> Unit,
        onPlusClick: () -> Unit,
        onVideoClick: (PlaylistVideoUi) -> Unit,
        onVideoLongPress: (PlaylistVideoUi) -> Unit,
        onVideosReordered: (List<String>) -> Unit,
        onHeaderLongPress: (Long) -> Unit,
        currentPlayingKey: String?,
        modifier: Modifier = Modifier
    ) {
        if (!state.isLoaded) {
            Box(modifier.fillMaxSize()) // Room has not answered yet: draw nothing instead of "no playlists"
            return
        }

        val density = LocalDensity.current
        val gapPx = with(density) { 4.dp.toPx() }
        val dropdownWidthPx = with(density) { DropdownWidth.toPx() }

        val selected = state.selected
        val listState = rememberLazyListState()
        val keys = remember(videos) { videos.map { it.key } }
        val byKey = remember(videos) { videos.associateBy { it.key } }
        val reorder = rememberListReorderState(
            keys = keys,
            listState = listState,
            firstItemIndex = 1, // the header is item 0
            onDrop = onVideosReordered
        )
        val rows = reorder.order.mapNotNull { byKey[it] }

        var chipLeft by remember { mutableStateOf(0f) }
        var chipBottom by remember { mutableStateOf(0f) }
        var plusRight by remember { mutableStateOf(0f) }
        var plusBottom by remember { mutableStateOf(0f) }

        val headerInteraction = remember { MutableInteractionSource() }

        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize()
        ) {
            item(key = "header") {
                CardSegment(Segment.First, state.isHighlighted) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    interactionSource = headerInteraction,
                                    indication = null,
                                    enabled = selected != null,
                                    onClick = onHeaderTap,
                                    onLongClick = {
                                        selected?.let { playlist ->
                                            // Same anchor the dropdown uses: right edge of the menu starts at chip-left + dropdown width,
                                            // top at chip-bottom + gap. Keeps the menu visually consistent with the playlist dropdown.
                                            menuAnchor.offset = Offset(chipLeft + dropdownWidthPx, chipBottom + gapPx)
                                            onHeaderLongPress(playlist.id)
                                        }
                                    }
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selected != null) {
                                PlaylistChip(
                                    name = selected.name,
                                    onClick = {
                                        // Dropdown's LEFT edge lines up with the chip; the host clamps it on screen.
                                        menuAnchor.offset = Offset(chipLeft + dropdownWidthPx, chipBottom + gapPx)
                                        onDropdownClick()
                                    },
                                    modifier = Modifier.onGloballyPositioned {
                                        val b = it.boundsInRoot()
                                        chipLeft = b.left
                                        chipBottom = b.bottom
                                    }
                                )
                            } else {
                                Text("Playlists", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                            }
                            Spacer(Modifier.weight(1f))
                            PlusButton(
                                onClick = {
                                    menuAnchor.offset = Offset(plusRight, plusBottom + gapPx)
                                    onPlusClick()
                                },
                                modifier = Modifier.onGloballyPositioned {
                                    val b = it.boundsInRoot()
                                    plusRight = b.right
                                    plusBottom = b.bottom
                                }
                            )
                        }
                        if (selected != null) {
                            Text(
                                text = "${selected.videoCount} videos",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp, start = 4.dp)
                            )
                        }
                    }
                }
            }

            when {
                selected == null -> item(key = "empty-no-playlists") {
                    CardSegment(Segment.Last, state.isHighlighted) { EmptyText("There are no playlists yet") }
                }

                rows.isEmpty() -> item(key = "empty-no-videos") {
                    CardSegment(Segment.Last, state.isHighlighted) {
                        EmptyText("No videos yet. Press and hold a video in the Videos tab and choose Add to playlist.")
                    }
                }

                else -> itemsIndexed(rows, key = { _, video -> video.key }) { index, video ->
                    val dragging = reorder.draggingKey == video.key
                    val isPlaying = currentPlayingKey == video.key
                    CardSegment(
                        segment = if (index == rows.lastIndex) Segment.Last else Segment.Middle,
                        highlighted = state.isHighlighted,
                        modifier = if (dragging) {
                            Modifier
                                .zIndex(1f)
                                .graphicsLayer { translationY = reorder.dragOffset }
                        } else {
                            Modifier.animateItem()
                        }
                    ) {
                        VideoRow(
                            video = video,
                            dragging = dragging,
                            isPlaying = isPlaying,
                            handleModifier = reorder.dragHandle(video.key),
                            onClick = { onVideoClick(video) },
                            onLongPress = { rootPosition ->
                                menuAnchor.offset = rootPosition
                                onVideoLongPress(video)
                            }
                        )
                    }
                }
            }
        }
    }

    // ───────────────────────────── card segments ─────────────────────────────

    /**
     * One slice of the card. First/Last round their outer corners; the highlight outline is drawn per slice,
     * only along the outer edges, so no seam lines appear between rows.
     */
    @Composable
    private fun CardSegment(
        segment: Segment,
        highlighted: Boolean,
        modifier: Modifier = Modifier,
        content: @Composable () -> Unit
    ) {
        val colors = MaterialTheme.colorScheme
        val base = colors.surfaceVariant
        val container by animateColorAsState(
            targetValue = if (highlighted) colors.primary.copy(alpha = 0.04f).compositeOver(base) else base,
            animationSpec = tween(200),
            label = "cardContainer"
        )
        val outlineAlpha by animateFloatAsState(if (highlighted) 1f else 0f, tween(200), label = "cardOutline")
        val shape = when (segment) {
            Segment.First -> RoundedCornerShape(topStart = CardCorner, topEnd = CardCorner)
            Segment.Middle -> RectangleShape
            Segment.Last -> RoundedCornerShape(bottomStart = CardCorner, bottomEnd = CardCorner)
        }
        val outlineColor = colors.primary
        Box(
            modifier
                .fillMaxWidth()
                .background(container, shape)
                .drawBehind {
                    if (outlineAlpha > 0f) {
                        drawSegmentOutline(
                            first = segment == Segment.First,
                            last = segment == Segment.Last,
                            radius = CardCorner.toPx(),
                            stroke = 1.5.dp.toPx(),
                            color = outlineColor.copy(alpha = outlineAlpha)
                        )
                    }
                }
        ) {
            Box(
                Modifier.padding(bottom = if (segment == Segment.Last) 8.dp else 0.dp)
            ) { content() }
        }
    }

    internal fun DrawScope.drawSegmentOutline(first: Boolean, last: Boolean, radius: Float, stroke: Float, color: Color) {
        val half = stroke / 2f
        val left = half
        val right = size.width - half
        val top = if (first) half else 0f
        val bottom = if (last) size.height - half else size.height
        val path = Path().apply {
            if (first) {
                moveTo(left, top + radius)
                arcTo(Rect(left, top, left + 2 * radius, top + 2 * radius), 180f, 90f, false)
                lineTo(right - radius, top)
                arcTo(Rect(right - 2 * radius, top, right, top + 2 * radius), 270f, 90f, false)
            } else {
                moveTo(right, top)
            }
            if (last) {
                lineTo(right, bottom - radius)
                arcTo(Rect(right - 2 * radius, bottom - 2 * radius, right, bottom), 0f, 90f, false)
                lineTo(left + radius, bottom)
                arcTo(Rect(left, bottom - 2 * radius, left + 2 * radius, bottom), 90f, 90f, false)
            } else {
                lineTo(right, bottom)
                moveTo(left, bottom) // lift the pen: no horizontal edge between slices
            }
            lineTo(left, if (first) top + radius else top)
        }
        drawPath(path, color, style = Stroke(width = stroke))
    }

    // ───────────────────────────── pieces ─────────────────────────────

    @Composable
    private fun PlaylistChip(name: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
        // Swap this colour for the one your existing search chips use if they differ.
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceColorAtElevation(8.dp),
            modifier = modifier
        ) {
            Row(
                Modifier.padding(start = 10.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(PlaylistIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 200.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text("▾", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }

    @Composable
    private fun PlusButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
        Box(
            modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Add, contentDescription = "New playlist", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
        }
    }

    /**
     * Thumbnail (drag handle) + title + artist.
     * Tap = onClick. Long press = onLongPress with the press position in ROOT coordinates (the modal anchor).
     * A drag that starts on the thumbnail reorders; it never turns into a tap or long press.
     */
    @Composable
    private fun VideoRow(
        video: PlaylistVideoUi,
        dragging: Boolean,
        isPlaying: Boolean,
        handleModifier: Modifier,
        onClick: () -> Unit,
        onLongPress: (Offset) -> Unit
    ) {
        var rootPosition by remember { mutableStateOf(Offset.Zero) }
        val colors = MaterialTheme.colorScheme
        Row(
            Modifier
                .fillMaxWidth()
                .height(VideoRowHeight)
                .playlistVideoRowBackground(highlighted = isPlaying)
    //            .background(
    //                if (dragging) colors.surfaceVariant.copy(alpha = 0.6f) else Color.Transparent
    //            )
                .onGloballyPositioned { rootPosition = it.positionInRoot() }
                .pointerInput(video.key) {
                    detectTapGestures(
                        onTap = { onClick() },
                        onLongPress = { local -> onLongPress(rootPosition + local) }
                    )
                }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(width = 68.dp, height = 42.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.surface)
                    .then(handleModifier)
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current).data(video.thumbnailUrl).crossfade(true).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    error = painterResource(R.drawable.ic_error),
                    modifier = Modifier.fillMaxSize()
                )
                GripDots(Modifier.align(Alignment.CenterStart).padding(start = 5.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!video.artist.isNullOrBlank()) {
                    Text(
                        text = video.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    /** Six small dots on the thumbnail: the hint that it can be dragged. */
    @Composable
    private fun GripDots(modifier: Modifier = Modifier) {
        Canvas(modifier.size(width = 9.dp, height = 15.dp)) {
            val radius = 1.2.dp.toPx()
            val stepX = 5.dp.toPx()
            val stepY = 5.dp.toPx()
            for (row in 0..2) for (col in 0..1) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.8f),
                    radius = radius,
                    center = Offset(radius + col * stepX, radius + row * stepY)
                )
            }
        }
    }


    @Composable
    fun Modifier.playlistVideoRowBackground(
        highlighted: Boolean,
        dragging: Boolean = false,
        cornerRadius: Dp = 10.dp
    ): Modifier {
        val colors = MaterialTheme.colorScheme
        val rowColor by animateColorAsState(
            targetValue = when {
                highlighted -> colors.primary.copy(alpha = 0.14f).compositeOver(colors.surfaceVariant)
                dragging -> colors.surfaceColorAtElevation(10.dp)
                else -> Color.Transparent
            },
            animationSpec = tween(200),
            label = "playlistVideoRowBackground"
        )

        return clip(RoundedCornerShape(cornerRadius)).background(rowColor)
    }

    /** Segments used to draw one continuous rounded outline around a lazy playlist card. */
    enum class PlaylistCardSegment { First, Middle, Last, Whole }

    @Composable
    fun Modifier.playlistCardOutline(
        highlighted: Boolean,
        segment: PlaylistCardSegment = PlaylistCardSegment.Whole,
        cornerRadius: Dp = CardCorner,
        strokeWidth: Dp = 1.5.dp
    ): Modifier {
        val outlineAlpha by animateFloatAsState(
            targetValue = if (highlighted) 1f else 0f,
            animationSpec = tween(200),
            label = "playlistCardOutline"
        )
        val outlineColor = MaterialTheme.colorScheme.primary
        val first = segment == PlaylistCardSegment.First || segment == PlaylistCardSegment.Whole
        val last = segment == PlaylistCardSegment.Last || segment == PlaylistCardSegment.Whole

        return this.drawWithContent {
            drawContent()
            if (outlineAlpha > 0f) {
                drawSegmentOutline(
                    first = first,
                    last = last,
                    radius = cornerRadius.toPx(),
                    stroke = strokeWidth.toPx(),
                    color = outlineColor.copy(alpha = outlineAlpha)
                )
            }
        }
    }