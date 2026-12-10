package com.example.jazzlibraryktroomjpcompose.ui.artist

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.jazzlibraryktroomjpcompose.R
import com.example.jazzlibraryktroomjpcompose.domain.models.Album
import com.example.jazzlibraryktroomjpcompose.domain.models.Artist
import com.example.jazzlibraryktroomjpcompose.domain.models.FilterPath
import com.example.jazzlibraryktroomjpcompose.presentation.player.PlayerStableState
import com.example.jazzlibraryktroomjpcompose.presentation.player.PlayerViewModel
import com.example.jazzlibraryktroomjpcompose.presentation.player.PlaylistItem
import com.example.jazzlibraryktroomjpcompose.ui.album.AlbumsSection
import com.example.jazzlibraryktroomjpcompose.ui.common.components.DotsRow
import com.example.jazzlibraryktroomjpcompose.ui.common.components.FastScrollingDotsRow
import com.example.jazzlibraryktroomjpcompose.ui.common.components.LocalScrollLock
import com.example.jazzlibraryktroomjpcompose.ui.common.player.PlayerCardVisibilityMonitor
import com.example.jazzlibraryktroomjpcompose.ui.common.util.generateIdenticon
import com.example.jazzlibraryktroomjpcompose.ui.common.util.parseWikipediaData
import com.example.jazzlibraryktroomjpcompose.ui.main.MainViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import android.widget.Toast
import androidx.compose.foundation.border
import com.example.jazzlibraryktroomjpcompose.ui.common.components.AdaptivePageIndicator
import com.example.jazzlibraryktroomjpcompose.ui.common.components.LineIndicator
import androidx.compose.foundation.shape.CircleShape
import com.example.jazzlibraryktroomjpcompose.ui.common.components.SkeletonBlock

@Composable
fun ArtistContent(
    modifier: Modifier = Modifier,
    viewModel: MainViewModel = hiltViewModel(),
    playerViewModel: PlayerViewModel = hiltViewModel(),
    listState: LazyListState = rememberLazyListState(),

    onArtistSelected: (Artist) -> Unit = {},
    onAlbumSelected: (Album) -> Unit = {},
    onRefresh: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val filterState by viewModel.filterState.collectAsState()
    val playerUiState by playerViewModel.stableState.collectAsState()
    val albumArtistsMap by viewModel.albumArtistsMap.collectAsState()
    val currentFilterPathId by viewModel.currentFilterPathId.collectAsState()
    val minimiseMaximiseToggle by viewModel.isPlayerVisible.collectAsState()
    val scrollToAlbumsTrigger = remember { mutableStateOf(0) }

    val currentMediaEntry by playerViewModel.currentFilterPathMedia.collectAsState()
    val currentMediaEntryTypeOfMedia = currentMediaEntry?.typeOfMedia

    val artistsShuffled = uiState.availableArtistsDisplay
    val artistsBase = uiState.availableArtists
    val filteredAlbums = uiState.filteredAlbums
    val albumsDisplay = uiState.availableAlbumsDisplay
    val filterPath = filterState.currentFilterPath

    // Check if there's an artist filter
    val selectedArtist = filterPath
        .firstOrNull { it.categoryId == FilterPath.CATEGORY_ARTIST }
        ?.let { filter ->
            // Find the artist in the base list (or shuffled) by ID
            artistsBase.find { it.id == filter.entityId }
        }

    // State to remember which album was clicked from the multi-artist grid
    var selectedAlbum by remember { mutableStateOf<Album?>(null) }


    // Clear selected album when no artist filter is active (so you don't see old album later)
    LaunchedEffect(filterPath) {
        val artistFilter = filterPath.firstOrNull { it.categoryId == FilterPath.CATEGORY_ARTIST }
        if (artistFilter == null) {
            selectedAlbum = null
            viewModel.setCurrentAlbumId(null)  // Clear current album
        } else {
            // Only auto-select a default album if the user hasn't already picked one
            if (selectedAlbum == null) {
                val artist = artistsBase.find { it.id == artistFilter.entityId }
                if (artist != null) {
                    val artistAlbums = albumsDisplay.filter { album ->
                        albumArtistsMap[album.albumId]?.any { it.artist.id == artist.id } == true
                    }
                    if (artistAlbums.isNotEmpty()) {
                        val firstAlbum = artistAlbums.first()
                        selectedAlbum = firstAlbum
                        viewModel.setCurrentAlbumId(firstAlbum.albumId)
                    } else {
                        selectedAlbum = null
                        viewModel.setCurrentAlbumId(null)
                    }
                }
            }
        }
    }

    LaunchedEffect(selectedArtist) {
        if (selectedArtist == null) {
            // Exited single artist view, minimize player
            playerViewModel.minimizePlayer()
        }
    }

    // Wrap the original onAlbumSelected to also remember the clicked album
    val handleAlbumSelected: (Album) -> Unit = { album ->
        selectedAlbum = album
        onAlbumSelected(album)  // this adds the artist filter and triggers scroll
    }




    if (selectedArtist != null) {
        // Single artist view

        SingleArtistView(
            artist = selectedArtist,
            filteredAlbums = filteredAlbums,
            onAlbumSelected = onAlbumSelected,
            currentMediaEntryTypeOfMedia = currentMediaEntryTypeOfMedia,
            albumsDisplay = albumsDisplay,
            currentFilterPathId = currentFilterPathId,
            minimiseMaximiseToggle = minimiseMaximiseToggle,
            scrollToAlbumsTrigger = scrollToAlbumsTrigger,
            viewModel = viewModel,
            albumArtistsMap = albumArtistsMap,
            playerViewModel = playerViewModel,
            currentFilterPath = filterPath,
            initialSelectedAlbum = selectedAlbum,
            playerUiState = playerUiState,
            modifier = modifier
        )
        Log.d(
            "ArtistContent",
            "Calling SingleArtistView with initialSelectedAlbum = ${selectedAlbum?.title}"
        )
        return
    }

    // ── NEW: skeleton while the filter is being applied in grid mode ──
    if (filterState.isFiltering) {
        ArtistGridSkeleton(modifier = modifier)
        return
    }

    if (artistsShuffled.isEmpty()) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No artists loaded")
        }
        return
    }

    // Single artist case
    if (artistsShuffled.size == 1) {
        SingleArtistView(
            artist = artistsShuffled.first(),
            filteredAlbums = filteredAlbums,
            onAlbumSelected = onAlbumSelected,
            currentMediaEntryTypeOfMedia = currentMediaEntryTypeOfMedia,
            albumsDisplay = albumsDisplay,
            currentFilterPathId = currentFilterPathId,
            minimiseMaximiseToggle = minimiseMaximiseToggle,
            scrollToAlbumsTrigger = scrollToAlbumsTrigger,
            viewModel = viewModel,
            albumArtistsMap = albumArtistsMap,
            playerViewModel = playerViewModel,
            currentFilterPath = filterPath,
            playerUiState = playerUiState,
            modifier = modifier
        )
        return
    }

    // More than one artist: show grid pager inside a card
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.dp
    // Card fills full width, has 12.dp internal padding each side
    // 2 cards per row with 8.dp gap: (W - 24 - 8) / 2  ==  (W - 32) / 2
    val cardWidth = (screenWidthDp - 32.dp) / 2
    val cardHeight = 80.dp

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // ---- NEW sort state ----
    // Aw = alphabetical toggle (default ON, since we want alphabetical by default)
    var sortAlphabetically by remember { mutableStateOf(true) }
    // y = year sort cycle: 0 = off, 1 = asc, 2 = desc  (only visual for now)
    var yearSortState by remember { mutableIntStateOf(0) }

    // Always pick the appropriate source list
    val artists = if (sortAlphabetically) artistsBase else artistsShuffled
    val pages = remember(artists) { artists.chunked(8) }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { pages.size }
    )

    // Reset to first page whenever the displayed list changes
    // (refresh, or toggling sort)
    LaunchedEffect(artists) {
        pagerState.scrollToPage(0)
    }

    LazyColumn(
        state = listState,
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // ---- Paged artist grid ----
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                        pageSpacing = 16.dp
                    ) { page ->
                        val pageArtists = pages[page]
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            for (row in 0 until 4) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    for (col in 0 until 2) {
                                        val artist = pageArtists.getOrNull(row + col * 4)
                                        if (artist != null) {
                                            key(artist.id) {
                                                ArtistCard(
                                                    artist = artist,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(cardHeight),   // ← card height stays 80.dp
                                                    onClick = { onArtistSelected(artist) }
                                                )
                                            }
                                        } else {
                                            Spacer(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(cardHeight)        // ← empty cell keeps the row 80.dp tall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ---- Dots + sort buttons (swap order: y then Aw) ----
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            AdaptivePageIndicator(
                                pageCount = pages.size,
                                currentPage = pagerState.currentPage,
                                onPageSelected = { pageIndex ->
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(pageIndex)
                                    }
                                }
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // y  (left, 3-state cycle, unchanged)
                        SortButton(
                            label = when (yearSortState) {
                                0 -> "y"
                                1 -> "y\u2191"
                                2 -> "y\u2193"
                                else -> "y"
                            },
                            selected = yearSortState != 0,
                            onClick = {
                                val newState = (yearSortState + 1) % 3
                                yearSortState = newState
                                when (newState) {
                                    1 -> Toast.makeText(
                                        context,
                                        "asc year short - to be implemented",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    2 -> Toast.makeText(
                                        context,
                                        "desc year short - to be implemented",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    // 0 → back to off, no toast
                                }
                            }
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        // Aw  (right, alphabetical toggle, default ON)
                        SortButton(
                            label = "abc",
                            selected = sortAlphabetically,
                            onClick = { sortAlphabetically = !sortAlphabetically }
                        )
                    }
                }
            }
        }
    }

    PlayerCardVisibilityMonitor(
        listState = listState,
        activeCardId = playerUiState.activeCardId,
        playerViewModel = playerViewModel
    )

}

@Composable
fun SingleArtistView(
    artist: Artist,
    filteredAlbums: List<Album>,
    albumsDisplay: List<Album>,
    onAlbumSelected: (Album) -> Unit,
    scrollToAlbumsTrigger: MutableState<Int>,
    currentMediaEntryTypeOfMedia: Int?,
    currentFilterPath: List<FilterPath>,
    currentFilterPathId: Int?,
    minimiseMaximiseToggle: Boolean,
    viewModel: MainViewModel,
    playerViewModel: PlayerViewModel,
    initialSelectedAlbum: Album? = null,
    albumArtistsMap: Map<Int, List<MainViewModel.AlbumArtistInfo>>,
    playerUiState: PlayerStableState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showFullscreenImage by remember { mutableStateOf(false) }

    // State used only for the grid – no player card
    var requestedAlbumId by remember { mutableStateOf(initialSelectedAlbum?.albumId) }
    var selectedAlbum by remember { mutableStateOf<Album?>(null) }
    var isDefaultSelection by remember { mutableStateOf(true) }

    val coroutineScope = rememberCoroutineScope()

    // Watch for changes in albumsDisplay and requestedAlbumId
    LaunchedEffect(albumsDisplay, requestedAlbumId) {
        if (requestedAlbumId != null) {
            val found = albumsDisplay.find { it.albumId == requestedAlbumId }
            if (found != null && selectedAlbum?.albumId != requestedAlbumId) {
                selectedAlbum = found
                isDefaultSelection = false
                viewModel.setCurrentAlbumId(found.albumId)
            }
        }
        if (requestedAlbumId == null && selectedAlbum == null && albumsDisplay.isNotEmpty() && isDefaultSelection) {
            val first = albumsDisplay.first()
            selectedAlbum = first
            viewModel.setCurrentAlbumId(first.albumId)
        }
    }

    LaunchedEffect(initialSelectedAlbum) {
        if (initialSelectedAlbum != null && initialSelectedAlbum.albumId != requestedAlbumId) {
            requestedAlbumId = initialSelectedAlbum.albumId
            isDefaultSelection = false
            val existing = albumsDisplay.find { it.albumId == requestedAlbumId }
            if (existing != null) {
                selectedAlbum = existing
                viewModel.setCurrentAlbumId(existing.albumId)
            } else {
                selectedAlbum = null
            }
        }
    }

    val handleAlbumSelected: (Album) -> Unit = { album ->
        requestedAlbumId = album.albumId
        selectedAlbum = album
        isDefaultSelection = false
        viewModel.setCurrentAlbumId(album.albumId)
        onAlbumSelected(album)   // This should now navigate to album tab
    }

    val hasThumbnail = artist.thumbnailUrl != null
    val imageHeight = if (hasThumbnail) 300.dp else 150.dp

    val listState = rememberLazyListState()

//    * ALBUMS SCROLL HIDDEN FOR v1.0.0 GOOGLE PLAY RELEASE
//    * (Albums section removed from this screen; keep for future)
//    * ============================================================
//    *
//    // Scroll to albums section (index 4) when triggered
//    LaunchedEffect(scrollToAlbumsTrigger.value) {
//        if (scrollToAlbumsTrigger.value > 0) {
//            delay(100)
//            listState.animateScrollToItem(4)   // albums section index
//            scrollToAlbumsTrigger.value = 0
//        }
//    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Artist image
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(imageHeight)
                    .clickable { showFullscreenImage = true }
            ) {
                if (hasThumbnail) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(artist.thumbnailUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = artist.fullName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        error = painterResource(id = R.drawable.ic_error)
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val fallbackPainter = BitmapPainter(
                            generateIdenticon(artist.fullName, artist.instrumentId).asImageBitmap()
                        )
                        Image(
                            painter = fallbackPainter,
                            contentDescription = artist.fullName,
                            modifier = Modifier.size(150.dp)
                        )
                    }
                }
                if (artist.imageAuthor != null || artist.imageLicense != null) {
                    Text(
                        text = buildString {
                            artist.imageAuthor?.let { append(it) }
                            if (artist.imageLicense != null) {
                                if (artist.imageAuthor != null) append(" / ")
                                append(artist.imageLicense)
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    )
                }
            }
        }

        // 2. Artist name
        item {
            Text(
                text = artist.fullName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        // 3. Wiki info card
        item {
            WikiInfoCard(
                artist = artist,
                modifier = Modifier.fillMaxWidth()
            )
        }


//
//        * ALBUMS SECTION HIDDEN FOR v1.0.0 GOOGLE PLAY RELEASE
//        * ============================================================
//        * Album grid inside the artist detail screen is disabled.
//        * All album code is preserved. Restore by uncommenting.
//        * ============================================================
//        *
//         4. Albums section (grid)
//        item {
//            Log.d("SingleArtistView", "AlbumsSection with size=${albumsDisplay.size}")
//            Box(
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .height(460.dp)
//            ) {
//                AlbumsSection(
//                    onAlbumSelected = { album ->
//                        val cardId = "album_${album.albumId}"
//                        if (playerUiState.activeCardId == cardId) {
//                            // Close the player
//                            playerViewModel.closePlayer(currentFilterPathId)
//                        } else {
//                            coroutineScope.launch {
//                                val songs = viewModel.loadAlbumSongsCached(album.albumId)
//                                if (songs.isNotEmpty()) {
//                                    val firstSong = songs.first()
//                                    val playlist =
//                                        songs.map { PlaylistItem.SongItem(it, album.albumId) }
//                                    firstSong.ytVideoId?.let { videoId ->
//                                        playerViewModel.loadVideo(
//                                            videoId = videoId,
//                                            cardId = "album_${album.albumId}",
//                                            currentFilterPath = currentFilterPath,
//                                            startInMiniMode = true,
//                                            mediaDbId = firstSong.songId,
//                                            filterPathId = currentFilterPathId,
//                                            typeOfMedia = 1,
//                                            playlist = playlist,
//                                            startIndex = 0
//                                        )
//                                    }
//                                }
//                            }
//                        }
//                    },
//                    currentMediaEntryTypeOfMedia = currentMediaEntryTypeOfMedia,
//                    albumsDisplay = albumsDisplay,
//                    currentFilterPathId = currentFilterPathId,
//                    minimiseMaximiseToggle = minimiseMaximiseToggle,
//                    showMainAndFeaturedChips = true,
//                    albumArtistsMap = albumArtistsMap,
//                    activeCardId = playerUiState.activeCardId,
//                    modifier = Modifier.fillMaxSize()
//                )
//            }
//        }
//
//        // Add spacer at bottom if the album section is presented
//        item {
//            if(albumsDisplay.isNotEmpty())
//                Spacer(modifier = Modifier.height(220.dp))
//        }
//
//         5. No player card – removed - usedto have a player like the one dedicated in al;bum tab.
//         (All playback logic has been moved to AlbumsListContent)
    }

    // Fullscreen image dialog
    if (showFullscreenImage) {
        Dialog(
            onDismissRequest = { showFullscreenImage = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .clickable { showFullscreenImage = false }
            ) {
                if (hasThumbnail) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(artist.thumbnailUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = artist.fullName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    val fallbackPainter = BitmapPainter(
                        generateIdenticon(artist.fullName, artist.instrumentId).asImageBitmap()
                    )
                    Image(
                        painter = fallbackPainter,
                        contentDescription = artist.fullName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
                IconButton(
                    onClick = { showFullscreenImage = false },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun ArtistCard(
    artist: Artist,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val hasVideos = artist.embadableVideoCount > 0
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .shadow(4.dp, shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant, shape = shape)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            ArtistImage(
                artist = artist,
                modifier = Modifier.size(48.dp)
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = artist.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (artist.imageAuthor != null || artist.imageLicense != null) {
                    Text(
                        text = buildString {
                            artist.imageAuthor?.let { append(it) }
                            if (artist.imageLicense != null) {
                                if (artist.imageAuthor != null) append(" / ")
                                append(artist.imageLicense)
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Overlay for zero‑video artists
        if (!hasVideos) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.4f))
            )
        }
    }
}

@Composable
fun ArtistImage(
    artist: Artist,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    // Generate on each composition – cheap enough
    val fallbackPainter =
        BitmapPainter(generateIdenticon(artist.fullName, artist.instrumentId).asImageBitmap())

    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(artist.thumbnailUrl)
            .crossfade(true)
            .build(),
        contentDescription = artist.fullName,
        modifier = modifier,
        contentScale = contentScale,
        error = fallbackPainter,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WikiInfoCard(
    artist: Artist,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val maxHeight = screenHeight * 0.4f
    val minHeight = 150.dp

    val scrollLockState = LocalScrollLock.current

    val sections = remember(artist.wikipediaData) { parseWikipediaData(artist.wikipediaData) }
    val isLoading = sections.isEmpty() && artist.wikipediaData != null
    val error = if (artist.wikipediaData == null) "No Wikipedia data available" else null

    val allPages = remember(sections) {
        val contentPages = sections.map { (title, content) -> "### $title\n\n$content" }
        val attributionPage = """
                ℹ️ This information is sourced from Wikipedia.
                View the full article at: ${artist.wikipediaUrl ?: ""}
                
                This content is available under the Creative Commons Attribution-ShareAlike License.
            """.trimIndent()
        contentPages + listOf(attributionPage)
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { allPages.size }
    )
    val coroutineScope = rememberCoroutineScope()

    // Nested scroll connection that consumes BOTH scroll leftovers AND fling velocity
    val nestedScrollConnection = remember(scrollLockState) {
        object : NestedScrollConnection {
            override suspend fun onPreFling(available: Velocity): Velocity {
                return if (scrollLockState.isLocked) {
                    Log.d("WikiInfoCard", "✅ Consuming fling $available")
                    available   // swallow entire fling
                } else {
                    Velocity.Zero
                }
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                return if (scrollLockState.isLocked) {
                    Log.d("WikiInfoCard", "✅ Consuming remaining scroll $available")
                    Offset(0f, available.y)
                } else {
                    Offset.Zero
                }
            }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight, max = maxHeight)
            .padding(horizontal = 16.dp)
            .nestedScroll(nestedScrollConnection),
        shape = RoundedCornerShape(12.dp)
    ) {
        CompositionLocalProvider(LocalScrollLock provides scrollLockState) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                when {
                    isLoading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    error != null -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(error, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    allPages.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No Wikipedia data found", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { page ->
                                ScrollableTextPage(
                                    text = allPages[page],
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        DotsRow(
                            pageCount = allPages.size,
                            currentPage = pagerState.currentPage,
                            onPageSelected = { pageIndex ->
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(pageIndex)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrollableTextPage(
    text: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lines = text.lines()
    val scrollState = rememberScrollState()
    val scrollLockState = LocalScrollLock.current
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .verticalScroll(scrollState)
            .pointerInput(Unit) {
                awaitEachGesture {
                    var unlockJob: Job? = null
                    try {
                        awaitFirstDown(requireUnconsumed = false)
                        scrollLockState.isLocked = true
                        // Wait for touch release
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.type == PointerEventType.Release || event.type == PointerEventType.Exit) {
                                unlockJob = coroutineScope.launch {
                                    delay(100)
                                    scrollLockState.isLocked = false
                                }
                                break
                            }
                        }
                    } catch (e: CancellationException) {
                        unlockJob?.cancel()
                        scrollLockState.isLocked = false
                        throw e
                    }
                }
            }
    ) {
        for (line in lines) {
            if (line.startsWith("### ")) {
                Text(
                    text = line.removePrefix("### "),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            } else {
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }

        val urlRegex = Regex("https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=]+")
        val url = urlRegex.find(text)?.value
        if (url != null && text.contains(url)) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "🔗 $url",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    context.startActivity(intent)
                }
            )
        }
    }
}

@Composable
private fun SortButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(6.dp)
    val bgColor = if (selected)
        MaterialTheme.colorScheme.primary
    else
        MaterialTheme.colorScheme.surface
    val borderColor = if (selected)
        MaterialTheme.colorScheme.primary
    else
        MaterialTheme.colorScheme.outline
    val textColor = if (selected)
        MaterialTheme.colorScheme.onPrimary
    else
        MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier
            .height(28.dp)
            .clip(shape)
            .background(bgColor)
            .border(width = 1.dp, color = borderColor, shape = shape)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
fun ArtistGridSkeleton(
    modifier: Modifier = Modifier
) {
    // Mirrors the grid layout in ArtistContent:
    //   Card(elevation = 4.dp, RoundedCornerShape(12.dp))
    //     Column(horizontal 8.dp padding, spacedBy 8.dp)
    //       grid section: Column(horizontal 4.dp, vertical 8.dp) — matches Pager contentPadding
    //         4 rows × 2 columns of 80.dp cards, 8.dp gaps
    //       bottom row: dots + two sort buttons
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 4×2 grid of 80.dp cards
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (row in 0 until 4) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                repeat(2) {
                                    ArtistCardSkeleton(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(80.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Bottom row: pager area + one area for both sort buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SkeletonBlock(
                            modifier = Modifier
                                .weight(1f)          // takes all remaining width
                                .height(28.dp),
                            shape = RoundedCornerShape(6.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        SkeletonBlock(
                            modifier = Modifier.size(width = 74.dp, height = 28.dp),
                            shape = RoundedCornerShape(6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistCardSkeleton(
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Identicon area (square)
        SkeletonBlock(
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(4.dp)   // RectangleShape for sharp corners
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            // Artist name
            SkeletonBlock(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(14.dp),
                shape = RoundedCornerShape(4.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            // Attribution line
            SkeletonBlock(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(10.dp),
                shape = RoundedCornerShape(4.dp)
            )
        }
    }
}