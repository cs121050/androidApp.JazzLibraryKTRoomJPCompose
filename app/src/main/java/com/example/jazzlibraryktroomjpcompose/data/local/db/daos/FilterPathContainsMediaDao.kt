package com.example.jazzlibraryktroomjpcompose.data.local.db.daos

import androidx.room.*
import com.example.jazzlibraryktroomjpcompose.data.local.db.entities.FilterPathContainsMediaRoomEntity

@Dao
interface FilterPathContainsMediaDao {

    @Insert
    suspend fun insert(entry: FilterPathContainsMediaRoomEntity)



    @Query("SELECT video_id FROM filter_path_contains_media WHERE filter_path_room_entity_id = :filterPathId")
    suspend fun getVideoIdForFilterPath(filterPathId: Int): Int?



    @Query("DELETE FROM filter_path_contains_media WHERE filter_path_room_entity_id IN (SELECT id FROM filter_path WHERE timestamp > :timestamp)")
    suspend fun deleteAllNewerThan(timestamp: Long)

    @Query("DELETE FROM filter_path_contains_media")
    suspend fun deleteAll()

    @Query("SELECT EXISTS(SELECT 1 FROM filter_path WHERE id = :filterPathId)")
    suspend fun filterPathExists(filterPathId: Int): Boolean

    @Query("SELECT EXISTS(SELECT 1 FROM videos WHERE video_id = :videoId)")
    suspend fun videoExists(videoId: Int): Boolean

    @Transaction
    suspend fun insertIfParentsExist(entry: FilterPathContainsMediaRoomEntity): Boolean {
        if (!filterPathExists(entry.filterPathId)) return false

        val videoId = entry.videoId
        if (videoId != null && !videoExists(videoId)) return false

        insert(entry)
        return true
    }

}