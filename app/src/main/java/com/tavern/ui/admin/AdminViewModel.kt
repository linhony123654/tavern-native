package com.tavern.ui.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tavern.data.api.ApiClient
import com.tavern.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AdminUiState(
    val serverInfo: AdminServerInfo? = null,
    val projectInfo: AdminProjectInfo? = null,
    val authInfo: AdminAuthInfo? = null,
    val interfaces: List<Map<String, Any>>? = null,
    val apiKeys: List<ApiKeyItem> = emptyList(),
    val users: List<UserInfo> = emptyList(),
    val queryResult: AdminQueryResponse? = null,
    val tables: List<String> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val newKeyValue: String? = null
)

class AdminViewModel(application: Application) : AndroidViewModel(application) {
    private val apiClient = ApiClient.getInstance(application)
    private val _uiState = MutableStateFlow(AdminUiState())
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    fun loadAll() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val api = apiClient.getApi()
                val statsResp = api.getAdminStats()
                val keysResp = api.getApiKeys()
                val usersResp = api.getAdminUsers()
                val tablesResp = api.getQueryTables()

                val statsBody = statsResp.body()
                _uiState.value = _uiState.value.copy(
                    serverInfo = statsBody?.server,
                    projectInfo = statsBody?.project,
                    authInfo = statsBody?.auth,
                    interfaces = statsBody?.interfaces,
                    apiKeys = keysResp.body()?.keys ?: emptyList(),
                    users = usersResp.body()?.users ?: emptyList(),
                    tables = tablesResp.body()?.tables ?: emptyList(),
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "加载失败: ${e.message}"
                )
            }
        }
    }

    fun createApiKey(name: String, role: String = "user") {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.createApiKey(CreateApiKeyRequest(name, role))
                response.body()?.key?.let { key ->
                    _uiState.value = _uiState.value.copy(newKeyValue = key)
                }
                loadAll()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(errorMessage = "创建失败: ${e.message}")
            }
        }
    }

    fun deleteApiKey(key: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                api.deleteApiKey(DeleteApiKeyRequest(key))
                loadAll()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(errorMessage = "删除失败: ${e.message}")
            }
        }
    }

    fun deleteUser(username: String) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                api.deleteAdminUser(DeleteUserRequest(username))
                loadAll()
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(errorMessage = "删除失败: ${e.message}")
            }
        }
    }

    fun executeQuery(db: String?, type: String?, table: String?, limit: Int, sql: String?) {
        viewModelScope.launch {
            try {
                val api = apiClient.getApi()
                val response = api.adminQuery(
                    AdminQueryRequest(
                        db = db,
                        type = type,
                        table = table,
                        limit = limit,
                        sql = sql
                    )
                )
                _uiState.value = _uiState.value.copy(queryResult = response.body())
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(errorMessage = "查询失败: ${e.message}")
            }
        }
    }

    fun clearNewKey() {
        _uiState.value = _uiState.value.copy(newKeyValue = null)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }
}
