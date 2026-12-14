package com.example.jazzlibraryktroomjpcompose.data.playlist

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A user playlist.
 *
 * - [name] is unique and compared case-insensitively (COLLATE NOCASE + unique index), so
 *   "Late night" and "late night" cannot coexist.
 * - [position] is the user's custom order (0..n-1). It is what the dropdown shows when sorting is off.
 */
@Entity(
    tableName = "playlists",
    indices = [Index(value = ["name"], unique = true)]
)
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val position: Int,
    val createdAt: Long
)

/**
 * One video inside one playlist.
 *
 * - The composite primary key (playlistId, videoKey) allows a video only once per playlist.
 * - [videoKey] is the stable id of the video from your catalogue (Video.locationId).
 *   There is deliberately NO foreign key to the videos table: your videos are refreshed from the API,
 *   and a cascade or replace on that table must never wipe the user's playlists.
 * - [position] is the order of the video inside this playlist.
 * - Deleting a playlist deletes its rows here (ON DELETE CASCADE).
 */
@Entity(
    tableName = "playlist_videos",
    primaryKeys = ["playlistId", "videoKey"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId"), Index("videoKey")]
)
data class PlaylistVideoEntity(
    val playlistId: Long,
    val videoKey: String,
    val position: Int,
    val addedAt: Long
)

/** Read model for the dropdown: a playlist plus how many videos it holds. Not a table. */
data class PlaylistSummary(
    val id: Long,
    val name: String,
    val position: Int,
    val videoCount: Int
)
