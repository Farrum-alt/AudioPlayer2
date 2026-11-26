package com.example.audioplayer.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Сводка плейлиста для списка. */
data class PlaylistSummary(
    val id: Long,
    val name: String,
    val trackCount: Int,
)

@Dao
interface TrackDao {

    @Query("SELECT * FROM tracks ORDER BY sortOrder ASC")
    fun observeAll(): Flow<List<TrackEntity>>

    @Query("SELECT * FROM tracks ORDER BY sortOrder ASC")
    suspend fun getAll(): List<TrackEntity>

    @Query("SELECT * FROM tracks WHERE id = :id")
    fun observeById(id: Long): Flow<TrackEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tracks: List<TrackEntity>)

    @Update
    suspend fun updateAll(tracks: List<TrackEntity>)

    @Query("UPDATE tracks SET isFavorite = :fav WHERE id = :id")
    suspend fun setFavorite(id: Long, fav: Boolean)

    @Query("DELETE FROM tracks")
    suspend fun deleteAll()
}

@Dao
interface PlayHistoryDao {

    @Query("SELECT * FROM play_history")
    fun observeAll(): Flow<List<PlayHistoryEntity>>

    @Insert
    suspend fun insert(entry: PlayHistoryEntity): Long

    @Query("UPDATE play_history SET durationSec = durationSec + :seconds WHERE id = :id")
    suspend fun addSeconds(id: Long, seconds: Int)

    @Query("SELECT * FROM play_history WHERE timestamp BETWEEN :from AND :to ORDER BY timestamp ASC")
    fun observeBetween(from: Long, to: Long): Flow<List<PlayHistoryEntity>>
}

@Dao
interface PlaylistDao {

    @Query(
        """
        SELECT p.id AS id, p.name AS name, COUNT(e.id) AS trackCount
        FROM playlists p
        LEFT JOIN playlist_entries e ON e.playlistId = p.id
        GROUP BY p.id
        ORDER BY p.createdAt DESC
        """
    )
    fun observePlaylists(): Flow<List<PlaylistSummary>>

    @Query("SELECT * FROM playlists WHERE id = :id")
    fun observePlaylist(id: Long): Flow<PlaylistEntity?>

    @Insert
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    /** Треки плейлиста в сохранённом порядке. Треки, которых нет на устройстве, не попадают в список. */
    @Query(
        """
        SELECT t.* FROM playlist_entries e
        INNER JOIN tracks t ON t.id = e.trackId
        WHERE e.playlistId = :playlistId
        ORDER BY e.position ASC
        """
    )
    fun observeTracks(playlistId: Long): Flow<List<TrackEntity>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_entries WHERE playlistId = :playlistId")
    suspend fun maxPosition(playlistId: Long): Int

    @Query("SELECT COUNT(*) FROM playlist_entries WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun countEntry(playlistId: Long, trackId: Long): Int

    @Insert
    suspend fun insertEntry(entry: PlaylistEntryEntity): Long

    @Query("DELETE FROM playlist_entries WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeEntry(playlistId: Long, trackId: Long)
}