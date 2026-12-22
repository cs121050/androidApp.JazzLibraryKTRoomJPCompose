
    package com.example.jazzlibraryktroomjpcompose.ui.main

    import android.app.Activity
    import androidx.activity.compose.BackHandler
    import androidx.compose.foundation.layout.*
    import androidx.compose.runtime.*
    import androidx.compose.ui.unit.dp
    import androidx.hilt.navigation.compose.hiltViewModel
    import androidx.compose.animation.core.animateDpAsState
    import androidx.compose.foundation.background
    import androidx.compose.foundation.clickable
    import androidx.compose.material.icons.Icons
    import androidx.compose.ui.Alignment
    import androidx.compose.ui.Modifier
    import androidx.compose.foundation.layout.Box
    import androidx.compose.material3.Text
    import androidx.compose.material3.TextButton
    import androidx.compose.material3.ExperimentalMaterial3Api
    import androidx.compose.material3.Icon
    import androidx.compose.material3.MaterialTheme
    import androidx.compose.material3.Snackbar
    import androidx.compose.ui.platform.LocalContext
    import androidx.compose.ui.text.style.TextOverflow
    import com.example.jazzlibraryktroomjpcompose.domain.models.Video
    import com.example.jazzlibraryktroomjpcompose.ui.theme.Dimens
    import androidx.compose.ui.layout.onGloballyPositioned
    import androidx.compose.ui.input.nestedscroll.nestedScroll
    import androidx.compose.ui.geometry.Offset
    import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
    import androidx.compose.ui.input.nestedscroll.NestedScrollSource
    import androidx.compose.ui.platform.LocalDensity
    import androidx.compose.ui.unit.IntOffset
    import com.example.jazzlibraryktroomjpcompose.domain.models.FilterPath
    import kotlin.math.roundToInt
    import androidx.compose.animation.core.Animatable
    import androidx.compose.foundation.gestures.detectTapGestures
    import androidx.compose.foundation.lazy.LazyListState
    import androidx.compose.foundation.lazy.rememberLazyListState
    import androidx.compose.material.icons.filled.PlayArrow
    import androidx.compose.material3.pulltorefresh.PullToRefreshBox
    import androidx.compose.ui.graphics.graphicsLayer
    import androidx.compose.ui.layout.positionInRoot
    import androidx.compose.ui.unit.IntSize
    import androidx.compose.ui.zIndex
    import com.example.jazzlibraryktroomjpcompose.presentation.player.PlayerViewModel
    import kotlinx.coroutines.launch
    import androidx.compose.ui.input.pointer.pointerInput
    import androidx.compose.ui.layout.ContentScale
    import androidx.compose.ui.res.painterResource
    import coil.compose.AsyncImage
    import coil.request.ImageRequest
    import com.example.jazzlibraryktroomjpcompose.R
    import com.example.jazzlibraryktroomjpcompose.ui.common.player.SmartYoutubePlayerHost
    import androidx.compose.ui.platform.LocalConfiguration
    import androidx.compose.runtime.mutableStateOf
    import android.content.res.Configuration
    import android.util.Log
    import android.view.View
    import android.view.ViewGroup
    import android.widget.Toast
    import androidx.compose.animation.core.Spring
    import androidx.compose.animation.core.VectorConverter
    import com.google.accompanist.systemuicontroller.rememberSystemUiController
    import androidx.compose.ui.platform.LocalView
    import androidx.compose.ui.platform.LocalFocusManager
    import androidx.compose.ui.platform.LocalSoftwareKeyboardController
    import com.example.jazzlibraryktroomjpcompose.domain.models.Song
    import androidx.compose.foundation.interaction.MutableInteractionSource
    import com.example.jazzlibraryktroomjpcompose.ui.bottomsheet.YouTubeLikeBottomSheet
    import com.example.jazzlibraryktroomjpcompose.ui.leftdrawer.LeftDrawer
    import com.example.jazzlibraryktroomjpcompose.ui.search.SmartSearchBar
    import com.example.jazzlibraryktroomjpcompose.ui.common.util.*
    import com.example.jazzlibraryktroomjpcompose.ui.common.components.*
    import com.example.jazzlibraryktroomjpcompose.ui.common.player.*
    import com.example.jazzlibraryktroomjpcompose.ui.artist.*
    import com.example.jazzlibraryktroomjpcompose.ui.video.*
    import com.example.jazzlibraryktroomjpcompose.ui.album.*
    import com.example.jazzlibraryktroomjpcompose.ui.history.*
    import com.example.jazzlibraryktroomjpcompose.domain.models.Album
    import com.example.jazzlibraryktroomjpcompose.domain.models.Artist
    import com.example.jazzlibraryktroomjpcompose.ui.auth.LoginScreen
    import com.example.jazzlibraryktroomjpcompose.ui.about.AboutScreen
    import androidx.compose.foundation.gestures.awaitEachGesture
    import androidx.compose.foundation.gestures.awaitFirstDown
    import androidx.compose.foundation.shape.RoundedCornerShape
    import androidx.compose.material3.Card
    import androidx.compose.material3.CardDefaults
    import androidx.compose.ui.graphics.Color
    import androidx.compose.material.icons.filled.ArrowBack
    import androidx.compose.material.icons.filled.Cast
    import androidx.compose.material.icons.filled.Close
    import androidx.compose.material.icons.filled.Language
    import androidx.compose.material.icons.filled.Share
    import androidx.compose.ui.graphics.RectangleShape
    import androidx.compose.animation.core.animateOffsetAsState
    import androidx.compose.animation.core.spring
    import androidx.compose.foundation.gestures.detectDragGestures
    import androidx.compose.material3.Card
    import androidx.compose.ui.geometry.Rect
    import androidx.compose.ui.layout.positionInRoot
    import kotlinx.coroutines.delay
    import androidx.compose.animation.core.VectorConverter
    import androidx.compose.animation.core.animate
    import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
    import androidx.compose.ui.draw.clip
    import kotlinx.coroutines.Job
    import android.content.pm.ActivityInfo
    import androidx.compose.runtime.snapshotFlow
    import kotlinx.coroutines.flow.first
    import kotlinx.coroutines.withTimeoutOrNull
    import android.content.ActivityNotFoundException
    import android.content.Intent
    import android.net.Uri
    import androidx.compose.ui.draw.shadow
    import androidx.compose.animation.core.animateFloatAsState
    import androidx.compose.animation.core.tween
    import androidx.compose.animation.Crossfade
    import androidx.compose.runtime.saveable.rememberSaveable
    import com.example.jazzlibraryktroomjpcompose.ui.playlist.PlaylistFilterAction
    import com.example.jazzlibraryktroomjpcompose.ui.playlist.PlaylistTab
    import com.example.jazzlibraryktroomjpcompose.ui.playlist.PlaylistVideoUi
    import com.example.jazzlibraryktroomjpcompose.ui.playlist.PlaylistViewModel
    import com.example.jazzlibraryktroomjpcompose.ui.playlist.rememberMenuAnchor
    import com.example.jazzlibraryktroomjpcompose.ui.playlist.PlaylistMenuHost
    import com.example.jazzlibraryktroomjpcompose.presentation.player.PlaylistItem
    import androidx.compose.material3.AlertDialog
    import androidx.compose.material.icons.filled.SkipPrevious
    import androidx.compose.material.icons.filled.SkipNext
    import com.example.jazzlibraryktroomjpcompose.ui.leftdrawer.sendVideoReportEmail

    enum class AlbumGridTab { MAIN, FEATURED }
    enum class SortDirection { ASC, DESC }

    private const val TAG = "AlbumGridView"


    private fun openYoutubeInBrowser(context: android.content.Context, videoId: String?) {
        openYouTubeInBrowser(context, videoId)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun MainScreen(
        viewModel: MainViewModel = hiltViewModel(),
        playerViewModel: PlayerViewModel = hiltViewModel(),
        playlistViewModel: PlaylistViewModel = hiltViewModel()
    ) {
        // ... (all your existing state declarations remain unchanged)
        SetStatusBarColor(MaterialTheme.colorScheme.background)
        SetNavigationBarColor(MaterialTheme.colorScheme.background)

        val uiState by viewModel.uiState.collectAsState()
        val filterState by viewModel.filterState.collectAsState()
        val leftDrawerState by viewModel.leftDrawerState.collectAsState()
        val loadingState by viewModel.loadingState.collectAsState()

        var pendingSuggestedVideoId by remember { mutableStateOf<String?>(null) }
        var pendingDeleteHistoryItem by remember {
            mutableStateOf<MainViewModel.HistoryGroupItem?>(null)
        }

        val countLoading =
            loadingState == LoadingState.IDLE ||
                    loadingState == LoadingState.LOADING

        val videoCount: Int? = if (countLoading) {
            null
        } else if (filterState.currentFilterPath.isEmpty()) {
            uiState.videos.size
        } else {
            uiState.filteredVideos.size
        }

        val artistCount: Int? = if (countLoading) {
            null
        } else {
            uiState.availableArtists.size
        }

        val showError by viewModel.showError.collectAsState()
        val errorMessage by viewModel.errorMessage.collectAsState()



// Keep the drawer in the composition through the close animation.
        val drawerProgress = animateFloatAsState(
            targetValue = if (leftDrawerState == DrawerState.OPEN) 1f else 0f,
            animationSpec = tween(durationMillis = 250),
            label = "leftDrawerProgress"
        )

        val context = LocalContext.current
        val isRefreshing by viewModel.isRefreshing.collectAsState()

        LaunchedEffect(Unit) {
            viewModel.toastMessages.collect { message ->
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        }

        val playerStableState by playerViewModel.stableState.collectAsState()
        val playerSession by playerViewModel.playerSession.collectAsState()

        val videoPlaylistsMap by viewModel.videoPlaylistsMap.collectAsState()
        val currentVideoPlaylists = playerStableState.activeCardId
            ?.let { videoPlaylistsMap[it] }
            ?: emptyList()

        val canGoPrevious = playerSession?.let { session ->
            session.playlist.isNotEmpty() && session.currentIndex > 0
        } == true

        val canGoNext = playerSession?.let { session ->
            session.playlist.isNotEmpty() &&
                    session.currentIndex >= 0 &&
                    session.currentIndex < session.playlist.lastIndex
        } == true


        var activeCardRelativePosition by remember { mutableStateOf(IntOffset.Zero) }
        var activeCardSize by remember { mutableStateOf<IntSize?>(null) }

        var contentBoxRootPosition by remember { mutableStateOf(IntOffset.Zero) }


        //i have made the isPlayerVisible global (placed it in the viewmodel) so to access it independently
        val isPlayerVisible by viewModel.isPlayerVisible.collectAsState()

        //witch tab is the main tab
        val currentTab by viewModel.currentTab.collectAsState()
        val hasArtistFilter = filterState.currentFilterPath.any { it.categoryId == 2 }

        val scrollLockState =
            remember { ScrollLockState() }   // That is for the singleartistvie's wikidatacard scrolling, it locks the scrolling in order for items to consume the whole scrolling gesture

        //orientation detection
        val configuration = LocalConfiguration.current
        val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val isFullscreen = isLandscape && playerStableState.isVisible

        var miniPlayerHeight by remember { mutableStateOf(0.dp) }
        var playerRootPosition by remember { mutableStateOf(Offset.Zero) }

        // --- System UI control for fullscreen ---
        val systemUiController = rememberSystemUiController()
        val showBars by viewModel.showBars.collectAsState()

        val density = LocalDensity.current
        val topTapThresholdPx = remember { with(density) { 80.dp.toPx() } }

        val view = LocalView.current

        val listState = rememberLazyListState()

        val currentFilterPathId by viewModel.currentFilterPathId.collectAsState()

        val currentMediaEntry by playerViewModel.currentFilterPathMedia.collectAsState()

        /* v1.0.0: Albums hidden — scrollToAlbumsTrigger unused. Restore with onAlbumSelected. */
        //val scrollToAlbumsTrigger = remember { mutableStateOf(0) }

        var hideSearchDropdown by remember { mutableStateOf(false) }

        var isDropdownOpen by remember { mutableStateOf(false) }

        val playlistUiState by playlistViewModel.uiState.collectAsState()
        val playlistVideoKeys by playlistViewModel.selectedVideoKeys.collectAsState()
        val menuAnchor = rememberMenuAnchor()


        val playlistVideos = remember(uiState.videos, playlistVideoKeys) {
            val videosByKey = uiState.videos.associateBy { it.locationId }

            playlistVideoKeys.mapNotNull { key ->
                videosByKey[key]?.let { video ->
                    PlaylistVideoUi(
                        key = video.locationId,
                        title = video.name,
                        artist = null,
                        thumbnailUrl = video.getThumbnailUrl()
                    )
                }
            }
        }

        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current

        val coroutineScope = rememberCoroutineScope()

        var showLoginScreen by remember { mutableStateOf(false) }
        if (showLoginScreen) {
            LoginScreen(
                onLoginSuccess = {
                    showLoginScreen = false
                    // User is now logged in - main screen will refresh automatically
                    // because AuthState changed
                },
                onNavigateBack = { showLoginScreen = false }
            )
            return  // Don't show main screen
        }

        var showAboutScreen by remember { mutableStateOf(false) }
        if (showAboutScreen) {
            AboutScreen(onNavigateBack = { showAboutScreen = false })
            return
        }

        val activePlaylistFilter = filterState.currentFilterPath.firstOrNull {
            it.categoryId == FilterPath.CATEGORY_PLAYLIST
        }

        var lastActivePlaylistFilterId by remember { mutableStateOf<Long?>(null) }


        // Keep the player's current session in sync with playlist reorders.
// When the selected playlist's order changes (drag-to-reorder in PlaylistTab),
// selectedVideoKeys emits the new order; if the player is currently playing
// from that same playlist, rewrite the session's queue so "play next" uses
// the new order.
        LaunchedEffect(playlistVideoKeys) {
            val session = playerSession ?: return@LaunchedEffect
            if (session.playlist.isEmpty()) return@LaunchedEffect

            val orderedVideos = playlistVideoKeys.mapNotNull { key ->
                uiState.videos.firstOrNull { it.locationId == key }
            }
            if (orderedVideos.isEmpty()) return@LaunchedEffect

            // Only rewrite for a pure reorder: the set of video IDs must be identical.
            // If the playlist gained/lost videos, leave the session alone (nextVideo
            // already handles an item that was removed from the list safely).
            val sessionVideoIds = session.playlist
                .mapNotNull { (it as? PlaylistItem.VideoItem)?.video?.id }
                .toSet()
            val newVideoIds = orderedVideos.map { it.id }.toSet()
            if (sessionVideoIds.isEmpty() || sessionVideoIds != newVideoIds) return@LaunchedEffect

            playerViewModel.reorderCurrentSession(
                orderedVideos.map { PlaylistItem.VideoItem(it) }
            )
        }

        LaunchedEffect(
            activePlaylistFilter?.playlistId,
            playlistUiState.isLoaded,
            playlistUiState.playlistsCustomOrder
        ) {
            if (!playlistUiState.isLoaded) return@LaunchedEffect

            val activeId = activePlaylistFilter?.playlistId
            val playlist = activeId?.let { id ->
                playlistUiState.playlistsCustomOrder.firstOrNull { it.id == id }
            }

            // Case 1: the active filter's playlist was deleted → clear the filter.
            if (activeId != null && playlist == null) {
                viewModel.removePlaylistFilter()
                playlistViewModel.onActivePlaylistFilterChanged(null)
                lastActivePlaylistFilterId = null
                return@LaunchedEffect
            }

            // Case 2: the active filter actually changed → sync selected + highlight.
            if (activeId != lastActivePlaylistFilterId) {
                playlistViewModel.onActivePlaylistFilterChanged(activeId)
                if (playlist != null) {
                    viewModel.updatePlaylistFilterName(playlist.id, playlist.name)
                }
                lastActivePlaylistFilterId = activeId
            }
            // Else: playlistsCustomOrder changed for some other reason (rename/delete/add/reorder)
            // while the active filter stayed the same → do nothing. Don't clobber `selected`.
        }

        LaunchedEffect(Unit) {
            playerViewModel.clearBoundsEvent.collect {
                activeCardRelativePosition = IntOffset.Zero
                activeCardSize = null
            }
        }

        LaunchedEffect(isPlayerVisible) {
            playerViewModel.onGlobalPlayerVisibilityChanged(isPlayerVisible)
        }

        LaunchedEffect(isLandscape, playerStableState.isVisible) {
            viewModel.setFullscreen(isLandscape && playerStableState.isVisible)
        }

        LaunchedEffect(showBars, isFullscreen) {
            viewModel.startAutoHideTimer()
        }

        // Apply system UI visibility and colors based on fullscreen state
        // Then replace the system UI control LaunchedEffect with this:
        LaunchedEffect(isFullscreen, showBars) {
            if (isFullscreen) {
                // Immersive sticky flags prevent swipe from revealing bars
                view.systemUiVisibility = (
                        View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                                View.SYSTEM_UI_FLAG_FULLSCREEN or
                                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        )
                // Control visibility via Accompanist (only shows bars when showBars=true)
                systemUiController.isStatusBarVisible = showBars
                systemUiController.isNavigationBarVisible = showBars
            } else {
                // Restore normal UI
                systemUiController.isStatusBarVisible = true
                systemUiController.isNavigationBarVisible = true
                view.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE
            }
        }

        BackHandler {
            when {
                showLoginScreen -> showLoginScreen = false
                showAboutScreen -> showAboutScreen = false
                leftDrawerState == DrawerState.OPEN -> viewModel.toggleLeftDrawer()
                else -> {
                    hideSearchDropdown = true
                    viewModel.handleBackPress { (context as? Activity)?.finish() }
                }
            }
        }


            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (isFullscreen) Modifier else Modifier.padding(horizontal = 0.dp))
            ) {
                // --- Chips row measurement ---
                val chipsHeightPx = remember { mutableIntStateOf(0) }
                val toolbarHeightPx = remember { mutableIntStateOf(0) }
                val toolbarOffset = remember { mutableFloatStateOf(0f) }
                val expandToolbar = { toolbarOffset.floatValue = 0f }

                val nestedScrollConnection = remember(scrollLockState, isDropdownOpen) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(
                            available: Offset,
                            source: NestedScrollSource
                        ): Offset {
                            // If the search dropdown is open, do NOT move the toolbar
                            if (isDropdownOpen) {
                                return Offset.Zero
                            }
                            // Original logic for wiki card lock and toolbar movement
                            if (scrollLockState.isLocked) {
                                return Offset.Zero
                            }
                            val delta = available.y
                            val newOffset = (toolbarOffset.floatValue + delta)
                                .coerceIn(-toolbarHeightPx.intValue.toFloat(), 0f)
                            val consumed = newOffset - toolbarOffset.floatValue
                            toolbarOffset.floatValue = newOffset
                            return Offset(0f, consumed)
                        }
                    }
                }

                val videosToShow = if (filterState.currentFilterPath.isEmpty()) {
                    uiState.videos
                } else {
                    uiState.filteredVideos
                }
                /* v1.0.0: Albums hidden — albumsToShow unused. Restore with AlbumsListContent. */
                //val albumsToShow = uiState.filteredAlbums
                /* v1.0.0: Albums hidden — albumsListState unused. Restore with AlbumsListContent. */
                //val albumsListState = rememberLazyListState()

                LaunchedEffect(pendingSuggestedVideoId, currentTab, videosToShow) {
                    val targetId = pendingSuggestedVideoId ?: return@LaunchedEffect
                    if (currentTab != MainTab.VIDEOS) return@LaunchedEffect

                    val index = videosToShow.indexOfFirst { it.locationId == targetId }
                    if (index == -1) {
                        pendingSuggestedVideoId = null
                        return@LaunchedEffect
                    }

                    withFrameNanos { }
                    listState.animateScrollToItem(index)
                    pendingSuggestedVideoId = null
                }

                // Scroll to the currently playing video (if any)
                fun scrollToPlayingVideo() {
                    if (playerStableState.currentTypeOfMedia == 0) {
                        val currentYoutubeId = playerStableState.currentVideoId
                        if (currentYoutubeId != null) {
                            val index = videosToShow.indexOfFirst { video ->
                                extractYouTubeVideoId(video.path) == currentYoutubeId
                            }
                            if (index != -1) {
                                coroutineScope.launch {
                                    listState.animateScrollToItem(index)
                                }
                            }
                        }
                    }
                }



                fun returnToPlayingCard() {
                    val playingVideoId = playerStableState.currentVideoId

                    if (playingVideoId.isNullOrBlank()) {
                        Toast.makeText(context, "No video is playing", Toast.LENGTH_SHORT).show()
                        return
                    }

                    // Return to the Videos tab before searching and scrolling its list.
                    viewModel.setCurrentTab(MainTab.VIDEOS)
                    playerViewModel.setCurrentTab(MainTab.VIDEOS)

                    coroutineScope.launch {
                        val videoIndex =
                            viewModel.findPreviousFilterPathContainingVideo(playingVideoId)

                        if (videoIndex != null) {
                            listState.animateScrollToItem(videoIndex)
                        } else {
                            Toast.makeText(
                                context,
                                "No previous filter path contains the playing video",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }



                /* v1.0.0: Albums hidden — scrollToPlayingAlbum unused. Restore when Albums tab returns. */
                // Scroll to the currently playing album (if any)
//                fun scrollToPlayingAlbum() {
//                    if (playerStableState.currentTypeOfMedia == 1) {
//                        val activeCardId = playerStableState.activeCardId
//                        if (activeCardId != null && activeCardId.startsWith("album_")) {
//                            val albumId = activeCardId.removePrefix("album_").toIntOrNull()
//                            if (albumId != null) {
//                                val index = uiState.filteredAlbums.indexOfFirst { it.albumId == albumId }
//                                if (index != -1) {
//                                    coroutineScope.launch {
//                                        albumsListState.animateScrollToItem(index)
//                                    }
//                                }
//                            }
//                        }
//                    }
//                }

                // ----- CHIPS ROW (fixed) -----
                if (!isFullscreen) {
                    ActiveFilterChipsRow(
                        filterPath = filterState.currentFilterPath,
                        onMenuClick = { viewModel.toggleLeftDrawer() },
                        onChipClick = { categoryId, entityId, entityName ->
                            viewModel.handleChipSelection(categoryId, entityId, entityName, false)
                        },
                        onPlaylistChipClick = { viewModel.removePlaylistFilter() },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .onGloballyPositioned { coordinates ->
                                chipsHeightPx.intValue = coordinates.size.height
                            }
                            .background(MaterialTheme.colorScheme.background)
                            .zIndex(7f)
                    )
                }

                // LOCK all the scrolling gestures to ensure that a nested item consume all of it
                CompositionLocalProvider(LocalScrollLock provides scrollLockState) {
                    // ----- PULL TO REFRESH + CONTENT -----
                    //for hiding the top bar when on fullscreen
                    val topPadding = if (isFullscreen) {
                        0.dp
                    } else {
                        with(LocalDensity.current) { chipsHeightPx.intValue.toDp() }
                    }

                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = {
                            viewModel.triggerShuffle()

                            viewModel.refreshHistory()
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topPadding)
                    ) {
                        // This Box contains toolbar, list, and player
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .nestedScroll(nestedScrollConnection)
                                .onGloballyPositioned { coordinates ->
                                    contentBoxRootPosition = IntOffset(
                                        x = coordinates.positionInRoot().x.roundToInt(),
                                        y = coordinates.positionInRoot().y.roundToInt()
                                    )
                                }
                        ) {

                            if (isDropdownOpen) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            focusManager.clearFocus()
                                            keyboardController?.hide()
                                        }
                                        .zIndex(5f)
                                )
                            }

                            // ----- TOOLBAR (unchanged) -----
                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coordinates ->
                                        toolbarHeightPx.intValue = coordinates.size.height
                                    }
                                    .offset {
                                        IntOffset(0, toolbarOffset.floatValue.roundToInt())
                                    }
                                    .background(MaterialTheme.colorScheme.background)
                                    .zIndex(6f)
                            ) {
                                toolbarBox(
                                    onVideoTabClick = { scrollToPlayingVideo() },
                                    //v1.0.0: Albums tab hidden — onAlbumTabClick is now a no-op.
                                    onAlbumTabClick = { /* no-op */ },  //onAlbumTabClick = { scrollToPlayingAlbum() },
                                    onExpandToolbar = expandToolbar,
                                    onTabSelected = { tab ->
                                        viewModel.setCurrentTab(tab)          // MainViewModel
                                        playerViewModel.setCurrentTab(tab)    // PlayerViewModel (new)
                                    },
                                    hideSearchDropdown = hideSearchDropdown,
                                    onDropdownVisibilityChanged = { isDropdownOpen = it },
                                    onSearchBarClicked = { hideSearchDropdown = false },
                                    onVideoSuggestionClick = { video ->
                                        pendingSuggestedVideoId = video.locationId
                                        viewModel.setCurrentTab(MainTab.VIDEOS)
                                        playerViewModel.setCurrentTab(MainTab.VIDEOS)
                                    },
                                    onReturnToPlayingCard = { returnToPlayingCard() }
                                )
                            }

                            // ----- VIDEO LIST (unchanged) -----
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(
                                        top = with(LocalDensity.current) {
                                            (toolbarHeightPx.intValue + toolbarOffset.floatValue)
                                                .coerceAtLeast(0f)
                                                .toDp()
                                        }
                                    )
                            ) {
                                if (!isFullscreen) {
                                    //depending of witch tab of the toolbarbox is selected give me the relevant screen
                                    when (currentTab) {
                                        MainTab.VIDEOS -> {
                                            // Flips true exactly once, the first time both the video flow has emitted
                                            // AND the initial filter pass has finished. After that, never show skeleton again.


                                            val showSkeleton =
                                                !uiState.hasLoadedVideos &&
                                                        !filterState.isFiltering &&
                                                        loadingState != LoadingState.ERROR

                                            Crossfade(
                                                targetState = showSkeleton,
                                                animationSpec = tween(durationMillis = 300),
                                                label = "videoListCrossfade"
                                            ) { isSkeleton ->
                                                if (isSkeleton) {
                                                    VideoListSkeleton()
                                                } else {
                                                    VideoListContent(
                                                        listState = listState,
                                                        onRefresh = { viewModel.safeRefreshDataFromAPI() },
                                                        onActiveCardBoundsChanged = { cardId, rootPosition, size ->
                                                            if (cardId == playerStableState.activeCardId) {
                                                                activeCardRelativePosition = rootPosition - contentBoxRootPosition
                                                                activeCardSize = size
                                                            }
                                                        },
                                                        onVideoLongPressAtRoot = { videoKey, rootOffset ->
                                                            menuAnchor.offset = rootOffset
                                                            playlistViewModel.openVideoMenu(videoKey)
                                                        },
                                                        onPlaylistBadgeClickAtRoot = { videoKey, rootOffset ->
                                                            menuAnchor.offset = rootOffset
                                                            playlistViewModel.openVideoPlaylists(videoKey)
                                                        },
                                                        onCardTitleClick = { videoId ->
                                                            viewModel.onCardTitleClick(videoId)
                                                        }
                                                    )
                                                }
                                            }
                                        }
//                                            * ALBUMS SCREEN HIDDEN FOR v1.0.0 GOOGLE PLAY RELEASE
//                                            * ============================================================
//                                            * AlbumsListContent is never rendered in this release.
//                                            * The full original block is preserved below for future restore.
//                                            *
//                                        MainTab.ALBUMS -> {
//                                            // ✅ No LaunchedEffect – no auto‑selection of first album
//                                            AlbumsListContent(
//                                                playerViewModel = playerViewModel,
//                                                listState = albumsListState,
//                                                viewModel = viewModel,
//                                                onActiveCardBoundsChanged = { cardId, position, size ->
//                                                    if (cardId == playerStableState.activeCardId) {
//                                                        val relativePos = position - contentBoxRootPosition
//                                                        activeCardRelativePosition = relativePos
//                                                        activeCardSize = size
//                                                    }
//                                                },
//                                                onRefresh = { viewModel.safeRefreshDataFromAPI() }
//                                            )
//                                        }
                                        MainTab.ALBUMS -> { /* hidden for v1.0.0 — nothing renders */
                                        }


                                        MainTab.ARTISTS -> ArtistContent(
                                            modifier = Modifier.fillMaxSize(),
                                            onRefresh = { viewModel.shuffleArtists() },
                                            onArtistSelected = { artist ->
                                                viewModel.handleChipSelection(
                                                    FilterPath.CATEGORY_ARTIST,
                                                    artist.id,
                                                    artist.fullName,
                                                    true // add filter
                                                )
                                            },
                                            onAlbumSelected = { album ->
//                                                * v1.0.0: Albums hidden everywhere.
//                                                * Album-card tap inside Artists screen is now a no-op.
//                                                * Full original behavior preserved below for future restore.
//                                                val alreadyFiltered =
//                                                    filterState.currentFilterPath.any {
//                                                        it.categoryId == FilterPath.CATEGORY_ARTIST && it.entityId == album.artistId
//                                                    }
//                                                if (!alreadyFiltered && album.artistId != null) {
//                                                    viewModel.handleChipSelection(
//                                                        FilterPath.CATEGORY_ARTIST,
//                                                        album.artistId,
//                                                        album.artistFullName ?: "Unknown Artist",
//                                                        true
//                                                    )
//                                                }
//                                                // Always scroll to albums section after clicking an album card
//                                                scrollToAlbumsTrigger.value++
                                            },
                                            playerViewModel = playerViewModel,
                                            viewModel = viewModel
                                        )

                                        MainTab.HISTORY -> HistoryContent(
                                            modifier = Modifier.fillMaxSize(),
                                            viewModel = viewModel,
                                            playerViewModel = playerViewModel,
                                            onHeaderLongPress = { item, _ ->
                                                if (item.filterPathId == currentFilterPathId) {
                                                    Toast.makeText(
                                                        context,
                                                        "Cannot delete the history card of the current filter path",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                } else {
                                                    pendingDeleteHistoryItem = item
                                                }
                                            },
                                            onVideoLongPress = { video, offset ->
                                                menuAnchor.offset = offset
                                                playlistViewModel.openVideoMenu(video.locationId)
                                            },
                                            onRefresh = { viewModel.refreshHistory() }
                                        )

                                        MainTab.PLAYLISTS -> PlaylistTab(
                                            state = playlistUiState,
                                            videos = playlistVideos,
                                            menuAnchor = menuAnchor,
                                            onHeaderLongPress = { id -> playlistViewModel.onPlaylistLongPressed(id) },
                                            onHeaderTap = {
                                                when (val action = playlistViewModel.onHeaderTapped()) {
                                                    is PlaylistFilterAction.ApplyFilter -> {
                                                        val playlist = playlistUiState.playlistsCustomOrder
                                                            .firstOrNull { it.id == action.playlistId }

                                                        if (playlist != null) {
                                                            viewModel.selectPlaylistFilter(playlist.id, playlist.name)
                                                        }
                                                    }

                                                    PlaylistFilterAction.ClearFilter ->
                                                        viewModel.removePlaylistFilter()

                                                    PlaylistFilterAction.NoPlaylist -> Unit
                                                }
                                            },
                                            currentPlayingKey = playerStableState.activeCardId,
                                            onDropdownClick = playlistViewModel::openPlaylistDropdown,
                                            onPlusClick = playlistViewModel::openNewPlaylist,
                                            onVideoClick = { item ->
                                                val video = uiState.videos.firstOrNull { it.locationId == item.key }
                                                val youtubeId = video?.let { extractYouTubeVideoId(it.path) }
                                                if (video == null || youtubeId == null) return@PlaylistTab

                                                val activePlaylistId = filterState.currentFilterPath
                                                    .firstOrNull { it.categoryId == FilterPath.CATEGORY_PLAYLIST }
                                                    ?.playlistId
                                                val isPlaylistActive = activePlaylistId != null &&
                                                        activePlaylistId == playlistUiState.selected?.id

                                                if (isPlaylistActive) {
                                                    // Playlist chip is in the filter path → keep playlist-filtered queue.
                                                    val orderedVideos = playlistVideoKeys.mapNotNull { key ->
                                                        uiState.videos.firstOrNull { it.locationId == key }
                                                    }
                                                    val startIndex = orderedVideos.indexOfFirst { it.locationId == item.key }
                                                    playerViewModel.loadVideo(
                                                        videoId = youtubeId,
                                                        cardId = video.locationId,
                                                        currentFilterPath = filterState.currentFilterPath,
                                                        startInMiniMode = true,
                                                        mediaDbId = video.id,
                                                        filterPathId = currentFilterPathId,
                                                        typeOfMedia = 0,
                                                        playlist = orderedVideos.map { PlaylistItem.VideoItem(it) },
                                                        startIndex = startIndex
                                                    )
                                                } else {
                                                    // Not active: load directly, no replacement queue (history-card behavior).
                                                    playerViewModel.loadVideo(
                                                        videoId = youtubeId,
                                                        cardId = video.locationId,
                                                        currentFilterPath = filterState.currentFilterPath,
                                                        startInMiniMode = true,
                                                        mediaDbId = video.id,
                                                        filterPathId = currentFilterPathId,
                                                        typeOfMedia = 0,
                                                        playlist = emptyList(),
                                                        startIndex = 0
                                                    )
                                                }
                                            },
                                            onVideoLongPress = { item ->
                                                playlistUiState.selected?.let { playlist ->
                                                    playlistViewModel.openPlaylistVideoMenu(item.key, playlist.id)
                                                }
                                            },
                                            onVideosReordered = playlistViewModel::onVideosReordered
                                        )
                                    }
                                }
                            }

                            // ----- PLAYER (draggable mini player) -----
                            // ----- PLAYER -----
                            if (playerStableState.isVisible) {
                                val density = LocalDensity.current

                                val isMiniPlayer = playerStableState.isInMiniMode && !isFullscreen
                                var miniPlayerDragOffset by remember { mutableStateOf(Offset.Zero) }
                                var miniSnapJob by remember { mutableStateOf<Job?>(null) }
                                val dismissThresholdPx = with(density) { 210.dp.toPx() } //that sets the distanse to close for the 'dragg to close gesture'

                                LaunchedEffect(isMiniPlayer) {
                                    if (isMiniPlayer) {
                                        miniPlayerDragOffset = Offset.Zero
                                    }
                                }

                                // FIX 2 + 3: the drag detector must sit BEFORE graphicsLayer in the
                                // modifier chain. Otherwise it measures finger positions inside the layer
                                // that is itself being moved, which shrinks the deltas and makes
                                // drag-to-close almost impossible to reach.
                                val miniCardDragModifier = if (isMiniPlayer) {
                                    val activeVideoKey = playerStableState.activeCardId

                                    Modifier.pointerInput(
                                        playerStableState.playerInstanceId,
                                        currentFilterPathId,
                                        activeVideoKey
                                    ) {
                                        val horizontalPaddingPx = with(density) { 8.dp.toPx() }
                                        val verticalPaddingPx = with(density) { 8.dp.toPx() }
                                        val controlsWidthPx = with(density) { 40.dp.toPx() }
                                        val controlsGapPx = with(density) { 4.dp.toPx() }

                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            // Grabbing the card mid-animation stops the spring.
                                            miniSnapJob?.cancel()

                                            // The video area is deliberately excluded from dragging. The card
                                            // padding and the control strip remain available as drag surfaces.
                                            val videoLeft = horizontalPaddingPx
                                            val videoRight =
                                                size.width - horizontalPaddingPx - controlsWidthPx - controlsGapPx
                                            val videoTop = verticalPaddingPx
                                            val videoBottom = size.height - verticalPaddingPx

                                            val startedOnVideo =
                                                down.position.x >= videoLeft &&
                                                        down.position.x <= videoRight &&
                                                        down.position.y >= videoTop &&
                                                        down.position.y <= videoBottom

                                            if (startedOnVideo) {
                                                // Observe without consuming so the YouTube player keeps its gestures.
                                                var pointerStillDown = true
                                                while (pointerStillDown) {
                                                    val event = awaitPointerEvent()
                                                    val change =
                                                        event.changes.firstOrNull { it.id == down.id }
                                                    pointerStillDown = change?.pressed == true
                                                }
                                            } else {
                                                var totalDrag = Offset.Zero
                                                var dragging = false
                                                var longPressFired = false
                                                var pointerStillDown = true
                                                val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                                                val downTime = System.currentTimeMillis()

                                                while (pointerStillDown) {
                                                    val event = if (!dragging && !longPressFired) {
                                                        val remaining = longPressTimeout - (System.currentTimeMillis() - downTime)
                                                        if (remaining > 0) {
                                                            withTimeoutOrNull(remaining) { awaitPointerEvent() }
                                                        } else {
                                                            awaitPointerEvent()
                                                        }
                                                    } else {
                                                        awaitPointerEvent()
                                                    }

                                                    if (event == null) {
                                                        // Long-press timeout reached on non-video area → open video menu.
                                                        if (!dragging && !longPressFired) {
                                                            longPressFired = true
                                                            activeVideoKey?.let { key ->
                                                                menuAnchor.offset = playerRootPosition + down.position
                                                                playlistViewModel.openVideoMenu(key)
                                                            }
                                                        }
                                                        continue
                                                    }

                                                    val change = event.changes.firstOrNull { it.id == down.id }
                                                    if (change == null || !change.pressed) {
                                                        pointerStillDown = false
                                                    } else if (!longPressFired) {
                                                        val delta = change.position - change.previousPosition
                                                        if (!dragging) {
                                                            totalDrag += delta
                                                            if (totalDrag.getDistance() > viewConfiguration.touchSlop) {
                                                                dragging = true
                                                                miniPlayerDragOffset += totalDrag
                                                                change.consume()
                                                            }
                                                        } else {
                                                            miniPlayerDragOffset += delta
                                                            change.consume()
                                                        }
                                                    }
                                                }

                                                if (dragging) {
                                                    if (miniPlayerDragOffset.getDistance() >= dismissThresholdPx) {
                                                        playerViewModel.closePlayer(currentFilterPathId)
                                                    } else {
                                                        miniSnapJob = coroutineScope.launch {
                                                            animate(
                                                                typeConverter = Offset.VectorConverter,
                                                                initialValue = miniPlayerDragOffset,
                                                                targetValue = Offset.Zero,
                                                                animationSpec = spring(
                                                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                                                    stiffness = Spring.StiffnessLow
                                                                )
                                                            ) { value, _ -> miniPlayerDragOffset = value }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Modifier
                                }

                                val playerModifier = when {
                                    // FIX 1: fullscreen looks like a rounded card with a thin margin.
                                    // Add top = 6.dp if you also want a margin above it.
                                    isFullscreen -> Modifier
                                        .fillMaxSize()
                                        .zIndex(10f)
                                        .pointerInput(playerStableState.activeCardId) {
                                            detectTapGestures(
                                                onTap = { offset ->
                                                    if (offset.y < topTapThresholdPx) viewModel.setShowBars(true)
                                                },
                                                onLongPress = { offset ->
                                                    playerStableState.activeCardId?.let { key ->
                                                        menuAnchor.offset = playerRootPosition + offset
                                                        playlistViewModel.openVideoMenu(key)
                                                    }
                                                }
                                            )
                                        }

                                    isMiniPlayer -> Modifier
                                        .padding(end = 6.dp, bottom = 6.dp)
                                        .size(width = 300.dp, height = 200.dp)
                                        .align(Alignment.BottomEnd)
                                        .then(miniCardDragModifier)   // before graphicsLayer on purpose
                                        .graphicsLayer {
                                            translationX = miniPlayerDragOffset.x
                                            translationY = miniPlayerDragOffset.y
                                        }
                                        .shadow(
                                            elevation = 4.dp,
                                            shape = AbsoluteRoundedCornerShape(
                                                topLeft = 0.dp,
                                                topRight = 4.dp,
                                                bottomRight = 4.dp,
                                                bottomLeft = 0.dp
                                            ),
                                            clip = false
                                        )
                                        .zIndex(5f)

                                    else -> {
                                        // Attach the persistent player overlay to the active card.
                                        activeCardSize?.let { size ->
                                            Modifier
                                                .size(
                                                    width = with(density) { size.width.toDp() },
                                                    height = with(density) { size.height.toDp() }
                                                )
                                                .graphicsLayer {
                                                    // Read position here so position changes update the layer,
                                                    // rather than recomposing SmartYoutubePlayerHost.
                                                    val position = activeCardRelativePosition
                                                    translationX = position.x.toFloat()
                                                    translationY = position.y.toFloat()
                                                }
                                                .zIndex(5f)
                                        } ?: Modifier.size(0.dp)
                                    }
                                }

                                Card(
                                    modifier = playerModifier   // <-- no .then(miniCardDragModifier) here
                                        .onGloballyPositioned { coordinates ->
                                            miniPlayerHeight = with(density) { coordinates.size.height.toDp() }
                                            playerRootPosition = coordinates.positionInRoot()
                                        },
                                    shape = if (isMiniPlayer) {
                                        AbsoluteRoundedCornerShape(
                                            topLeft = 0.dp,
                                            topRight = 12.dp,
                                            bottomRight = 12.dp,
                                            bottomLeft = 0.dp
                                        )
                                    } else {
                                        RectangleShape
                                    },
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isMiniPlayer) {
                                            MaterialTheme.colorScheme.surfaceVariant //Color(0xFF262230) // Set your desired mini player card color here
                                        } else {
                                            Color.Transparent
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .then(
                                                if (isMiniPlayer) {
                                                    Modifier.padding(
                                                        horizontal = 8.dp,
                                                        vertical = 4.dp
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Keep exactly one player host and keep its key independent of mini mode.
                                        SmartYoutubePlayerHost(
                                            key = playerStableState.playerInstanceId,
                                            videoId = playerStableState.currentVideoId,
                                            isFullscreen = isFullscreen,
                                            isMiniMode = isMiniPlayer,
                                            onPlayerReady = { player ->
                                                playerViewModel.setPlayer(player)
                                            },
                                            onWebViewReady = { webView ->
                                                webView.post {
                                                    webView.setPadding(0, 0, 0, 0)
                                                    webView.isScrollContainer = false
                                                    webView.isVerticalScrollBarEnabled = false
                                                    webView.isHorizontalScrollBarEnabled = false
                                                    webView.setInitialScale(100)
                                                    webView.layoutParams =
                                                        webView.layoutParams.apply {
                                                            width =
                                                                ViewGroup.LayoutParams.MATCH_PARENT
                                                            height =
                                                                ViewGroup.LayoutParams.MATCH_PARENT
                                                        }
                                                    webView.requestLayout()
                                                }
                                            },
                                            onVideoEnded = {
                                                playerViewModel.nextVideo(
                                                    startInMiniMode = currentTab != MainTab.VIDEOS
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                        )

                                        if (isMiniPlayer) {
                                            Spacer(modifier = Modifier.width(4.dp))

                                            Column(
                                                modifier = Modifier
                                                    .width(35.dp)
                                                    .fillMaxHeight()
                                                    .padding(top = 8.dp, bottom = 8.dp),
                                                verticalArrangement = Arrangement.SpaceBetween,
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally , verticalArrangement = Arrangement.spacedBy(8.dp) ) {
                                                    MiniPlayerControl(
                                                        icon = Icons.Default.Close,
                                                        description = "Close mini player",
                                                        onClick = { playerViewModel.closePlayer(currentFilterPathId) }
                                                    )
                                                    MiniPlayerControl(
                                                        icon = Icons.Default.ArrowBack,
                                                        description = "Back",
                                                        onClick = { returnToPlayingCard() }
                                                    )
                                                    if (currentVideoPlaylists.isNotEmpty()) {
                                                        var miniChipPos by remember { mutableStateOf(Offset.Zero) }
                                                        PlaylistChipCircular(
                                                            onClick = {
                                                                playerStableState.activeCardId?.let { key ->
                                                                    menuAnchor.offset = miniChipPos
                                                                    playlistViewModel.openVideoPlaylists(key)
                                                                }
                                                            },
                                                            modifier = Modifier.onGloballyPositioned { miniChipPos = it.positionInRoot() }
                                                        )
                                                    }
                                                }
                                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp) ) {
                                                    MiniPlayerControl(
                                                        icon = Icons.Default.SkipPrevious,
                                                        description = "Previous video",
                                                        enabled = canGoPrevious,
                                                        onClick = { playerViewModel.previousVideo() }
                                                    )
                                                    MiniPlayerControl(
                                                        icon = Icons.Default.SkipNext,
                                                        description = "Next video",
                                                        enabled = canGoNext,
                                                        onClick = { playerViewModel.nextVideo() }
                                                    )
                                                }
                                            }
                                        } else if (isFullscreen) {
                                            FullscreenControlsColumn(
                                                onClose = { playerViewModel.closePlayer(currentFilterPathId) },
                                                onPrevious = { playerViewModel.previousVideo() },
                                                canGoPrevious = canGoPrevious,
                                                canGoNext = canGoNext,
                                                onNext = { playerViewModel.nextVideo() },
                                                hasPlaylists = currentVideoPlaylists.isNotEmpty(),
                                                onPlaylistClick = { chipPos ->
                                                    playerStableState.activeCardId?.let { key ->
                                                        menuAnchor.offset = chipPos
                                                        playlistViewModel.openVideoPlaylists(key)
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxHeight()
                                                    .zIndex(10f)
                                                    .width(50.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }



                }

                // ----- LEFT DRAWER with scrim -----
                // ----- LEFT DRAWER with scrim (always composed, animated in draw/layout phase) -----
                val isDrawerOpen = leftDrawerState == DrawerState.OPEN

// Scrim: only intercepts touches while the drawer is open
                // Scrim: pointer handling exists ONLY while the drawer is open
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = drawerProgress.value }
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                        .then(
                            if (isDrawerOpen) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { viewModel.toggleLeftDrawer() }
                            } else {
                                Modifier
                            }
                        )
                        .zIndex(7f)
                )

                LeftDrawer(
                    isOpen = isDrawerOpen,
                    onClose = { viewModel.toggleLeftDrawer() },
                    onRefreshClick = { viewModel.safeRefreshDataFromAPI() },
                    onClearHistoryClick = {
                        playerViewModel.closePlayer()
                        viewModel.clearHistory()
                    },
                    onLoginClick = { showLoginScreen = true },
                    onAboutClick = { showAboutScreen = true },
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(280.dp)
                        .graphicsLayer {
                            // slides by exactly its own width, no hard-coded -320.dp
                            translationX = -(1f - drawerProgress.value) * size.width
                        }
                        .zIndex(8f)
                )

                YouTubeLikeBottomSheet(
                    viewModel = viewModel,
                    uiState = uiState,
                    filterState = filterState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .zIndex(8f)
                )

                if (showError && errorMessage != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(Dimens.largePadding)
                            .zIndex(9f),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Snackbar(
                            action = {
                                TextButton(onClick = { viewModel.dismissError() }) {
                                    Text("Dismiss")
                                }
                            },
                            modifier = Modifier.padding(Dimens.commonPadding)
                        ) {
                            Text(errorMessage!!)
                        }
                    }
                }



                pendingDeleteHistoryItem?.let { item ->
                    AlertDialog(
                        onDismissRequest = { pendingDeleteHistoryItem = null },
                        title = { Text("Delete history card") },
                        text = { Text("Remove this filter path and its media from history?") },
                        confirmButton = {
                            TextButton(onClick = {
                                viewModel.deleteSpecificHistoryCard(item)
                                pendingDeleteHistoryItem = null
                            }) { Text("Delete") }
                        },
                        dismissButton = {
                            TextButton(onClick = { pendingDeleteHistoryItem = null }) { Text("Cancel") }
                        }
                    )
                }


                PlaylistMenuHost(
                    viewModel = playlistViewModel,
                    anchor = menuAnchor,
                    onShareVideo = { videoKey ->
                        val videoId = uiState.videos
                            .firstOrNull { it.locationId == videoKey }
                            ?.let { extractYouTubeVideoId(it.path) }

                        shareYouTubeVideo(context, videoId)
                    },
                    onReportVideo = { videoKey ->
                        val video = uiState.videos.firstOrNull { it.locationId == videoKey }
                        val videoId = video?.let { extractYouTubeVideoId(it.path) }
                        sendVideoReportEmail(context, video?.name, videoId)
                    },
                    onBrowseVideo = { videoKey ->
                        val videoId = uiState.videos
                            .firstOrNull { it.locationId == videoKey }
                            ?.let { extractYouTubeVideoId(it.path) }

                        openYoutubeInBrowser(context, videoId)
                    },
                    onMessage = { message ->
                        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    },
                    onOpenPlaylistTab = {
                        viewModel.setCurrentTab(MainTab.PLAYLISTS)
                        playerViewModel.setCurrentTab(MainTab.PLAYLISTS)
                        // Defensive: if setCurrentTab alone doesn't minimize in your build,
                        // this guarantees the card-mode anchor is dropped.
                        if (playerStableState.isVisible && !playerStableState.isInMiniMode) {
                            playerViewModel.minimizePlayer()
                        }
                    },
                    modifier = Modifier.zIndex(20f)
                )
            }

    }

    @Composable
    fun toolbarBox(
        onTabSelected: (MainTab) -> Unit,
        hideSearchDropdown: Boolean,
        onSearchBarClicked: () -> Unit,
        onDropdownVisibilityChanged: (Boolean) -> Unit,
        onVideoTabClick: () -> Unit,
        onAlbumTabClick: () -> Unit,
        onExpandToolbar: () -> Unit,
        onReturnToPlayingCard: () -> Unit,
        onVideoSuggestionClick: (Video) -> Unit
    ) {

        SmartSearchBar(
            hideSearchDropdown = hideSearchDropdown,
            onExpandToolbar = onExpandToolbar,
            onSearchBarClicked = {
                onSearchBarClicked()
            },
            onVideoSuggestionClick = onVideoSuggestionClick,
            onDropdownVisibilityChanged = onDropdownVisibilityChanged,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
        )
        // rest of the function unchanged
        VideoStatsRow(
            onVideoTabClick = onVideoTabClick,
            onAlbumTabClick = onAlbumTabClick,
            onTabSelected = onTabSelected,
            onReturnToPlayingCard = onReturnToPlayingCard,
            modifier = Modifier.fillMaxWidth()
        )
    }


    @Composable
    private fun MiniPlayerControl(
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        description: String,
        onClick: () -> Unit,
        enabled: Boolean = true
    ) {
        Box(
            modifier = Modifier
                .size(25.dp)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                modifier = Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f)
            )
        }
    }