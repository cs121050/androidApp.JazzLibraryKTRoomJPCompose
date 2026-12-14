package com.example.jazzlibraryktroomjpcompose.data.playlist

import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

enum class NameError { EMPTY, TOO_LONG, DUPLICATE }

sealed interface NameResult {
    data class Ok(val id: Long) : NameResult
    data class Invalid(val error: NameError) : NameResult
}

@Singleton
class PlaylistRepository @Inject constructor(
    private val dao: PlaylistDao
) {

    /** Playlists in custom order. Sorting (A-Z / by count) is a UI concern and happens in the ViewModel. */
    val playlists: Flow<List<PlaylistSummary>> = dao.observePlaylists()

    /** Ordered video keys of one playlist. Map them to real videos in the ViewModel. */
    fun observeVideoKeys(playlistId: Long): Flow<List<String>> = dao.observeVideoKeys(playlistId)

    suspend fun createPlaylist(rawName: String): NameResult {
        val name = rawName.trim()
        validate(name, excludeId = NO_ID)?.let { return NameResult.Invalid(it) }
        return try {
            NameResult.Ok(dao.createPlaylist(name, System.currentTimeMillis()))
        } catch (e: SQLiteConstraintException) {
            // Two fast taps on "Done": the unique index is the last line of defence.
            NameResult.Invalid(NameError.DUPLICATE)
        }
    }

    suspend fun renamePlaylist(id: Long, rawName: String): NameResult {
        val name = rawName.trim()
        validate(name, excludeId = id)?.let { return NameResult.Invalid(it) }
        return try {
            dao.updateName(id, name)
            NameResult.Ok(id)
        } catch (e: SQLiteConstraintException) {
            NameResult.Invalid(NameError.DUPLICATE)
        }
    }

    suspend fun deletePlaylist(id: Long) = dao.deletePlaylist(id)

    /** @return true if added, false if it was already there. */
    suspend fun addVideo(playlistId: Long, videoKey: String): Boolean =
        dao.addVideo(playlistId, videoKey, System.currentTimeMillis())

    suspend fun removeVideo(playlistId: Long, videoKey: String) =
        dao.removeVideo(playlistId, videoKey)

    suspend fun reorderPlaylists(orderedIds: List<Long>) = dao.reorderPlaylists(orderedIds)

    suspend fun reorderVideos(playlistId: Long, orderedKeys: List<String>) =
        dao.reorderVideos(playlistId, orderedKeys)

    private suspend fun validate(name: String, excludeId: Long): NameError? = when {
        name.isEmpty() -> NameError.EMPTY
        name.length > MAX_NAME_LENGTH -> NameError.TOO_LONG
        dao.countByName(name, excludeId) > 0 -> NameError.DUPLICATE
        else -> null
    }

    companion object {
        const val MAX_NAME_LENGTH = 40
        private const val NO_ID = -1L
    }
}
