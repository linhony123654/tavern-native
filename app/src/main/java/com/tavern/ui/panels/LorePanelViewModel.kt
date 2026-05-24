package com.tavern.ui.panels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tavern.data.api.ApiClient
import com.tavern.data.model.LoreFileItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LorePanelUiState(
    val files: List<LoreFileItem> = emptyList(),
    val fileContent: String? = null,
    val currentFileName: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class LorePanelViewModel(application: Application) : AndroidViewModel(application) {
    private val apiClient = ApiClient.getInstance(application)
    private val _uiState = MutableStateFlow(LorePanelUiState())
    val uiState: StateFlow<LorePanelUiState> = _uiState.asStateFlow()

    fun loadFiles() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                val api = apiClient.getApi()
                val scriptsResponse = api.getLoreScripts()
                val currentScript = scriptsResponse.body()?.current

                if (currentScript != null) {
                    val filesResponse = api.getLoreFiles(currentScript)
                    val files = filesResponse.body()?.files ?: emptyList()
                    _uiState.value = _uiState.value.copy(
                        files = files,
                        isLoading = false
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "未找到当前角色卡的背景脚本"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "加载失败"
                )
            }
        }
    }

    fun loadFileContent(fileName: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                val api = apiClient.getApi()
                val response = api.getLoreContent(fileName)
                if (response.isSuccessful) {
                    val content = response.body()?.content
                    if (content != null) {
                        _uiState.value = _uiState.value.copy(
                            fileContent = content,
                            currentFileName = fileName,
                            isLoading = false
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            errorMessage = "文件内容为空"
                        )
                    }
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "读取失败: ${response.code()}"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "读取失败"
                )
            }
        }
    }

    fun clearFileContent() {
        _uiState.value = _uiState.value.copy(fileContent = null, currentFileName = null)
    }
}
