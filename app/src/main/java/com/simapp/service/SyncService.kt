package com.simapp.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.simapp.MainActivity
import com.simapp.api.ApiClient
import com.simapp.api.SmsBatch
import com.simapp.data.LogRepository
import com.simapp.data.SettingsRepository
import com.simapp.model.SyncLogEntry
import com.simapp.sms.SmsReader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val BATCH_SIZE = 50

class SyncService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("SimApp")
            .setContentText("Syncing SMS...")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(
                PendingIntent.getActivity(
                    this, 0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .build()

        startForeground(NOTIFICATION_ID, notification)
        SyncEventBus.onSyncStarted()

        scope.launch {
            try {
                sync()
            } catch (e: Exception) {
                android.util.Log.e(TAG, "Sync failed", e)
            } finally {
                SyncEventBus.onSyncCompleted()
                stopSelf()
            }
        }

        return START_NOT_STICKY
    }

    private suspend fun sync() {
        val settingsRepo = SettingsRepository(this)
        val logRepo = LogRepository(this)

        val serverUrl = settingsRepo.serverUrl.first()
        val apiToken = settingsRepo.apiToken.first()
        val selectedSenders = settingsRepo.selectedSenders.first()

        if (serverUrl.isBlank() || apiToken.isBlank()) {
            android.util.Log.w(TAG, "Server URL or token not configured")
            return
        }
        if (selectedSenders.isEmpty()) {
            android.util.Log.w(TAG, "No senders selected")
            return
        }

        ApiClient.setBaseUrl(serverUrl)
        ApiClient.setToken(apiToken)

        val lastSync = settingsRepo.lastSyncTimestamp.first()
        val reader = SmsReader(contentResolver)
        val messages = reader.getMessagesFromSenders(selectedSenders, sinceTimestamp = lastSync)

        if (messages.isEmpty()) {
            android.util.Log.d(TAG, "No messages to sync")
            return
        }

        var allSuccess = true
        var totalSent = 0
        val errors = mutableListOf<String>()

        messages.chunked(BATCH_SIZE).forEach { batch ->
            try {
                val response = ApiClient.service.sendSmsBatch(SmsBatch(messages = batch))
                if (response.isSuccessful) {
                    totalSent += batch.size
                } else {
                    allSuccess = false
                    errors.add("${response.code()}: ${response.message()}")
                }
            } catch (e: Exception) {
                allSuccess = false
                errors.add(e.message ?: "Unknown error")
            }
        }

        logRepo.addLog(
            SyncLogEntry(
                id = System.currentTimeMillis(),
                senders = selectedSenders.toList(),
                messageCount = totalSent,
                success = allSuccess,
                errorMessage = if (errors.isEmpty()) null else errors.joinToString("; "),
                timestamp = System.currentTimeMillis()
            )
        )

        if (allSuccess) {
            settingsRepo.saveLastSyncTimestamp(System.currentTimeMillis())
            android.util.Log.d(TAG, "Sync completed: $totalSent messages")
        } else {
            android.util.Log.w(TAG, "Sync partial: $totalSent sent, errors: $errors")
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "SMS Sync",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "sms_sync"
        private const val NOTIFICATION_ID = 1
        private const val TAG = "SyncService"
    }
}
