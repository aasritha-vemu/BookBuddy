package com.example.bookbuddy.ui.auth

import android.util.Patterns
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookbuddy.ui.data.repository.AuthRepository
import com.example.bookbuddy.ui.data.repository.UserRepository
import kotlinx.coroutines.launch

class LoginViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val userRepository: UserRepository = UserRepository()
) : ViewModel() {

    private val _uiState = MutableLiveData<LoginUiState>(LoginUiState.Idle)
    val uiState: LiveData<LoginUiState> = _uiState

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = LoginUiState.Error("Email and password are required.")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.value = LoginUiState.InvalidEmail
            return
        }

        viewModelScope.launch {
            try {
                _uiState.value = LoginUiState.Loading("Authenticating your account...")
                val user = authRepository.signIn(email, password)
                val refreshedUser = authRepository.reloadCurrentUser()
                if (refreshedUser == null || !refreshedUser.isEmailVerified) {
                    authRepository.sendVerification(user)
                    authRepository.signOut()
                    _uiState.value = LoginUiState.Error("Verify your email first. A fresh verification link has been sent.")
                    return@launch
                }

                userRepository.ensureProfileDocument(
                    uid = refreshedUser.uid,
                    name = refreshedUser.displayName ?: refreshedUser.email?.substringBefore("@") ?: "Reader",
                    email = refreshedUser.email.orEmpty(),
                    isProfileComplete = false
                )

                val complete = userRepository.isProfileComplete(refreshedUser.uid)
                _uiState.value = if (complete) LoginUiState.RouteToDashboard else LoginUiState.RouteToProfileSetup
            } catch (e: Exception) {
                _uiState.value = LoginUiState.Error(e.localizedMessage ?: "Sign-in failed.")
            }
        }
    }

    fun resetPassword(email: String) {
        if (email.isBlank()) {
            _uiState.value = LoginUiState.Error("Enter your email address to reset your password.")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _uiState.value = LoginUiState.InvalidEmail
            return
        }

        viewModelScope.launch {
            try {
                _uiState.value = LoginUiState.Loading("Dispatching reset email...")
                authRepository.sendPasswordReset(email)
                _uiState.value = LoginUiState.PasswordResetSent
            } catch (e: Exception) {
                _uiState.value = LoginUiState.Error(e.localizedMessage ?: "Could not send reset email.")
            }
        }
    }
}

sealed class LoginUiState {
    data object Idle : LoginUiState()
    data class Loading(val message: String) : LoginUiState()
    data class Error(val message: String) : LoginUiState()
    data object InvalidEmail : LoginUiState()
    data object PasswordResetSent : LoginUiState()
    data object RouteToDashboard : LoginUiState()
    data object RouteToProfileSetup : LoginUiState()
}
