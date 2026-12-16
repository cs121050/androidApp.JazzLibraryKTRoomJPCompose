package com.example.jazzlibraryktroomjpcompose.domain.repository

import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistNameError
import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistNameResult
import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistSummary
import kotlinx.coroutines.flow.Flow
import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistSpec

interface PlaylistRepository {
    companion object {
        const val MAX_NAME_LENGTH = 40
    }
    val playlists: Flow<List<PlaylistSummary>>

    fun observeVideoKeys(playlistId: Long): Flow<List<String>>
    

    fun observeVideoPlaylistMembership(): Flow<Map<String, List<PlaylistSummary>>>

    suspend fun createPlaylist(name: String): PlaylistNameResult

    suspend fun renamePlaylist(id: Long, name: String): PlaylistNameResult
    suspend fun deletePlaylist(id: Long)

    suspend fun createPlaylists(specs: List<PlaylistSpec>): PlaylistBatchResult

    /** Returns false if the video is already in this playlist. */
    suspend fun addVideo(playlistId: Long, videoKey: String): Boolean

    suspend fun removeVideo(playlistId: Long, videoKey: String)
    suspend fun reorderPlaylists(orderedIds: List<Long>)
    suspend fun reorderVideos(playlistId: Long, orderedKeys: List<String>)

}


sealed class PlaylistBatchResult {
    data class Ok(
        val ids: List<Long>,
        val totalVideosAdded: Int = 0,
        val skippedVideoIds: Int = 0
    ) : PlaylistBatchResult()
    data class Invalid(
        val error: PlaylistNameError,
        val offendingName: String?
    ) : PlaylistBatchResult()
}