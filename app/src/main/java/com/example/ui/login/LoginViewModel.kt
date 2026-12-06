package com.example.ui.login

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DashboardProfile
import com.example.data.SanatanamRepository
import com.example.ui.onboarding.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val identifier: String = "",
    val password: String = "",
    val rememberMe: Boolean = true,
    val isPasswordVisible: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val forgetUsernameLoading: Boolean = false,
    val forgetUsernameResult: String? = null,
    val forgetUsernameSuccess: Boolean = false,
    val forgetPasswordLoading: Boolean = false,
    val forgetPasswordResult: String? = null,
    val forgetPasswordSuccess: Boolean = false
)

class LoginViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SanatanamRepository(application)

    private val _uiState = MutableStateFlow(
        LoginUiState(
            identifier = repository.getRememberedIdentifier(),
            rememberMe = repository.isRememberChecked()
        )
    )
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onIdentifierChange(value: String) {
        _uiState.update { it.copy(identifier = value, errorMessage = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun onRememberChange(checked: Boolean) {
        _uiState.update { it.copy(rememberMe = checked) }
    }

    fun onTogglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun submitLogin(
        language: AppLanguage,
        onSuccess: (String, DashboardProfile?) -> Unit
    ) {
        val current = _uiState.value
        val id = current.identifier.trim()
        val pass = current.password

        if (id.isEmpty()) {
            _uiState.update {
                it.copy(
                    errorMessage = if (language == AppLanguage.HI) {
                        "कृपया युज़रनेम / ईमेल / SSS ID दर्ज करें।"
                    } else {
                        "Please enter Username / Email / SSS ID."
                    }
                )
            }
            return
        }
        if (pass.isEmpty()) {
            _uiState.update {
                it.copy(
                    errorMessage = if (language == AppLanguage.HI) {
                        "कृपया पासवर्ड दर्ज करें।"
                    } else {
                        "Please enter your password."
                    }
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.login(id, pass, current.rememberMe)
            _uiState.update { it.copy(isLoading = false) }
            if (result.ok) {
                onSuccess(result.message, result.seedProfile)
            } else {
                _uiState.update { it.copy(errorMessage = result.message) }
            }
        }
    }

    fun clearForgetUsernameState() {
        _uiState.update {
            it.copy(
                forgetUsernameLoading = false,
                forgetUsernameResult = null,
                forgetUsernameSuccess = false
            )
        }
    }

    fun submitForgetUsername(contact: String, language: AppLanguage) {
        val clean = contact.trim()
        if (clean.isEmpty()) {
            _uiState.update {
                it.copy(
                    forgetUsernameSuccess = false,
                    forgetUsernameResult = if (language == AppLanguage.HI) {
                        "कृपया पंजीकृत ईमेल या मोबाइल नंबर दर्ज करें।"
                    } else {
                        "Please enter your registered email or mobile."
                    }
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(forgetUsernameLoading = true, forgetUsernameResult = null) }
            val result = repository.forgetUsername(clean)
            _uiState.update {
                it.copy(
                    forgetUsernameLoading = false,
                    forgetUsernameSuccess = result.ok,
                    forgetUsernameResult = result.message
                )
            }
        }
    }

    fun clearForgetPasswordState() {
        _uiState.update {
            it.copy(
                forgetPasswordLoading = false,
                forgetPasswordResult = null,
                forgetPasswordSuccess = false
            )
        }
    }

    fun submitForgetPassword(identifier: String, language: AppLanguage) {
        val clean = identifier.trim()
        if (clean.isEmpty()) {
            _uiState.update {
                it.copy(
                    forgetPasswordSuccess = false,
                    forgetPasswordResult = if (language == AppLanguage.HI) {
                        "कृपया Username / Email / SSS ID दर्ज करें।"
                    } else {
                        "Please enter Username / Email / SSS ID."
                    }
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(forgetPasswordLoading = true, forgetPasswordResult = null) }
            val result = repository.forgetPassword(clean)
            _uiState.update {
                it.copy(
                    forgetPasswordLoading = false,
                    forgetPasswordSuccess = result.ok,
                    forgetPasswordResult = result.message
                )
            }
        }
    }
}
