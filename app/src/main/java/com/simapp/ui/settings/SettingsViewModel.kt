package com.simapp.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.simapp.api.ApiClient
import com.simapp.data.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class SettingsUiState(
    val serverUrl: String = "",
    val apiToken: String = "",
    val selectedCount: Int = 0,
    val testResult: String? = null,
    val isTesting: Boolean = false,
    val isSaved: Boolean = false
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val settingsRepo = SettingsRepository(application)

    init {
        viewModelScope.launch {
            val url = settingsRepo.serverUrl.first()
            val token = settingsRepo.apiToken.first()
            val selected = settingsRepo.selectedSenders.first()
            _uiState.value = SettingsUiState(
                serverUrl = url,
                apiToken = token,
                selectedCount = selected.size
            )
        }
    }

    fun updateServerUrl(url: String) {
        _uiState.value = _uiState.value.copy(serverUrl = url, isSaved = false)
    }

    fun updateApiToken(token: String) {
        _uiState.value = _uiState.value.copy(apiToken = token, isSaved = false)
    }

    fun save() {
        viewModelScope.launch {
            settingsRepo.saveServerUrl(_uiState.value.serverUrl)
            settingsRepo.saveApiToken(_uiState.value.apiToken)
            _uiState.value = _uiState.value.copy(isSaved = true)
        }
    }

    fun testConnection() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isTesting = true, testResult = null)
            try {
                val testService = ApiClient.createClient(
                    _uiState.value.serverUrl,
                    _uiState.value.apiToken
                )
                val response = testService.ping()
                if (response.isSuccessful) {
                    _uiState.value = _uiState.value.copy(
                        testResult = "Connection OK",
                        isTesting = false
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        testResult = "Error ${response.code()}: ${response.message()}",
                        isTesting = false
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    testResult = "Failed: ${e.message}",
                    isTesting = false
                )
            }
        }
    }
}
