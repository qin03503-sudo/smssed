package com.simapp.model

data class SyncLogEntry(
    val id: Long,
    val senders: List<String>,
    val messageCount: Int,
    val success: Boolean,
    val errorMessage: String?,
    val timestamp: Long
)
