package com.example.jazzlibraryktroomjpcompose.ui.playlist

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistNameResult
import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistSummary
import com.example.jazzlibraryktroomjpcompose.domain.repository.PlaylistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PlaylistViewModel @Inject constructor(
    private val repository: PlaylistRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PlaylistTabState(sortMode = readSavedSortMode())
    )
    val uiState: StateFlow<PlaylistTabState> = _uiState.asStateFlow()

    private val _menuStack = MutableStateFlow<List<MenuPage>>(emptyList())
    val menuStack: StateFlow<List<MenuPage>> = _menuStack.asStateFlow()

    private val eventChannel = Channel<PlaylistEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    val selectedVideoKeys: StateFlow<List<String>> =
        uiState
            .map { it.selected?.id }
            .distinctUntilChanged()
            .flatMapLatest { id ->
                if (id == null) flowOf(emptyList())
                else repository.observeVideoKeys(id)
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                emptyList()
            )

    val videoPlaylistsMap: StateFlow<Map<String, List<PlaylistSummary>>> =
        repository.observeVideoPlaylistMembership()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())


    init {
        viewModelScope.launch {
            repository.playlists.collect { playlists ->
                val savedId = savedStateHandle.get<Long>(KEY_SELECTED_PLAYLIST)
                val selected = playlists.firstOrNull { it.id == savedId }
                    ?: playlists.firstOrNull()

                savedStateHandle[KEY_SELECTED_PLAYLIST] = selected?.id
                _uiState.update { state ->
                    state.copy(
                        isLoaded = true,
                        playlistsCustomOrder = playlists,
                        selected = selected,
                        highlightedPlaylistId = state.highlightedPlaylistId
                            ?.takeIf { id -> playlists.any { it.id == id } }
                    )
                }
            }
        }
    }

    fun openVideoMenu(videoKey: String) = openMenu(MenuPage.VideoMenu(videoKey))

    fun openPlaylistVideoMenu(videoKey: String, playlistId: Long) =
        openMenu(MenuPage.PlaylistVideoMenu(videoKey, playlistId))

    fun openPlaylistDropdown() = openMenu(MenuPage.PlaylistDropdown)


    fun openVideoPlaylists(videoKey: String) = openMenu(MenuPage.VideoPlaylists(videoKey))

    fun onPlaylistSelectedFromVideoModal(playlistId: Long) {
        val playlist = playlistSummary(playlistId) ?: return
        savedStateHandle[KEY_SELECTED_PLAYLIST] = playlist.id
        // selected = playlist  → PlaylistTab shows its card
        // highlightedPlaylistId = null → no outline (you asked "do not highlight")
        _uiState.update { it.copy(selected = playlist, highlightedPlaylistId = null) }
        viewModelScope.launch {
            eventChannel.send(PlaylistEvent.NavigateToPlaylistTab)
        }
        dismissMenu()
    }

    fun openNewPlaylist() =
        openMenu(MenuPage.NamePlaylist(NameMode.Create, initialName = ""))

    fun dismissMenu() {
        _menuStack.value = emptyList()
    }

    fun menuBack() {
        _menuStack.update { it.dropLast(1) }
    }

    fun onAddToPlaylist(videoKey: String) {
        pushMenu(MenuPage.ChoosePlaylist(videoKey))
    }

    fun onAddToOtherPlaylist(videoKey: String, currentPlaylistId: Long) {
        pushMenu(
            MenuPage.ChoosePlaylist(
                videoKey = videoKey,
                excludePlaylistId = currentPlaylistId
            )
        )
    }

    fun onNewPlaylistFromChooser() {
        val chooser = _menuStack.value.lastOrNull() as? MenuPage.ChoosePlaylist ?: return
        pushMenu(
            MenuPage.NamePlaylist(
                mode = NameMode.Create,
                initialName = "",
                videoKey = chooser.videoKey
            )
        )
    }

    fun onPlaylistChosen(playlistId: Long, videoKey: String) {
        viewModelScope.launch {
            val name = playlistName(playlistId) ?: return@launch
            val added = repository.addVideo(playlistId, videoKey)
            eventChannel.send(
                if (added) PlaylistEvent.VideoAdded(name)
                else PlaylistEvent.VideoAlreadyInPlaylist(name)
            )
            dismissMenu()
        }
    }

    fun onPlaylistLongPressed(playlistId: Long) {
        val showBack = _menuStack.value.isNotEmpty()
        pushMenu(MenuPage.PlaylistActions(playlistId, showBack))
    }

    fun onPlaylistSelected(playlistId: Long) {
        val playlist = playlistSummary(playlistId) ?: return
        savedStateHandle[KEY_SELECTED_PLAYLIST] = playlist.id
        _uiState.update { it.copy(selected = playlist) }
        dismissMenu()
    }

    fun onSortClicked() {
        val next = _uiState.value.sortMode.next()
        savedStateHandle[KEY_SORT_MODE] = next.name
        _uiState.update { it.copy(sortMode = next) }
    }

    fun onPlaylistsReordered(orderedIds: List<Long>) {
        if (_uiState.value.sortMode != PlaylistSortMode.CUSTOM) return
        viewModelScope.launch { repository.reorderPlaylists(orderedIds) }
    }

    fun onVideosReordered(orderedKeys: List<String>) {
        val playlistId = _uiState.value.selected?.id ?: return
        viewModelScope.launch {
            repository.reorderVideos(playlistId, orderedKeys)
        }
    }

    fun onHeaderTapped(): PlaylistFilterAction {
        val selectedId = _uiState.value.selected?.id
            ?: return PlaylistFilterAction.NoPlaylist

        return if (_uiState.value.highlightedPlaylistId == selectedId) {
            _uiState.update { it.copy(highlightedPlaylistId = null) }
            PlaylistFilterAction.ClearFilter
        } else {
            _uiState.update { it.copy(highlightedPlaylistId = selectedId) }
            PlaylistFilterAction.ApplyFilter(selectedId)
        }
    }

    fun onActivePlaylistFilterChanged(activePlaylistId: Long?) {
        val currentState = _uiState.value
        if (!currentState.isLoaded) return

        val playlist = activePlaylistId?.let { id ->
            currentState.playlistsCustomOrder.firstOrNull { it.id == id }
        }

        if (activePlaylistId != null && playlist == null) {
            _uiState.update { it.copy(highlightedPlaylistId = null) }
            return
        }

        if (playlist != null) {
            savedStateHandle[KEY_SELECTED_PLAYLIST] = playlist.id
        }

        _uiState.update { state ->
            state.copy(
                selected = playlist ?: state.selected,
                highlightedPlaylistId = playlist?.id
            )
        }
    }

    fun onRemoveFromPlaylist(videoKey: String, playlistId: Long) {
        pushMenu(MenuPage.RemoveFromPlaylistConfirm(videoKey, playlistId))
    }

    fun onRemoveConfirmed(videoKey: String, playlistId: Long) {
        viewModelScope.launch {
            val name = playlistName(playlistId)
            repository.removeVideo(playlistId, videoKey)
            if (name != null) eventChannel.send(PlaylistEvent.VideoRemoved(name))
            dismissMenu()
        }
    }

    fun onRenameClicked(playlistId: Long) {
        val playlist = playlistSummary(playlistId) ?: return
        pushMenu(
            MenuPage.NamePlaylist(
                mode = NameMode.Rename(playlistId),
                initialName = playlist.name
            )
        )
    }

    fun onDeleteClicked(playlistId: Long) {
        pushMenu(MenuPage.DeletePlaylistConfirm(playlistId))
    }

    fun onDeleteConfirmed(playlistId: Long) {
        viewModelScope.launch {
            val remaining = _uiState.value.playlistsCustomOrder
                .filterNot { it.id == playlistId }
            val wasSelected = _uiState.value.selected?.id == playlistId

            repository.deletePlaylist(playlistId)

            if (wasSelected) {
                val replacement = remaining.firstOrNull()
                savedStateHandle[KEY_SELECTED_PLAYLIST] = replacement?.id
                _uiState.update { it.copy(selected = replacement) }
            }
            _uiState.update { state ->
                if (state.highlightedPlaylistId == playlistId) {
                    state.copy(highlightedPlaylistId = null)
                } else {
                    state
                }
            }
            eventChannel.send(PlaylistEvent.PlaylistDeleted)

            // Pop the DeletePlaylistConfirm and any now-invalid PlaylistActions for the deleted playlist.
            _menuStack.update { stack ->
                val withoutConfirm =
                    if (stack.lastOrNull() is MenuPage.DeletePlaylistConfirm) stack.dropLast(1)
                    else stack
                withoutConfirm.dropLastWhile {
                    it is MenuPage.PlaylistActions && it.playlistId == playlistId
                }
            }
        }
    }

    fun onNameSubmitted(page: MenuPage.NamePlaylist, rawName: String) {
        viewModelScope.launch {
            val result = when (val mode = page.mode) {
                NameMode.Create -> repository.createPlaylist(rawName)
                is NameMode.Rename -> repository.renamePlaylist(mode.playlistId, rawName)
            }

            when (result) {
                is PlaylistNameResult.Invalid ->
                    eventChannel.send(PlaylistEvent.NameRejected(result.error))

                is PlaylistNameResult.Ok -> {
                    savedStateHandle[KEY_SELECTED_PLAYLIST] = result.id

                    if (page.videoKey != null) {
                        val added = repository.addVideo(result.id, page.videoKey)
                        val name = playlistName(result.id) ?: rawName.trim()
                        eventChannel.send(
                            if (added) PlaylistEvent.VideoAdded(name)
                            else PlaylistEvent.VideoAlreadyInPlaylist(name)
                        )
                    }

                    // d7: rename returns to its parent menu (PlaylistActions); create keeps dismissing.
                    when (page.mode) {
                        is NameMode.Rename -> menuBack()
                        NameMode.Create -> dismissMenu()
                    }
                }
            }
        }
    }

    private fun openMenu(page: MenuPage) {
        _menuStack.value = listOf(page)
    }

    private fun pushMenu(page: MenuPage) {
        _menuStack.update { it + page }
    }

    private fun playlistSummary(id: Long): PlaylistSummary? =
        _uiState.value.playlistsCustomOrder.firstOrNull { it.id == id }

    private fun playlistName(id: Long): String? =
        playlistSummary(id)?.name

    private fun readSavedSortMode(): PlaylistSortMode {
        val saved = savedStateHandle.get<String>(KEY_SORT_MODE)
        return PlaylistSortMode.entries.firstOrNull { it.name == saved }
            ?: PlaylistSortMode.CUSTOM
    }

    private companion object {
        const val KEY_SELECTED_PLAYLIST = "playlist.selectedId"
        const val KEY_SORT_MODE = "playlist.sortMode"
    }
}