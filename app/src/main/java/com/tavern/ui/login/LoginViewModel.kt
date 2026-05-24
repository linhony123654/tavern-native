package com.tavern.ui.login

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tavern.data.api.ApiClient
import com.tavern.data.model.AuthVerifyRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LoginUiState(
    val serverUrl: String = "http://10.0.2.2:8848",
    val apiKey: String = "",
    val isLoading: Boolean = false,
    val isLoggedIn: Boolean = false,
    val errorMessage: String? = null
)

class LoginViewModel(application: Application) : AndroidViewModel(application) {

    private val apiClient = ApiClient.getInstance(application)

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val savedUrl = apiClient.getSavedServerUrl()
            val savedKey = apiClient.getSavedApiKey()
            _uiState.value = _uiState.value.copy(serverUrl = savedUrl, apiKey = savedKey)
            if (savedKey.isNotBlank()) {
                apiClient.setApiKey(savedKey)
            }
        }
    }

    fun onServerUrlChange(url: String) {
        _uiState.value = _uiState.value.copy(serverUrl = url)
    }

    fun onApiKeyChange(key: String) {
        _uiState.value = _uiState.value.copy(apiKey = key)
    }

    fun login() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                apiClient.saveServerUrl(_uiState.value.serverUrl)
                val api = apiClient.getApi()
                val response = api.verifyAuth(AuthVerifyRequest(_uiState.value.apiKey))
                if (response.isSuccessful && response.body()?.ok == true) {
                    apiClient.saveApiKey(_uiState.value.apiKey)
                    apiClient.setApiKey(_uiState.value.apiKey)
                    _uiState.value = _uiState.value.copy(isLoggedIn = true, isLoading = false)
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = response.body()?.error ?: "登录失败"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "连接失败: ${e.message}"
                )
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}
