package com.shaun.salonmusical.ui.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shaun.salonmusical.data.repository.RoomRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RoomArgs(val code: String, val displayName: String)

class HomeViewModel : ViewModel() {

    private val repo = RoomRepository()

    var isLoading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private val _navigateTo = MutableStateFlow<RoomArgs?>(null)
    val navigateTo = _navigateTo.asStateFlow()

    fun createRoom(roomName: String, displayName: String) {
        if (displayName.isBlank()) { error = "Choisis un pseudo"; return }
        launchGuarded {
            val created = repo.createRoom(roomName.trim(), displayName.trim())
            _navigateTo.value = RoomArgs(created, displayName.trim())
        }
    }

    fun joinRoom(code: String, displayName: String) {
        if (displayName.isBlank()) { error = "Choisis un pseudo"; return }
        if (code.isBlank()) { error = "Entre un code"; return }
        launchGuarded {
            val clean = code.trim().uppercase()
            if (repo.joinRoom(clean, displayName.trim())) {
                _navigateTo.value = RoomArgs(clean, displayName.trim())
            } else {
                error = "Salon introuvable"
            }
        }
    }

    fun consumeNavigation() { _navigateTo.value = null }

    private fun launchGuarded(block: suspend () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            error = null
            try {
                block()
            } catch (e: Exception) {
                error = e.message ?: "Une erreur est survenue"
            } finally {
                isLoading = false
            }
        }
    }
}
