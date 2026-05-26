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

        scope.launch {
            try {
                sync()
            } catch (e: Exception) {
                android.util.Log.e(TAG, "Sync failed", e)
            } finally {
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

        val reader = SmsReader(contentResolver)
        val messages = reader.getMessagesFromSenders(selectedSenders)

        if (messages.isEmpty()) {
            android.util.Log.d(TAG, "No messages to sync")
            return
        }

        try {
            val response = ApiClient.service.sendSmsBatch(SmsBatch(messages = messages))
            val success = response.isSuccessful
            logRepo.addLog(
                SyncLogEntry(
                    id = System.currentTimeMillis(),
                    senders = selectedSenders.toList(),
                    messageCount = messages.size,
                    success = success,
                    errorMessage = if (success) null else "${response.code()}: ${response.message()}",
                    timestamp = System.currentTimeMillis()
                )
            )
            android.util.Log.d(TAG, "Sync completed: ${messages.size} messages")
        } catch (e: Exception) {
            logRepo.addLog(
                SyncLogEntry(
                    id = System.currentTimeMillis(),
                    senders = selectedSenders.toList(),
                    messageCount = messages.size,
                    success = false,
                    errorMessage = e.message,
                    timestamp = System.currentTimeMillis()
                )
            )
            android.util.Log.e(TAG, "Sync failed", e)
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
