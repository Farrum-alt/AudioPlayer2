package com.example.audioplayer.ui.library

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audioplayer.data.AlbumSummary
import com.example.audioplayer.data.ArtistSummary
import com.example.audioplayer.data.MediaScanner
import com.example.audioplayer.data.TrackRepository
import com.example.audioplayer.data.albumId
import com.example.audioplayer.data.buildAlbums
import com.example.audioplayer.data.buildArtists
import com.example.audioplayer.data.local.AppDatabase
import com.example.audioplayer.data.local.PlayHistoryEntity
import com.example.audioplayer.data.local.PlaylistSummary
import com.example.audioplayer.data.local.TrackEntity
import com.example.audioplayer.player.PlaybackManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Режимы сортировки. Ручной порядок («Своя») хранится отдельно и не сбивается. */
enum class SortMode(val title: String) {
    CUSTOM("Своя (ручной порядок)"),
    TITLE("По названию"),
    ARTIST("По исполнителю"),
    ALBUM("По альбому"),
    ADDED("По дате добавления"),
    DURATION("По длительности"),
}

data class HomeData(
    val history: List<TrackEntity> = emptyList(),
    val favorites: List<TrackEntity> = emptyList(),
    val popular: List<TrackEntity> = emptyList(),
    val recentlyAdded: List<TrackEntity> = emptyList(),
    val recentAlbums: List<AlbumSummary> = emptyList(),
    val recentArtists: List<ArtistSummary> = emptyList(),
    val totalPlays: Int = 0,
    val totalSeconds: Long = 0,
    val uniqueTracks: Int = 0,
    val topTrack: String = "",
)

data class SearchResults(
    val tracks: List<TrackEntity> = emptyList(),
    val albums: List<AlbumSummary> = emptyList(),
    val artists: List<ArtistSummary> = emptyList(),
)

class LibraryViewModel(app: Application) : AndroidViewModel(app) {

    private val db = AppDatabase.get(app)
    private val repo = TrackRepository(db)
    private val playback = PlaybackManager.get(app)
    private val prefs = app.getSharedPreferences("library", Context.MODE_PRIVATE)

    /** Ручной порядок (sortOrder), как в БД. */
    private val _tracks = MutableStateFlow<List<TrackEntity>>(emptyList())
    val tracks: StateFlow<List<TrackEntity>> = _tracks.asStateFlow()

    private val _sortMode = MutableStateFlow(
        runCatching { SortMode.valueOf(prefs.getString("sort", "CUSTOM")!!) }
            .getOrDefault(SortMode.CUSTOM)
    )
    val sortMode: StateFlow<SortMode> = _sortMode.asStateFlow()

    /** Треки в выбранном режиме. Именно этот список показывается на вкладке и играет. */
    val sortedTracks: StateFlow<List<TrackEntity>> =
        combine(_tracks, _sortMode) { list, mode -> sortTracks(list, mode) }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val albums: StateFlow<List<AlbumSummary>> = _tracks
        .map { buildAlbums(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val artists: StateFlow<List<ArtistSummary>> = _tracks
        .map { buildArtists(it) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val playlists: StateFlow<List<PlaylistSummary>> = repo.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val plays: Flow<List<PlayHistoryEntity>> = db.playHistoryDao().observeAll()

    val home: StateFlow<HomeData> = combine(_tracks, plays, albums, artists) { t, p, al, ar ->
        buildHome(t, p, al, ar)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, HomeData())

    val searchQuery = MutableStateFlow("")

    val searchResults: StateFlow<SearchResults> =
        combine(_tracks, searchQuery) { t, q -> search(t, q) }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, SearchResults())

    val pendingAdd = MutableStateFlow<List<TrackEntity>?>(null)

    init {
        viewModelScope.launch {
            repo.observeTracks().collect { _tracks.value = it }
        }
    }

    // ---------- Сортировка ----------

    fun setSortMode(mode: SortMode) {
        prefs.edit().putString("sort", mode.name).apply()
        _sortMode.value = mode
    }

    private fun sortTracks(list: List<TrackEntity>, mode: SortMode): List<TrackEntity> =
        when (mode) {
            SortMode.CUSTOM -> list
            SortMode.TITLE -> list.sortedBy { it.title.lowercase() }
            SortMode.ARTIST -> list.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
            SortMode.ALBUM -> list.sortedWith(compareBy({ it.album.lowercase() }, { it.title.lowercase() }))
            SortMode.ADDED -> list.sortedByDescending { it.dateAdded }
            SortMode.DURATION -> list.sortedByDescending { it.durationMs }
        }

    // ---------- Треки ----------

    fun rescan() {
        viewModelScope.launch {
            val scanned = withContext(Dispatchers.IO) { MediaScanner.scan(getApplication()) }
            repo.sync(scanned)
        }
    }

    /** Перестановка работает только в режиме «Своя». Индексы совпадают с ручным порядком. */
    fun move(from: Int, to: Int) {
        if (_sortMode.value != SortMode.CUSTOM) return
        val list = _tracks.value.toMutableList()
        if (from == to || from !in list.indices || to !in list.indices) return
        list.add(to, list.removeAt(from))
        _tracks.value = list
        playback.moveInQueue(from, to, list.size)
        viewModelScope.launch { repo.saveOrder(list) }
    }

    fun moveToTop(index: Int) = move(index, 0)

    fun moveToBottom(index: Int) = move(index, _tracks.value.lastIndex)

    fun playAll(list: List<TrackEntity>, startIndex: Int = 0) {
        if (list.isNotEmpty()) playback.playQueue(list, startIndex)
    }

    fun playShuffled(list: List<TrackEntity>) {
        if (list.isNotEmpty()) playback.playQueue(list.shuffled(), 0)
    }

    // ---------- Главная ----------

    private fun buildHome(
        tracks: List<TrackEntity>,
        plays: List<PlayHistoryEntity>,
        albums: List<AlbumSummary>,
        artists: List<ArtistSummary>,
    ): HomeData {
        val byId = tracks.associateBy { it.id }
        val lastPlayed = plays.groupBy { it.trackId }.mapValues { e -> e.value.maxOf { it.timestamp } }
        val counts = plays.groupingBy { it.trackId }.eachCount()

        val history = lastPlayed.entries
            .sortedByDescending { it.value }
            .mapNotNull { byId[it.key] }
            .take(20)
        val popular = counts.entries
            .sortedByDescending { it.value }
            .mapNotNull { byId[it.key] }
            .take(20)

        val albumLast = tracks.groupBy { it.albumId() }.mapValues { (_, list) ->
            list.maxOfOrNull { lastPlayed[it.id] ?: 0L } ?: 0L
        }
        val artistLast = tracks.groupBy { it.artist }.mapValues { (_, list) ->
            list.maxOfOrNull { lastPlayed[it.id] ?: 0L } ?: 0L
        }

        return HomeData(
            history = history,
            favorites = tracks.filter { it.isFavorite }.take(20),
            popular = popular,
            recentlyAdded = tracks.sortedByDescending { it.dateAdded }.take(10),
            recentAlbums = albums
                .filter { (albumLast[it.albumId] ?: 0L) > 0L }
                .sortedByDescending { albumLast[it.albumId] ?: 0L }
                .take(10),
            recentArtists = artists
                .filter { (artistLast[it.name] ?: 0L) > 0L }
                .sortedByDescending { artistLast[it.name] ?: 0L }
                .take(10),
            totalPlays = plays.size,
            totalSeconds = plays.sumOf { it.durationSec.toLong() },
            uniqueTracks = plays.map { it.trackId }.toSet().size,
            topTrack = popular.firstOrNull()?.title ?: "",
        )
    }

    // ---------- Поиск ----------

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    private fun search(tracks: List<TrackEntity>, rawQuery: String): SearchResults {
        val q = rawQuery.trim().lowercase()
        if (q.isEmpty()) return SearchResults()
        return SearchResults(
            tracks = tracks.filter {
                it.title.lowercase().contains(q) ||
                        it.artist.lowercase().contains(q) ||
                        it.album.lowercase().contains(q)
            }.take(100),
            albums = buildAlbums(tracks).filter {
                it.title.lowercase().contains(q) || it.artist.lowercase().contains(q)
            }.take(30),
            artists = buildArtists(tracks).filter {
                it.name.lowercase().contains(q)
            }.take(30),
        )
    }

    // ---------- Плейлисты ----------

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repo.createPlaylist(name) }
    }

    fun requestAdd(tracks: List<TrackEntity>) {
        if (tracks.isNotEmpty()) pendingAdd.value = tracks
    }

    fun dismissAdd() {
        pendingAdd.value = null
    }

    fun addPendingToPlaylist(playlistId: Long) {
        val tracks = pendingAdd.value ?: return
        pendingAdd.value = null
        viewModelScope.launch { repo.addTracksToPlaylist(playlistId, tracks.map { it.id }) }
    }

    fun createPlaylistWithPending(name: String) {
        if (name.isBlank()) return
        val tracks = pendingAdd.value.orEmpty()
        pendingAdd.value = null
        viewModelScope.launch { repo.createPlaylist(name, tracks.map { it.id }) }
    }
    /** Сохраняет порядок, собранный в окне «Порядок треков». */
    fun saveManualOrder(list: List<TrackEntity>) {
        val ordered = list.mapIndexed { i, t -> t.copy(sortOrder = i) }
        _tracks.value = ordered
        viewModelScope.launch { repo.saveOrder(ordered) }
    }
}