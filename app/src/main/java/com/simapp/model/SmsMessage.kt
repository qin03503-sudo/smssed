package com.simapp.model

data class SmsMessage(
    val id: Long,
    val sender: String,
    val phone: String,
    val body: String,
    val timestamp: Long,
    val type: String = "inbox"
)
