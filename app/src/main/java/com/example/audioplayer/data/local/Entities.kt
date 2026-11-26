package com.example.audioplayer.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Трек из MediaStore + пользовательский порядок и служебные поля. */
@Entity(tableName = "tracks", indices = [Index("sortOrder")])
data class TrackEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: String,
    val artworkUri: String,
    val path: String,
    val sortOrder: Int,
    val mimeType: String = "",
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 0,
    val isFavorite: Boolean = false,
    @ColumnInfo(defaultValue = "0") val dateAdded: Long = 0L,
    val albumId: Long = 0L,
)

/** Одна сессия прослушивания. */
@Entity(tableName = "play_history", indices = [Index("trackId"), Index("timestamp")])
data class PlayHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: Long,
    val timestamp: Long,
    val durationSec: Int = 0,
)

/** Плейлист, созданный пользователем. */
@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
)

/** Связь «плейлист — трек» с позицией. */
@Entity(
    tableName = "playlist_entries",
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [
        Index("playlistId"),
        Index(value = ["playlistId", "trackId"], unique = true),
    ],
)
data class PlaylistEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val trackId: Long,
    val position: Int,
)