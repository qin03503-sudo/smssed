package com.simapp.service

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

object SyncEventBus {
    private val _events = MutableSharedFlow<Boolean>(replay = 0)
    val events: SharedFlow<Boolean> = _events

    fun onSyncStarted() {
        _events.tryEmit(true)
    }

    fun onSyncCompleted() {
        _events.tryEmit(false)
    }
}
