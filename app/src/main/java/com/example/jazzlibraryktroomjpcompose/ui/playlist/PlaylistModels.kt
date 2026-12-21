package com.example.jazzlibraryktroomjpcompose.ui.playlist

import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistNameError
import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistSummary

enum class PlaylistSortMode {
    CUSTOM,
    ALPHABETICAL,
    VIDEO_COUNT;

    val isActive: Boolean get() = this != CUSTOM

    fun next(): PlaylistSortMode = when (this) {
        CUSTOM -> ALPHABETICAL
        ALPHABETICAL -> VIDEO_COUNT
        VIDEO_COUNT -> CUSTOM
    }
}

data class PlaylistTabState(
    val isLoaded: Boolean = false,
    val playlistsCustomOrder: List<PlaylistSummary> = emptyList(),
    val selected: PlaylistSummary? = null,
    val sortMode: PlaylistSortMode = PlaylistSortMode.CUSTOM,
    val highlightedPlaylistId: Long? = null
) {
    val isHighlighted: Boolean
        get() = selected?.id != null && selected.id == highlightedPlaylistId

    val playlistsForDropdown: List<PlaylistSummary>
        get() = when (sortMode) {
            PlaylistSortMode.CUSTOM -> playlistsCustomOrder
            PlaylistSortMode.ALPHABETICAL ->
                playlistsCustomOrder.sortedBy { it.name.lowercase() }
            PlaylistSortMode.VIDEO_COUNT ->
                playlistsCustomOrder.sortedWith(
                    compareByDescending<PlaylistSummary> { it.videoCount }
                        .thenBy { it.name.lowercase() }
                )
        }
}

sealed interface NameMode {
    data object Create : NameMode
    data class Rename(val playlistId: Long) : NameMode
}

sealed interface MenuPage {
    data class VideoMenu(val videoKey: String) : MenuPage
    data class PlaylistVideoMenu(val videoKey: String, val playlistId: Long) : MenuPage
    data class RemoveFromPlaylistConfirm(
        val videoKey: String,
        val playlistId: Long
    ) : MenuPage
    data class ChoosePlaylist(
        val videoKey: String,
        val excludePlaylistId: Long? = null
    ) : MenuPage
    data object PlaylistDropdown : MenuPage
    data class PlaylistActions(
        val playlistId: Long,
        val showBack: Boolean = false
    ) : MenuPage
    data class DeletePlaylistConfirm(val playlistId: Long) : MenuPage
    data class NamePlaylist(
        val mode: NameMode,
        val initialName: String,
        val videoKey: String? = null
    ) : MenuPage

    data class VideoPlaylists(val videoKey: String) : MenuPage
}

sealed interface PlaylistEvent {
    data class VideoAdded(val playlistName: String) : PlaylistEvent
    data class VideoAlreadyInPlaylist(val playlistName: String) : PlaylistEvent
    data class VideoRemoved(val playlistName: String) : PlaylistEvent
    data object PlaylistDeleted : PlaylistEvent
    data class NameRejected(val error: PlaylistNameError) : PlaylistEvent

    data object NavigateToPlaylistTab : PlaylistEvent
}

sealed interface PlaylistFilterAction {
    data class ApplyFilter(val playlistId: Long) : PlaylistFilterAction
    data object ClearFilter : PlaylistFilterAction
    data object NoPlaylist : PlaylistFilterAction
}