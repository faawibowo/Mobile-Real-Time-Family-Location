package com.yourapp.nimons360.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.yourapp.nimons360.data.api.ApiService
import com.yourapp.nimons360.data.model.LoginRequest
import com.yourapp.nimons360.utils.TokenManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

class LoginViewModel(
    private val apiService: ApiService,
    private val tokenManager: TokenManager
) : ViewModel() {

    sealed class LoginState {
        object Idle : LoginState()
        object Loading : LoginState()
        object Success : LoginState()
        data class Error(val message: String) : LoginState()
    }

    private val _state = MutableStateFlow<LoginState>(LoginState.Idle)
    val state: StateFlow<LoginState> = _state

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _state.value = LoginState.Error("Email and password cannot be empty")
            return
        }

        viewModelScope.launch {
            _state.value = LoginState.Loading
            try {
                val response = apiService.login(LoginRequest(email, password))
                tokenManager.saveToken(response.data.token)
                _state.value = LoginState.Success
            } catch (e: HttpException) {
                val message = when (e.code()) {
                    401 -> "Invalid email or password"
                    else -> "Login failed (${e.code()})"
                }
                _state.value = LoginState.Error(message)
            } catch (e: Exception) {
                _state.value = LoginState.Error("Network error: ${e.message}")
            }
        }
    }

    class Factory(
        private val apiService: ApiService,
        private val tokenManager: TokenManager
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return LoginViewModel(apiService, tokenManager) as T
        }
    }
}