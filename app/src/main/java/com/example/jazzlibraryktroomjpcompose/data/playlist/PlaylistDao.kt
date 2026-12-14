package com.example.jazzlibraryktroomjpcompose.data.playlist

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * Abstract class (not interface) so the @Transaction functions can have bodies.
 * Positions are dense integers 0..n-1 after every reorder; gaps after a removal are harmless
 * because everything is read with ORDER BY position.
 */
@Dao
abstract class PlaylistDao {

    // ───────────────────────── playlists ─────────────────────────

    /** All playlists in the user's custom order, with video counts. Re-emits on any change. */
    @Query(
        """
        SELECT p.id AS id, p.name AS name, p.position AS position, COUNT(pv.videoKey) AS videoCount
        FROM playlists p
        LEFT JOIN playlist_videos pv ON pv.playlistId = p.id
        GROUP BY p.id
        ORDER BY p.position ASC, p.id ASC
        """
    )
    abstract fun observePlaylists(): Flow<List<PlaylistSummary>>

    @Insert
    abstract suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    abstract suspend fun updateName(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    abstract suspend fun deletePlaylist(id: Long)

    /** How many OTHER playlists already use this name (case-insensitive). */
    @Query("SELECT COUNT(*) FROM playlists WHERE name = :name COLLATE NOCASE AND id != :excludeId")
    abstract suspend fun countByName(name: String, excludeId: Long): Int

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlists")
    abstract suspend fun nextPlaylistPosition(): Int

    @Query("UPDATE playlists SET position = :position WHERE id = :id")
    abstract suspend fun updatePlaylistPosition(id: Long, position: Int)

    // ───────────────────── videos inside playlists ─────────────────────

    @Query(
        """
        SELECT videoKey FROM playlist_videos
        WHERE playlistId = :playlistId
        ORDER BY position ASC, addedAt ASC
        """
    )
    abstract fun observeVideoKeys(playlistId: Long): Flow<List<String>>

    /** Returns -1 when the row already exists (IGNORE), which means "already in this playlist". */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertVideo(entry: PlaylistVideoEntity): Long

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_videos WHERE playlistId = :playlistId")
    abstract suspend fun nextVideoPosition(playlistId: Long): Int

    @Query("DELETE FROM playlist_videos WHERE playlistId = :playlistId AND videoKey = :videoKey")
    abstract suspend fun removeVideo(playlistId: Long, videoKey: String)

    @Query(
        "UPDATE playlist_videos SET position = :position WHERE playlistId = :playlistId AND videoKey = :videoKey"
    )
    abstract suspend fun updateVideoPosition(playlistId: Long, videoKey: String, position: Int)

    // ───────────────────────── transactions ─────────────────────────

    @Transaction
    open suspend fun createPlaylist(name: String, now: Long): Long =
        insertPlaylist(PlaylistEntity(name = name, position = nextPlaylistPosition(), createdAt = now))

    /** @return true if added, false if the video was already in the playlist. */
    @Transaction
    open suspend fun addVideo(playlistId: Long, videoKey: String, now: Long): Boolean {
        val position = nextVideoPosition(playlistId)
        return insertVideo(PlaylistVideoEntity(playlistId, videoKey, position, now)) != -1L
    }

    @Transaction
    open suspend fun reorderPlaylists(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id -> updatePlaylistPosition(id, index) }
    }

    @Transaction
    open suspend fun reorderVideos(playlistId: Long, orderedKeys: List<String>) {
        orderedKeys.forEachIndexed { index, key -> updateVideoPosition(playlistId, key, index) }
    }
}
