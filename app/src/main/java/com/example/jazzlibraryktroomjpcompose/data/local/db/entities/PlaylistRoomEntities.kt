package com.example.jazzlibraryktroomjpcompose.data.local.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "playlists",
    indices = [Index(value = ["name"], unique = true)]
)
data class PlaylistRoomEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "name", collate = ColumnInfo.NOCASE)
    val name: String,
    val position: Int,
    @ColumnInfo(name = "created_at")
    val createdAt: Long
)

@Entity(
    tableName = "playlist_videos",
    primaryKeys = ["playlist_id", "video_key"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistRoomEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlist_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["playlist_id"]),
        Index(value = ["video_key"])
    ]
)
data class PlaylistVideoRoomEntity(
    @ColumnInfo(name = "playlist_id")
    val playlistId: Long,
    @ColumnInfo(name = "video_key")
    val videoKey: String,
    val position: Int,
    @ColumnInfo(name = "added_at")
    val addedAt: Long
)

/** Room query projection; not a database table. */
data class PlaylistSummaryRow(
    val id: Long,
    val name: String,
    val position: Int,
    @ColumnInfo(name = "video_count")
    val videoCount: Int
)