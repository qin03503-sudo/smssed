package com.simapp.ui.numbers

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.simapp.data.SettingsRepository
import com.simapp.sms.SmsReader
import com.simapp.service.SyncService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class SenderItem(
    val phone: String,
    val sampleBody: String,
    val isBank: Boolean,
    val isSelected: Boolean
)

data class NumbersUiState(
    val senders: List<SenderItem> = emptyList(),
    val isLoading: Boolean = false,
    val isSyncing: Boolean = false,
    val searchQuery: String = "",
    val error: String? = null
)

class NumbersViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(NumbersUiState())
    val uiState: StateFlow<NumbersUiState> = _uiState.asStateFlow()

    private val settingsRepo = SettingsRepository(application)
    private val bankKeywords = listOf(
        "bank", "account", "credited", "debited", "transaction",
        "balance", "withdrawal", "deposit", "transfer", "payment",
        "credit", "debit", "a/c", "acct", "ref:", "trf", "upi",
        "neft", "rtgs", "imps", "bKash", "nagad", "rocket"
    )

    init {
        loadSenders()
    }

    fun loadSenders() {
        val context = getApplication<Application>()
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            try {
                val reader = SmsReader(context.contentResolver)
                val allSenders = reader.getAllSenders()
                val selected = settingsRepo.selectedSenders.first()

                val items = allSenders.map { (phone, body) ->
                    SenderItem(
                        phone = phone,
                        sampleBody = body,
                        isBank = isBankSms(body, phone),
                        isSelected = phone in selected
                    )
                }
                _uiState.value = _uiState.value.copy(
                    senders = items,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = e.message
                )
            }
        }
    }

    fun toggleSender(phone: String) {
        viewModelScope.launch {
            val selected = settingsRepo.selectedSenders.first().toMutableSet()
            if (phone in selected) selected.remove(phone)
            else selected.add(phone)
            settingsRepo.saveSelectedSenders(selected)
            _uiState.value = _uiState.value.copy(
                senders = _uiState.value.senders.map {
                    if (it.phone == phone) it.copy(isSelected = !it.isSelected)
                    else it
                }
            )
        }
    }

    fun toggleBankSenders() {
        viewModelScope.launch {
            val bankPhones = _uiState.value.senders
                .filter { it.isBank }
                .map { it.phone }
                .toSet()
            settingsRepo.saveSelectedSenders(bankPhones)
            _uiState.value = _uiState.value.copy(
                senders = _uiState.value.senders.map {
                    if (it.isBank) it.copy(isSelected = true)
                    else it
                }
            )
        }
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun syncNow() {
        val context = getApplication<Application>()
        _uiState.value = _uiState.value.copy(isSyncing = true)
        val intent = android.content.Intent(context, SyncService::class.java)
        context.startForegroundService(intent)
        viewModelScope.launch {
            kotlinx.coroutines.delay(2000)
            _uiState.value = _uiState.value.copy(isSyncing = false)
        }
    }

    private fun isBankSms(body: String, phone: String): Boolean {
        val lower = body.lowercase()
        return bankKeywords.any { lower.contains(it) }
    }
}
