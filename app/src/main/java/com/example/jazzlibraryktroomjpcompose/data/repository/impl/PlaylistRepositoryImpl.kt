package com.example.jazzlibraryktroomjpcompose.data.repository.impl

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import com.example.jazzlibraryktroomjpcompose.data.local.db.JazzDatabase
import com.example.jazzlibraryktroomjpcompose.data.local.db.entities.PlaylistRoomEntity
import com.example.jazzlibraryktroomjpcompose.data.local.db.entities.PlaylistVideoRoomEntity
import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistNameError
import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistNameResult
import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistSummary
import com.example.jazzlibraryktroomjpcompose.domain.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaylistRepositoryImpl @Inject constructor(
    private val database: JazzDatabase
) : PlaylistRepository {

    private val dao get() = database.playlistDao()

    override val playlists: Flow<List<PlaylistSummary>> =
        dao.observePlaylists().map { rows ->
            rows.map {
                PlaylistSummary(
                    id = it.id,
                    name = it.name,
                    position = it.position,
                    videoCount = it.videoCount
                )
            }
        }

    override fun observeVideoKeys(playlistId: Long): Flow<List<String>> =
        dao.observeVideoKeys(playlistId)

    override suspend fun createPlaylist(name: String): PlaylistNameResult {
        val normalizedName = name.trim()
        validateName(normalizedName, excludeId = NO_ID)?.let {
            return PlaylistNameResult.Invalid(it)
        }

        return try {
            val id = database.withTransaction {
                dao.insertPlaylist(
                    PlaylistRoomEntity(
                        name = normalizedName,
                        position = dao.nextPlaylistPosition(),
                        createdAt = System.currentTimeMillis()
                    )
                )
            }
            PlaylistNameResult.Ok(id)
        } catch (_: SQLiteConstraintException) {
            PlaylistNameResult.Invalid(PlaylistNameError.DUPLICATE)
        }
    }

    override suspend fun renamePlaylist(
        id: Long,
        name: String
    ): PlaylistNameResult {
        val normalizedName = name.trim()
        validateName(normalizedName, excludeId = id)?.let {
            return PlaylistNameResult.Invalid(it)
        }

        return try {
            database.withTransaction {
                dao.updateName(id, normalizedName)
            }
            PlaylistNameResult.Ok(id)
        } catch (_: SQLiteConstraintException) {
            PlaylistNameResult.Invalid(PlaylistNameError.DUPLICATE)
        }
    }

    override suspend fun deletePlaylist(id: Long) {
        dao.deletePlaylist(id)
    }

    override suspend fun addVideo(playlistId: Long, videoKey: String): Boolean =
        database.withTransaction {
            val position = dao.nextVideoPosition(playlistId)
            dao.insertVideo(
                PlaylistVideoRoomEntity(
                    playlistId = playlistId,
                    videoKey = videoKey,
                    position = position,
                    addedAt = System.currentTimeMillis()
                )
            ) != -1L
        }

    override suspend fun removeVideo(playlistId: Long, videoKey: String) {
        dao.removeVideo(playlistId, videoKey)
    }

    override suspend fun reorderPlaylists(orderedIds: List<Long>) {
        database.withTransaction {
            orderedIds.forEachIndexed { index, id ->
                dao.updatePlaylistPosition(id, index)
            }
        }
    }

    override suspend fun reorderVideos(playlistId: Long, orderedKeys: List<String>) {
        database.withTransaction {
            orderedKeys.forEachIndexed { index, key ->
                dao.updateVideoPosition(playlistId, key, index)
            }
        }
    }

    private suspend fun validateName(name: String, excludeId: Long): PlaylistNameError? =
        when {
            name.isEmpty() -> PlaylistNameError.EMPTY
            name.length > MAX_NAME_LENGTH -> PlaylistNameError.TOO_LONG
            dao.countByName(name, excludeId) > 0 -> PlaylistNameError.DUPLICATE
            else -> null
        }

    private companion object {
        const val MAX_NAME_LENGTH = 40
        const val NO_ID = -1L
    }
}