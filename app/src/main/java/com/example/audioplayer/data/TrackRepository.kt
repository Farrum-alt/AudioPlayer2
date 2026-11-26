package com.example.audioplayer.data

import androidx.room.withTransaction
import com.example.audioplayer.data.local.AppDatabase
import com.example.audioplayer.data.local.PlayHistoryEntity
import com.example.audioplayer.data.local.PlaylistEntity
import com.example.audioplayer.data.local.PlaylistEntryEntity
import com.example.audioplayer.data.local.TrackEntity
import kotlinx.coroutines.flow.Flow

class TrackRepository(private val db: AppDatabase) {

    private val trackDao = db.trackDao()
    private val historyDao = db.playHistoryDao()
    private val playlistDao = db.playlistDao()

    // ---------- Треки ----------

    fun observeTracks(): Flow<List<TrackEntity>> = trackDao.observeAll()

    fun observeSessions(from: Long, to: Long): Flow<List<PlayHistoryEntity>> =
        historyDao.observeBetween(from, to)

    /**
     * Синхронизирует БД с MediaStore:
     * сохраняет sortOrder и избранное у существующих треков, новые добавляет в конец,
     * удалённые с диска убирает.
     */
    suspend fun sync(scanned: List<TrackEntity>) {
        db.withTransaction {
            val existing = trackDao.getAll().associateBy { it.id }
            var nextOrder = (existing.values.maxOfOrNull { it.sortOrder } ?: -1) + 1

            val merged = scanned.map { track ->
                val old = existing[track.id]
                if (old != null) track.copy(sortOrder = old.sortOrder, isFavorite = old.isFavorite)
                else track.copy(sortOrder = nextOrder++)
            }
            val normalized = merged.sortedBy { it.sortOrder }
                .mapIndexed { index, t -> t.copy(sortOrder = index) }

            trackDao.deleteAll()
            trackDao.insertAll(normalized)
        }
    }

    /** Сохраняет пользовательский порядок: индекс в списке = sortOrder. */
    suspend fun saveOrder(tracks: List<TrackEntity>) {
        db.withTransaction {
            trackDao.updateAll(tracks.mapIndexed { index, t -> t.copy(sortOrder = index) })
        }
    }

    suspend fun setFavorite(trackId: Long, fav: Boolean) = trackDao.setFavorite(trackId, fav)

    // ---------- Плейлисты ----------

    fun observePlaylists() = playlistDao.observePlaylists()

    fun observePlaylist(playlistId: Long): Flow<PlaylistEntity?> =
        playlistDao.observePlaylist(playlistId)

    fun observePlaylistTracks(playlistId: Long): Flow<List<TrackEntity>> =
        playlistDao.observeTracks(playlistId)

    /** Создаёт плейлист и сразу добавляет в него треки (если переданы). */
    suspend fun createPlaylist(name: String, trackIds: List<Long> = emptyList()): Long =
        db.withTransaction {
            val id = playlistDao.insertPlaylist(
                PlaylistEntity(name = name.trim(), createdAt = System.currentTimeMillis())
            )
            appendTracks(id, trackIds)
            id
        }

    /** Добавляет треки в конец плейлиста, пропуская уже существующие. Возвращает число добавленных. */
    suspend fun addTracksToPlaylist(playlistId: Long, trackIds: List<Long>): Int =
        db.withTransaction { appendTracks(playlistId, trackIds) }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) =
        playlistDao.removeEntry(playlistId, trackId)

    suspend fun deletePlaylist(playlistId: Long) = playlistDao.deletePlaylist(playlistId)

    private suspend fun appendTracks(playlistId: Long, trackIds: List<Long>): Int {
        var position = playlistDao.maxPosition(playlistId) + 1
        var added = 0
        for (trackId in trackIds.distinct()) {
            if (playlistDao.countEntry(playlistId, trackId) == 0) {
                playlistDao.insertEntry(
                    PlaylistEntryEntity(playlistId = playlistId, trackId = trackId, position = position++)
                )
                added++
            }
        }
        return added
    }
}