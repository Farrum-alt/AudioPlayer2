package com.example.audioplayer.data

import android.util.Base64
import com.example.audioplayer.data.local.TrackEntity

/** Альбом, собранный из треков. */
data class AlbumSummary(
    val albumId: Long,
    val title: String,
    val artist: String,
    val artworkUri: String,
    val trackCount: Int,
)

/** Исполнитель, собранный из треков. */
data class ArtistSummary(
    val name: String,
    val albumCount: Int,
    val trackCount: Int,
    val artworkUri: String,
)

/** ID альбома берём из самого трека. */
fun TrackEntity.albumId(): Long = this.albumId

fun buildAlbums(tracks: List<TrackEntity>): List<AlbumSummary> =
    tracks.groupBy { it.albumId() }
        .map { (id, list) ->
            val first = list.firstOrNull { it.artworkUri.isNotBlank() } ?: list.first()
            AlbumSummary(
                albumId = id,
                title = list.first().album.ifBlank { "Без альбома" },
                artist = list.first().artist,
                artworkUri = first.artworkUri,
                trackCount = list.size,
            )
        }
        .sortedBy { it.title.lowercase() }

fun buildArtists(tracks: List<TrackEntity>): List<ArtistSummary> =
    tracks.groupBy { it.artist }
        .map { (name, list) ->
            ArtistSummary(
                name = name,
                albumCount = list.map { it.albumId() }.distinct().size,
                trackCount = list.size,
                artworkUri = list.firstOrNull { it.artworkUri.isNotBlank() }?.artworkUri ?: "",
            )
        }
        .sortedBy { it.name.lowercase() }

/** Имя исполнителя может содержать «/» и пробелы, поэтому передаём его в URL-безопасном Base64. */
fun String.toRouteKey(): String =
    Base64.encodeToString(
        toByteArray(Charsets.UTF_8),
        Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
    )

fun String.fromRouteKey(): String =
    String(
        Base64.decode(this, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING),
        Charsets.UTF_8
    )