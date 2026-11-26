package com.example.audioplayer.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audioplayer.data.TrackRepository
import com.example.audioplayer.data.local.PlaylistEntity
import com.example.audioplayer.data.local.TrackEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** ViewModel одного плейлиста. Создаётся через фабрику, см. PlaylistScreen. */
class PlaylistDetailViewModel(
    private val repo: TrackRepository,
    val playlistId: Long,
) : ViewModel() {

    val playlist: StateFlow<PlaylistEntity?> = repo.observePlaylist(playlistId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val tracks: StateFlow<List<TrackEntity>> = repo.observePlaylistTracks(playlistId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun removeTrack(trackId: Long) {
        viewModelScope.launch { repo.removeTrackFromPlaylist(playlistId, trackId) }
    }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            repo.deletePlaylist(playlistId)
            onDone()
        }
    }
}