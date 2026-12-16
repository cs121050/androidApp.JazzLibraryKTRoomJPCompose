package com.example.jazzlibraryktroomjpcompose.data.repository.impl

import android.database.sqlite.SQLiteConstraintException
import androidx.room.withTransaction
import com.example.jazzlibraryktroomjpcompose.data.local.db.JazzDatabase
import com.example.jazzlibraryktroomjpcompose.data.local.db.entities.PlaylistRoomEntity
import com.example.jazzlibraryktroomjpcompose.data.local.db.entities.PlaylistVideoRoomEntity
import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistNameError
import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistNameResult
import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistSummary
import com.example.jazzlibraryktroomjpcompose.domain.repository.PlaylistBatchResult
import com.example.jazzlibraryktroomjpcompose.domain.repository.PlaylistRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton
import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistSpec
import kotlinx.coroutines.flow.firstOrNull
import com.example.jazzlibraryktroomjpcompose.data.mappers.VideoMapper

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

    override fun observeVideoPlaylistMembership(): Flow<Map<String, List<PlaylistSummary>>> =
        dao.observeVideoPlaylistMembership().map { rows ->
            rows.groupBy { it.videoKey }.mapValues { (_, list) ->
                list.map {
                    PlaylistSummary(
                        id = it.playlistId,
                        name = it.playlistName,
                        position = it.playlistPosition,
                        videoCount = it.videoCount
                    )
                }
            }
        }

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



    override suspend fun createPlaylists(specs: List<PlaylistSpec>): PlaylistBatchResult {
        val normalized = specs.map { PlaylistSpec(it.name.trim(), it.videoIds.distinct()) }

        // Only empty name is rejected. Dup / long are handled by auto-rename below.
        for (spec in normalized) {
            if (spec.name.isEmpty()) {
                return PlaylistBatchResult.Invalid(PlaylistNameError.EMPTY, spec.name)
            }
            if (spec.name.length > MAX_NAME_LENGTH) {
                return PlaylistBatchResult.Invalid(PlaylistNameError.TOO_LONG, spec.name)
            }
        }

        // Resolve videoIds (DB primary keys) → locationIds (playlist video keys).
        // Done outside the transaction — collecting a Flow inside withTransaction can deadlock.
        var skippedCount = 0
        val resolved: List<Pair<String, List<String>>> = normalized.map { spec ->
            val locationIds = spec.videoIds.mapNotNull { videoId ->
                val video = database.videoDao().getVideoById(videoId).firstOrNull()
                if (video == null) {
                    skippedCount++
                    null
                } else {
                    video.locationId
                }
            }
            spec.name to locationIds
        }

        return try {
            database.withTransaction {
                val ids = mutableListOf<Long>()
                var totalVideos = 0
                val usedNames = mutableSetOf<String>()

                for ((rawName, locationIds) in resolved) {
                    // Auto-rename to avoid collision with DB or earlier entries in this batch.
                    var candidate = rawName
                    var suffix = 2
                    while (candidate in usedNames || dao.countByName(candidate, NO_ID) > 0) {
                        val suffixStr = " $suffix"
                        val base = if (rawName.length + suffixStr.length <= MAX_NAME_LENGTH) {
                            rawName
                        } else {
                            rawName.take((MAX_NAME_LENGTH - suffixStr.length).coerceAtLeast(1))
                        }
                        candidate = "$base$suffixStr"
                        suffix++
                        if (suffix > 99_999) {
                            throw BatchValidationException(PlaylistNameError.DUPLICATE, rawName)
                        }
                    }
                    usedNames.add(candidate)

                    val playlistId = dao.insertPlaylist(
                        PlaylistRoomEntity(
                            name = candidate,
                            position = dao.nextPlaylistPosition(),
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    ids += playlistId

                    for (locationId in locationIds) {
                        val rowId = dao.insertVideo(
                            PlaylistVideoRoomEntity(
                                playlistId = playlistId,
                                videoKey = locationId,
                                position = dao.nextVideoPosition(playlistId),
                                addedAt = System.currentTimeMillis()
                            )
                        )
                        if (rowId != -1L) totalVideos++
                    }
                }

                PlaylistBatchResult.Ok(ids, totalVideos, skippedCount)
            }
        } catch (e: BatchValidationException) {
            PlaylistBatchResult.Invalid(e.error, e.name)
        } catch (_: SQLiteConstraintException) {
            PlaylistBatchResult.Invalid(PlaylistNameError.DUPLICATE, null)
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

    private class BatchValidationException(
        val error: PlaylistNameError,
        val name: String
    ) : Exception("Batch validation failed: $error ($name)")


}