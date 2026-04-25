package com.example.bookbuddy.ui.splash

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookbuddy.ui.data.repository.AuthRepository
import com.example.bookbuddy.ui.data.repository.UserRepository
import kotlinx.coroutines.launch

class SplashViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val userRepository: UserRepository = UserRepository()
) : ViewModel() {

    private val _uiState = MutableLiveData<SplashUiState>(SplashUiState.Loading("Bootstrapping BookBuddy..."))
    val uiState: LiveData<SplashUiState> = _uiState

    fun route() {
        viewModelScope.launch {
            try {
                _uiState.value = SplashUiState.Loading("Validating secure session...")
                val user = authRepository.currentUser()
                if (user == null) {
                    _uiState.value = SplashUiState.RouteToLogin
                    return@launch
                }

                _uiState.value = SplashUiState.Loading("Refreshing identity status...")
                val refreshedUser = authRepository.reloadCurrentUser()
                if (refreshedUser == null || !refreshedUser.isEmailVerified) {
                    authRepository.signOut()
                    _uiState.value = SplashUiState.RouteToLogin
                    return@launch
                }

                _uiState.value = SplashUiState.Loading("Synchronizing reader profile...")
                val displayName = refreshedUser.displayName ?: refreshedUser.email?.substringBefore("@") ?: "Reader"
                userRepository.ensureProfileDocument(
                    uid = refreshedUser.uid,
                    name = displayName,
                    email = refreshedUser.email.orEmpty(),
                    isProfileComplete = false
                )

                val complete = userRepository.isProfileComplete(refreshedUser.uid)
                _uiState.value = if (complete) SplashUiState.RouteToDashboard else SplashUiState.RouteToProfileSetup
            } catch (e: Exception) {
                _uiState.value = SplashUiState.Error(e.localizedMessage ?: "Could not initialize the application.")
            }
        }
    }
}

sealed class SplashUiState {
    data class Loading(val message: String) : SplashUiState()
    data class Error(val message: String) : SplashUiState()
    data object RouteToLogin : SplashUiState()
    data object RouteToDashboard : SplashUiState()
    data object RouteToProfileSetup : SplashUiState()
}
