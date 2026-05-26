package com.simapp.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.simapp.data.SettingsRepository
import com.simapp.service.SyncService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isEmpty()) return

        val address = messages[0].displayOriginatingAddress ?: return
        val repo = SettingsRepository(context)

        val selectedSenders = runBlocking {
            repo.selectedSenders.first()
        }

        if (address in selectedSenders) {
            Log.d(TAG, "New SMS from monitored sender: $address")
            val serviceIntent = Intent(context, SyncService::class.java)
            serviceIntent.putExtra("trigger", "new_sms")
            context.startForegroundService(serviceIntent)
        }
    }

    companion object {
        private const val TAG = "SmsReceiver"
    }
}
