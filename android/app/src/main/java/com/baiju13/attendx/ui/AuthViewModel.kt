package com.baiju13.attendx.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baiju13.attendx.data.AuthRepository
import com.baiju13.attendx.data.MeResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val me: MeResponse? = null,
    val loggedIn: Boolean = false
)

class AuthViewModel(private val repository: AuthRepository) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state

    init {
        viewModelScope.launch {
            repository.accessToken.collect { token ->
                if (token != null && !_state.value.loggedIn) {
                    loadMe()
                }
            }
        }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _state.value = _state.value.copy(error = "Enter email and password")
            return
        }
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            val result = repository.login(email, password)
            result.onSuccess { loadMe() }
                .onFailure {
                    _state.value = _state.value.copy(loading = false, error = it.message)
                }
        }
    }

    private fun loadMe() {
        _state.value = _state.value.copy(loading = true)
        viewModelScope.launch {
            repository.me()
                .onSuccess {
                    _state.value = AuthUiState(loading = false, me = it, loggedIn = true)
                }
                .onFailure { error ->
                    val offlineMe = if (error.message?.startsWith("Cannot reach") == true) {
                        repository.cachedMe()
                    } else null
                    _state.value = if (offlineMe != null) {
                        AuthUiState(loading = false, me = offlineMe, loggedIn = true)
                    } else {
                        AuthUiState(loading = false, error = error.message, loggedIn = false)
                    }
                }
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            _state.value = AuthUiState()
        }
    }
}