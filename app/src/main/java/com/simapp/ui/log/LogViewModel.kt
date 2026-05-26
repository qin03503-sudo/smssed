package com.simapp.ui.log

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.simapp.data.LogRepository
import com.simapp.model.SyncLogEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class LogUiState(
    val logs: List<SyncLogEntry> = emptyList()
)

class LogViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(LogUiState())
    val uiState: StateFlow<LogUiState> = _uiState.asStateFlow()

    private val logRepository = LogRepository(application)

    init {
        viewModelScope.launch {
            logRepository.logs.collect { logs ->
                _uiState.value = LogUiState(logs = logs.reversed())
            }
        }
    }
}
