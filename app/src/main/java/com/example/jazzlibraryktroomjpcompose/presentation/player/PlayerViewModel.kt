// PlayerViewModel.kt
    package com.example.jazzlibraryktroomjpcompose.presentation.player
    
    import android.util.Log
    import androidx.lifecycle.ViewModel
    import androidx.lifecycle.viewModelScope
    import com.example.jazzlibraryktroomjpcompose.data.local.db.JazzDatabase
    import com.example.jazzlibraryktroomjpcompose.data.local.db.daos.FilterPathContainsMediaDao
    import com.example.jazzlibraryktroomjpcompose.data.local.db.entities.FilterPathContainsMediaRoomEntity
    import com.example.jazzlibraryktroomjpcompose.data.player.YouTubePlayerControllerImpl
    import com.example.jazzlibraryktroomjpcompose.domain.models.FilterPath
    import com.example.jazzlibraryktroomjpcompose.domain.models.Video
    import com.example.jazzlibraryktroomjpcompose.domain.player.VideoPlayerController
    import com.example.jazzlibraryktroomjpcompose.domain.repository.SongRepository
    import com.example.jazzlibraryktroomjpcompose.ui.main.MainTab
    import com.pierfrancescosoffritti.androidyoutubeplayer.BuildConfig
    import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer
    import dagger.hilt.android.lifecycle.HiltViewModel
    import kotlinx.coroutines.flow.*
    import kotlinx.coroutines.launch
    import javax.inject.Inject

    import kotlinx.coroutines.flow.asStateFlow
    import kotlinx.coroutines.flow.MutableStateFlow
    import kotlinx.coroutines.flow.StateFlow
    import java.util.UUID
    
    private const val TAG = "PlayerViewModel"
    
    @HiltViewModel
    class PlayerViewModel @Inject constructor(
        private val playerController: VideoPlayerController,
        private val database: JazzDatabase,
        private val songRepository: SongRepository
    ) : ViewModel() {
    
        private var currentFilterPathId: Int? = null

        private val _stableState = MutableStateFlow(PlayerStableState())
        val stableState: StateFlow<PlayerStableState> = _stableState.asStateFlow()

        private val _dynamicState = MutableStateFlow(PlayerDynamicState())

        private var playerInstanceCounter = 0

        // UI state
        private val _uiState = MutableStateFlow(PlayerUiState())
        val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()
    
        // Event channel for communication with the UI (MainScreen)
        private val _playerEvents = MutableSharedFlow<PlayerEvent>()

        private val filterPathContainsMediaDao: FilterPathContainsMediaDao
            get() = database.filterPathContainsMediaDao()
    
        val currentVideoDbIdState: StateFlow<Int?> = _uiState
            .map { it.currentVideoDbId }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null
            )
    
        // Add a new StateFlow
        private val _currentFilterPathMedia = MutableStateFlow<FilterPathContainsMediaRoomEntity?>(null)
        val currentFilterPathMedia: StateFlow<FilterPathContainsMediaRoomEntity?> = _currentFilterPathMedia.asStateFlow()
    
        // ========== 1. Tab change auto‑minimize ==========
        private val _currentTab = MutableStateFlow(MainTab.VIDEOS)
        val currentTab: StateFlow<MainTab> = _currentTab.asStateFlow()
    
        fun setCurrentTab(tab: MainTab) {
            _currentTab.value = tab
            // Auto‑minimize player when leaving Videos tab
            if (tab != MainTab.VIDEOS && _uiState.value.isVisible && !_uiState.value.isInMiniMode) {
                minimizePlayer()
            }
        }
    
        // ========== 2. Event when a new video is loaded (for history refresh) ==========
        private val _videoChangedEvent = MutableSharedFlow<Unit>()
        val videoChangedEvent: SharedFlow<Unit> = _videoChangedEvent.asSharedFlow()

        private val _playerSession = MutableStateFlow<PlayerSession?>(null)
        val playerSession: StateFlow<PlayerSession?> = _playerSession.asStateFlow()

        private val _isCardVisible = MutableStateFlow(false)
        private val _globalPlayerVisible = MutableStateFlow(true)

        // Add this with your other event flows
        private val _clearBoundsEvent = MutableSharedFlow<Unit>()
        val clearBoundsEvent: SharedFlow<Unit> = _clearBoundsEvent.asSharedFlow()

        // PlayerViewModel.kt
        private val _isActiveCardVisible = MutableStateFlow(false)
        val isActiveCardVisible: StateFlow<Boolean> = _isActiveCardVisible.asStateFlow()

        fun onCardVisibilityChanged(isVisible: Boolean) {
            Log.d("ShuffleDebug-Album", "👁️ onCardVisibilityChanged: isVisible=$isVisible, activeCardId=${_uiState.value.activeCardId}")
            Log.d(TAG, "🚨 onCardVisibilityChanged called: isVisible=$isVisible")
            Log.d(TAG, "   current _isActiveCardVisible.value = ${_isActiveCardVisible.value}")
            Log.d(TAG, "   current _globalPlayerVisible.value = $_globalPlayerVisible.value")
            Log.d(TAG, "   current uiState.isVisible = ${_uiState.value.isVisible}")
            Log.d(TAG, "   current uiState.isInMiniMode = ${_uiState.value.isInMiniMode}")
            Log.d(TAG, "   current uiState.currentTypeOfMedia = ${_uiState.value.currentTypeOfMedia}")


            _isActiveCardVisible.value = isVisible
            _isCardVisible.value = isVisible
            updateMiniMode()
        }

        fun onGlobalPlayerVisibilityChanged(isVisible: Boolean) {
            Log.d(TAG, "🌍 onGlobalPlayerVisibilityChanged: isVisible=$isVisible")
            _globalPlayerVisible.value = isVisible
            updateMiniMode()
        }

        private fun updateMiniMode() {
            // Read from stable state to avoid relying on old uiState
            val currentStable = _stableState.value

            val shouldBeMini = !_globalPlayerVisible.value || !_isCardVisible.value
            val isCurrentlyMini = currentStable.isInMiniMode
            val isPlayerVisible = currentStable.isVisible
            val currentType = currentStable.currentTypeOfMedia

            // Only log in debug builds
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "updateMiniMode: shouldBeMini=$shouldBeMini, isCurrentlyMini=$isCurrentlyMini, currentType=$currentType, isPlayerVisible=$isPlayerVisible")
            }

            // Early return if no change needed
            if (shouldBeMini == isCurrentlyMini) return
            if (!isPlayerVisible) return

            // Only auto‑minimize when typeOfMedia == 0 (videos)
            if (shouldBeMini && !isCurrentlyMini ) {
                minimizePlayer()
            } else if (!shouldBeMini && isCurrentlyMini) {
                restoreFullMode()
            }
        }


        init {
            // Combine player controller updates – update dynamic state and also old uiState
            viewModelScope.launch {
                combine(
                    playerController.currentVideoId,
                    playerController.isPlaying,
                    playerController.playbackPosition,
                    playerController.videoDuration
                ) { videoId, isPlaying, position, duration ->
                    Log.d(TAG, "🎵 controller flow: isPlaying=$isPlaying, videoId=$videoId, pos=$position, dur=$duration")
                    // Update dynamic state
                    _dynamicState.update { it.copy(
                        playbackPosition = position,
                        videoDuration = duration,
                        isPlaying = isPlaying
                    ) }
                    // Also update old uiState for compatibility
                    _uiState.update { current ->
                        current.copy(
                            currentVideoId = videoId,
                            isPlaying = isPlaying,
                            playbackPosition = position,
                            videoDuration = duration
                        )
                    }
                }.launchIn(viewModelScope)
            }
        }
    
        /**
         * Load a video into the player.
         * @param videoId The YouTube video ID.
         * @param cardId The ID of the card that should host the player (if any).
         * @param currentFilterPath The filter path active at the moment of loading.
         */
        /**
         * Load a video into the player.
         */
        fun loadVideo(
            videoId: String,
            cardId: String?,
            currentFilterPath: List<FilterPath>?,
            startInMiniMode: Boolean = false,
            mediaDbId: Int?,
            filterPathId: Int?,
            typeOfMedia: Int?,
            playlist: List<PlaylistItem>? = null,
            startIndex: Int = 0,
            filterPathAtLoad: List<FilterPath>? = null
        ) {

            playerInstanceCounter++
            val newInstanceId = playerInstanceCounter

            Log.d(TAG, "loadVideo called, stack trace8888:", Exception())

            viewModelScope.launch {
                _clearBoundsEvent.emit(Unit)
            }
            Log.d(TAG, "loadVideo: videoId=$videoId, typeOfMedia=$typeOfMedia")

            currentFilterPathId = filterPathId

            // Create a session if a playlist is provided
            if (playlist != null && playlist.isNotEmpty()) {
                val session = PlayerSession(
                    sessionId = UUID.randomUUID().toString(),
                    playlist = playlist,
                    currentIndex = startIndex,
                    originalFilterPathId = filterPathId,
                    originalFilterPath = filterPathAtLoad
                        ?: currentFilterPath
                        ?: emptyList(),
                    typeOfMedia = typeOfMedia ?: 0,
                    activeCardId = cardId
                )
                _playerSession.value = session
            }

            // Basic UI state
            _uiState.update {
                it.copy(
                    currentVideoDbId = mediaDbId,
                    isVisible = true,
                    isInMiniMode = startInMiniMode,
                    activeCardId = cardId,
                    currentTypeOfMedia = typeOfMedia ?: 0,
                    //currentVideoId = videoId,
                    //playerInstanceId = newInstanceId
                )
            }

            // 2. Update stable state (CRITICAL!)
            _stableState.update {
                it.copy(
                    isVisible = true,
                    isInMiniMode = startInMiniMode,
                    activeCardId = cardId,
                    currentVideoId = videoId,
                    currentTypeOfMedia = typeOfMedia ?: 0,
                    //currentVideoDbId = mediaDbId,
                    //playerInstanceId = newInstanceId
                )
            }

            _isCardVisible.value = !startInMiniMode

            playerController.loadVideo(videoId, autoPlay = true)
            Log.d(TAG, "playback started for videoId=$videoId")

            // Save to history (filter_path_contains_media)
            // Save to history, then emit "history changed" — emit must happen AFTER the
// DB insert, otherwise HistoryContent's collector can call loadEnrichedHistory()
// before the new row lands and show stale data (the "click next to see it" bug).
            if (mediaDbId != null && filterPathId != null && filterPathId > 0) {
                viewModelScope.launch {
                    val entry = FilterPathContainsMediaRoomEntity(
                        filterPathId = filterPathId,
                        videoId = mediaDbId,
                        typeOfMedia = typeOfMedia
                    )
                    val inserted = filterPathContainsMediaDao.insertIfParentsExist(entry)

                    if (inserted) {
                        Log.d(
                            TAG,
                            "Saved to history: filterPathId=$filterPathId, " +
                                    "mediaDbId=$mediaDbId, type=$typeOfMedia"
                        )
                    } else {
                        Log.w(
                            TAG,
                            "Skipped history save because its filter path or video no longer exists: " +
                                    "filterPathId=$filterPathId, mediaDbId=$mediaDbId, type=$typeOfMedia"
                        )
                    }
                    _currentFilterPathMedia.value = entry

                    // NOW notify the UI — the row is guaranteed to be committed.
                    _videoChangedEvent.emit(Unit)
                }
            } else {
                // No history save is needed (filterPathId was null). Still emit so any
                // other observers that care about "video changed" keep working.
                viewModelScope.launch {
                    _videoChangedEvent.emit(Unit)
                }
            }

            // Emit event to refresh history in UI
            viewModelScope.launch {
                _videoChangedEvent.emit(Unit)
            }
        }

        /**
         * Called when the player successfully moves back to a card after scrolling.
         * This updates the UI state.
         */
        fun onPlayerMovedToCard() {
            _uiState.update { it.copy(isInMiniMode = false) }
        }

        override fun onCleared() {
            playerController.release()
            super.onCleared()
        }

        fun setPlayer(youTubePlayer: YouTubePlayer) {
            viewModelScope.launch {
                // Since setPlayer is only in the implementation (not in the interface),
                // we cast to the concrete type. Alternatively, we could add it to the interface.
                (playerController as? YouTubePlayerControllerImpl)?.setPlayer(youTubePlayer)
            }
        }
        /**
         * Switch the player to mini‑mode (small floating box in the corner).
         * This is typically called when the active video card scrolls out of view.
         */
        fun minimizePlayer() {
            Log.d(TAG, "🟢 minimizePlayer: setting isInMiniMode = true")
            _uiState.update { it.copy(isInMiniMode = true) }
            _stableState.update { it.copy(isInMiniMode = true) }
        }

        /**
         * Flip between playing and paused.
         * Callers must ensure a video is loaded (canPause == true).
         * Calling play() with no loaded video suspends on awaitPlayer() forever.
         */
        fun togglePlayPause() {
            if (_uiState.value.isPlaying) {
                Log.d(TAG, "togglePlayPause: pausing (isPlaying was true)")
                playerController.pause()
            } else {
                Log.d(TAG, "togglePlayPause: resuming (isPlaying was false)")
                playerController.play()
            }
        }

        fun restoreFullMode() {
            Log.d(TAG, "🔴 restoreFullMode: setting isInMiniMode = false")
            _uiState.update { it.copy(isInMiniMode = false) }
            _stableState.update { it.copy(isInMiniMode = false) }
        }

        fun rewind10Seconds() {
            val newPosition = (_uiState.value.playbackPosition - 10000).coerceAtLeast(0)
            playerController.seekTo(newPosition)
        }
    
        fun forward10Seconds() {
            // You'll need to track video duration - add it to PlayerUiState
            val newPosition = (_uiState.value.playbackPosition + 10000)
                .coerceAtMost(_uiState.value.videoDuration)
            playerController.seekTo(newPosition)
        }
    
        private fun extractYouTubeVideoId(url: String): String? {
            val pattern = "(?:youtube\\.com\\/watch\\?v=|youtu\\.be\\/|youtube\\.com\\/embed\\/)([a-zA-Z0-9_-]{11})"
            val regex = Regex(pattern)
            return regex.find(url)?.groupValues?.get(1)
        }

        fun nextVideo(startInMiniMode: Boolean = false) {
            val session = _playerSession.value ?: run {
                Log.w(TAG, "nextVideo called but no active session")
                return
            }
            val newIndex = session.currentIndex + 1
            if (newIndex >= session.playlist.size) {
                Log.d(TAG, "Already at last item")
                return
            }
            val item = session.playlist[newIndex]

            // Update session index first
            _playerSession.update { it?.copy(currentIndex = newIndex) }

            when (item) {
                is PlaylistItem.VideoItem -> {
                    val video = item.video
                    val videoId = extractYouTubeVideoId(video.path) ?: return
                    loadVideo(
                        videoId = videoId,
                        cardId = video.locationId,
                        currentFilterPath = null,
                        startInMiniMode = startInMiniMode,
                        mediaDbId = video.id,
                        filterPathId = session.originalFilterPathId,
                        typeOfMedia = 0,
                        playlist = session.playlist,
                        startIndex = newIndex,
                        filterPathAtLoad = session.originalFilterPath
                    )
                }
                is PlaylistItem.SongItem -> {
                    val song = item.song
                    val videoId = song.ytVideoId ?: return
                    loadVideo(
                        videoId = videoId,
                        cardId = "album_${item.albumId}",
                        currentFilterPath = null,
                        startInMiniMode = startInMiniMode,
                        mediaDbId = song.songId,
                        filterPathId = session.originalFilterPathId,
                        typeOfMedia = 1,
                        playlist = session.playlist,
                        startIndex = newIndex,
                        filterPathAtLoad = session.originalFilterPath
                    )
                }
            }
        }

        fun previousVideo(startInMiniMode: Boolean = false) {
            val session = _playerSession.value ?: run {
                Log.w(TAG, "previousVideo called but no active session")
                return
            }
            val newIndex = session.currentIndex - 1
            if (newIndex < 0) {
                Log.d(TAG, "Already at first item")
                return
            }
            val item = session.playlist[newIndex]

            _playerSession.update { it?.copy(currentIndex = newIndex) }

            when (item) {
                is PlaylistItem.VideoItem -> {
                    val video = item.video
                    val videoId = extractYouTubeVideoId(video.path) ?: return
                    loadVideo(
                        videoId = videoId,
                        cardId = video.locationId,
                        currentFilterPath = null,
                        startInMiniMode = startInMiniMode,
                        mediaDbId = video.id,
                        filterPathId = session.originalFilterPathId,
                        typeOfMedia = 0,
                        playlist = session.playlist,
                        startIndex = newIndex,
                        filterPathAtLoad = session.originalFilterPath
                    )
                }
                is PlaylistItem.SongItem -> {
                    val song = item.song
                    val videoId = song.ytVideoId ?: return
                    loadVideo(
                        videoId = videoId,
                        cardId = "album_${item.albumId}",
                        currentFilterPath = null,
                        startInMiniMode = startInMiniMode,
                        mediaDbId = song.songId,
                        filterPathId = session.originalFilterPathId,
                        typeOfMedia = 1,
                        playlist = session.playlist,
                        startIndex = newIndex,
                        filterPathAtLoad = session.originalFilterPath
                    )
                }
            }
        }


        fun closePlayer(filterPathId: Int? = null) {
            _playerSession.value = null

            _stableState.update { PlayerStableState() }
            _dynamicState.update { PlayerDynamicState() }
            _uiState.update {
                it.copy(
                    isVisible = false,
                    activeCardId = null,
                    currentTypeOfMedia = null,
                    currentAlbumId = null,
                    currentAlbumSongs = emptyList(),
                    currentAlbumIndex = null
                )
            }
            if (filterPathId != null) {
                viewModelScope.launch {
                    val entry = FilterPathContainsMediaRoomEntity(
                        filterPathId = filterPathId,
                        videoId = null,
                        typeOfMedia = null
                    )
                    val inserted = filterPathContainsMediaDao.insertIfParentsExist(entry)

                    if (inserted) {
                        _currentFilterPathMedia.value = entry
                        Log.d(TAG, "Inserted null history entry for filterPathId=$filterPathId")
                    } else {
                        Log.w(TAG, "Skipped null history entry for missing filterPathId=$filterPathId")
                    }
                }
            }
            playerController.release()
        }


        /**
         * Replaces the active session's playlist with a new order.
         * The currently playing item is located in [newPlaylist] and currentIndex is
         * updated to point at it, so "next" / "previous" continue from the right place
         * in the new order.
         *
         * No-op if there is no session, or the currently playing item isn't in
         * [newPlaylist] (e.g. the user switched to a different playlist, or the list
         * content changed rather than just reordering).
         */
        fun reorderCurrentSession(newPlaylist: List<PlaylistItem>) {
            if (newPlaylist.isEmpty()) return
            _playerSession.update { session ->
                if (session == null || session.playlist.isEmpty()) return@update session

                val currentItem = session.playlist.getOrNull(session.currentIndex)
                    ?: return@update session

                val newIndex = newPlaylist.indexOfFirst { candidate ->
                    isSamePlaylistItem(currentItem, candidate)
                }
                if (newIndex < 0) return@update session

                session.copy(playlist = newPlaylist, currentIndex = newIndex)
            }
        }

        private fun isSamePlaylistItem(a: PlaylistItem, b: PlaylistItem): Boolean = when {
            a is PlaylistItem.VideoItem && b is PlaylistItem.VideoItem -> a.video.id == b.video.id
            a is PlaylistItem.SongItem && b is PlaylistItem.SongItem -> a.song.songId == b.song.songId
            else -> false
        }
    }