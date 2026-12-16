package com.example.jazzlibraryktroomjpcompose.data.local.db.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.jazzlibraryktroomjpcompose.data.local.db.entities.PlaylistRoomEntity
import com.example.jazzlibraryktroomjpcompose.data.local.db.entities.PlaylistSummaryRow
import com.example.jazzlibraryktroomjpcompose.data.local.db.entities.PlaylistVideoRoomEntity
import kotlinx.coroutines.flow.Flow
import androidx.room.ColumnInfo

data class PlaylistVideoMembershipRow(
    @ColumnInfo(name = "video_key") val videoKey: String,
    @ColumnInfo(name = "playlist_id") val playlistId: Long,
    @ColumnInfo(name = "playlist_name") val playlistName: String,
    @ColumnInfo(name = "playlist_position") val playlistPosition: Int,
    @ColumnInfo(name = "video_count") val videoCount: Int
)

@Dao
interface PlaylistDao {



    @Query(
        """
        SELECT p.id AS id, p.name AS name, p.position AS position,
               COUNT(pv.video_key) AS video_count
        FROM playlists p
        LEFT JOIN playlist_videos pv ON pv.playlist_id = p.id
        GROUP BY p.id
        ORDER BY p.position ASC, p.id ASC
        """
    )
    fun observePlaylists(): Flow<List<PlaylistSummaryRow>>

    @Query(
        """
        SELECT video_key FROM playlist_videos
        WHERE playlist_id = :playlistId
        ORDER BY position ASC, added_at ASC
        """
    )
    fun observeVideoKeys(playlistId: Long): Flow<List<String>>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistRoomEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVideo(video: PlaylistVideoRoomEntity): Long

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun updateName(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query(
        "SELECT COUNT(*) FROM playlists WHERE name = :name COLLATE NOCASE AND id != :excludeId"
    )
    suspend fun countByName(name: String, excludeId: Long): Int

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlists")
    suspend fun nextPlaylistPosition(): Int

    @Query(
        "SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_videos WHERE playlist_id = :playlistId"
    )
    suspend fun nextVideoPosition(playlistId: Long): Int

    @Query(
        "DELETE FROM playlist_videos WHERE playlist_id = :playlistId AND video_key = :videoKey"
    )
    suspend fun removeVideo(playlistId: Long, videoKey: String)

    @Query("UPDATE playlists SET position = :position WHERE id = :id")
    suspend fun updatePlaylistPosition(id: Long, position: Int)

    @Query(
        """
        UPDATE playlist_videos SET position = :position
        WHERE playlist_id = :playlistId AND video_key = :videoKey
        """
    )
    suspend fun updateVideoPosition(playlistId: Long, videoKey: String, position: Int)


    @Query(
        """
    SELECT pv.video_key AS video_key,
           p.id AS playlist_id,
           p.name AS playlist_name,
           p.position AS playlist_position,
           (SELECT COUNT(*) FROM playlist_videos pv2 WHERE pv2.playlist_id = p.id) AS video_count
    FROM playlist_videos pv
    JOIN playlists p ON p.id = pv.playlist_id
    ORDER BY p.position ASC, p.id ASC
    """
    )
    fun observeVideoPlaylistMembership(): Flow<List<PlaylistVideoMembershipRow>>


}