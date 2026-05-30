package com.shaun.salonmusical.ui.room

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shaun.salonmusical.data.model.Member
import com.shaun.salonmusical.data.model.Room
import com.shaun.salonmusical.data.model.Song
import com.shaun.salonmusical.data.remote.MissingApiKeyException
import com.shaun.salonmusical.data.remote.YouTubeRepository
import com.shaun.salonmusical.data.repository.RoomRepository
import com.shaun.salonmusical.util.extractVideoId
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RoomViewModel(
    val code: String,
    val displayName: String
) : ViewModel() {

    private val repo = RoomRepository()
    private val yt = YouTubeRepository()

    val hasYouTubeKey: Boolean = yt.hasApiKey

    var myUid by mutableStateOf<String?>(null)
        private set

    val room: StateFlow<Room?> =
        repo.observeRoom(code).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val queue: StateFlow<List<Song>> =
        repo.observeQueue(code).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val members: StateFlow<List<Member>> =
        repo.observeMembers(code).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Search state
    var searchResults by mutableStateOf<List<Song>>(emptyList())
        private set
    var isSearching by mutableStateOf(false)
        private set
    var searchError by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch { myUid = repo.ensureSignedIn() }
    }

    val isHost: Boolean
        get() = myUid != null && room.value?.createdBy == myUid

    // --- search & add ---

    fun search(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            isSearching = true
            searchError = null
            try {
                searchResults = yt.search(query.trim())
                if (searchResults.isEmpty()) searchError = "Aucun résultat"
            } catch (e: MissingApiKeyException) {
                searchError = "Pas de clé YouTube configurée (voir README) — tu peux ajouter par lien."
                searchResults = emptyList()
            } catch (e: Exception) {
                searchError = "Recherche impossible : ${e.message}"
                searchResults = emptyList()
            } finally {
                isSearching = false
            }
        }
    }

    fun clearSearch() {
        searchResults = emptyList()
        searchError = null
    }

    fun addSong(song: Song) {
        viewModelScope.launch {
            val newId = repo.addSong(code, song, displayName)
            // If nothing is playing yet, start this one automatically.
            if (room.value?.currentSongId == null) repo.playSong(code, newId)
            clearSearch()
        }
    }

    fun addByUrl(url: String) {
        val vid = extractVideoId(url)
        if (vid == null) {
            searchError = "Lien YouTube invalide"
            return
        }
        viewModelScope.launch {
            val song = runCatching { yt.fetchVideo(vid) }
                .getOrDefault(Song(videoId = vid, title = "Lien YouTube"))
            val newId = repo.addSong(code, song, displayName)
            if (room.value?.currentSongId == null) repo.playSong(code, newId)
        }
    }

    // --- playback controls (anyone can drive the room) ---

    fun playNow(song: Song) {
        viewModelScope.launch { repo.playSong(code, song.id) }
    }

    fun togglePlay() {
        val r = room.value ?: return
        viewModelScope.launch {
            when {
                r.currentSongId == null -> queue.value.firstOrNull()?.let { repo.playSong(code, it.id) }
                r.isPlaying -> repo.pause(code, r)
                else -> repo.resume(code, r)
            }
        }
    }

    fun skipNext() {
        val r = room.value ?: return
        val q = queue.value
        val idx = q.indexOfFirst { it.id == r.currentSongId }
        val next = q.getOrNull(idx + 1)
        viewModelScope.launch {
            if (next != null) repo.playSong(code, next.id) else repo.stop(code)
        }
    }

    /** Called when a client's player reports the video ended. Only the host advances,
     * to avoid two clients both skipping (which would jump a track). */
    fun onSongEnded() {
        if (isHost) skipNext()
    }

    fun removeFromQueue(song: Song) {
        viewModelScope.launch { repo.removeSong(code, song.id) }
    }
}

class RoomViewModelFactory(
    private val code: String,
    private val displayName: String
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T =
        RoomViewModel(code, displayName) as T
}
