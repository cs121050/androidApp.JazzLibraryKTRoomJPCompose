package com.example.jazzlibraryktroomjpcompose.data.local.db.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object PlaylistMigration {
    val MIGRATION_17_18: Migration = object : Migration(17, 18) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `playlists` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL COLLATE NOCASE,
                    `position` INTEGER NOT NULL,
                    `created_at` INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_playlists_name` ON `playlists` (`name`)"
            )
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `playlist_videos` (
                    `playlist_id` INTEGER NOT NULL,
                    `video_key` TEXT NOT NULL,
                    `position` INTEGER NOT NULL,
                    `added_at` INTEGER NOT NULL,
                    PRIMARY KEY(`playlist_id`, `video_key`),
                    FOREIGN KEY(`playlist_id`) REFERENCES `playlists`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_playlist_videos_playlist_id` ON `playlist_videos` (`playlist_id`)"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_playlist_videos_video_key` ON `playlist_videos` (`video_key`)"
            )
        }
    }
}