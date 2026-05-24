package com.tavern.ui.home

import android.app.Application
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tavern.data.api.ApiClient
import com.tavern.data.model.CharacterListItem
import com.tavern.data.model.DeleteCharacterRequest
import com.tavern.data.model.SwitchCharacterRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream

data class HomeUiState(
    val characters: List<CharacterListItem> = emptyList(),
    val currentCharacterId: String? = null,
    val isLoading: Boolean = false,
    val navigateToChat: Boolean = false,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val toastMessage: String? = null,
    val toastType: String = "ok",
    val serverUrl: String = ""
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val apiClient = ApiClient.getInstance(application)

    fun loadCharacters() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            try {
                val api = apiClient.getApi()
                val charsResponse = api.listCharacters()
                val currentResponse = api.getCurrentCharacter()

                val characters = charsResponse.body()?.characters ?: emptyList()
                val currentId = currentResponse.body()?.id
                val url = apiClient.getSavedServerUrl()

                _uiState.value = _uiState.value.copy(
                    characters = characters,
                    currentCharacterId = currentId,
                    isLoading = false,
                    serverUrl = url
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "加载失败: ${e.message}"
                )
            }
        }
    }

    fun selectCharacter(id: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val api = apiClient.getApi()
                val response = api.switchCharacter(SwitchCharacterRequest(id))
                if (response.isSuccessful && response.body()?.ok == true) {
                    _uiState.value = _uiState.value.copy(
                        currentCharacterId = id,
                        isLoading = false,
                        navigateToChat = true
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = response.body()?.error ?: "切换失败"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "切换失败: ${e.message}"
                )
            }
        }
    }

    fun deleteCharacter(id: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.deleteCharacter(DeleteCharacterRequest(id))
                if (response.isSuccessful && response.body()?.ok == true) {
                    loadCharacters()
                } else {
                    _uiState.value = _uiState.value.copy(
                        errorMessage = response.body()?.error ?: "删除失败"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = "删除失败: ${e.message}"
                )
            }
        }
    }

    fun importCharacter(context: Context, uri: Uri) {
        viewModelScope.launch {
            try {
                val file = uriToFile(context, uri)
                val requestBody = file.asRequestBody("*/*".toMediaTypeOrNull())
                val part = MultipartBody.Part.createFormData("file", file.name, requestBody)

                val api = apiClient.getApi()
                val response = api.importCharacter(part)
                if (response.isSuccessful && response.body()?.ok == true) {
                    loadCharacters()
                } else {
                    _uiState.value = _uiState.value.copy(
                        errorMessage = response.body()?.error ?: "导入失败"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = "导入失败: ${e.message}"
                )
            }
        }
    }

    fun onNavigated() {
        _uiState.value = _uiState.value.copy(navigateToChat = false)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun onSearchChange(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun showToast(message: String, type: String = "ok") {
        _uiState.value = _uiState.value.copy(toastMessage = message, toastType = type)
    }

    fun clearToast() {
        _uiState.value = _uiState.value.copy(toastMessage = null)
    }

    private fun uriToFile(context: Context, uri: Uri): File {
        val fileName = context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            cursor.moveToFirst()
            cursor.getString(nameIndex)
        } ?: "import_${System.currentTimeMillis()}"

        val tempFile = File(context.cacheDir, fileName)
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempFile).use { output ->
                input.copyTo(output)
            }
        }
        return tempFile
    }
}
