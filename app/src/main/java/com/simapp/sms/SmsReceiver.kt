package com.simapp.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.simapp.service.SyncService

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isEmpty()) return

        val address = messages[0].displayOriginatingAddress ?: return

        if (address in cachedSelectedSenders) {
            Log.d(TAG, "New SMS from monitored sender: $address")
            val serviceIntent = Intent(context, SyncService::class.java)
            serviceIntent.putExtra("trigger", "new_sms")
            context.startForegroundService(serviceIntent)
        }
    }

    companion object {
        @JvmStatic var cachedSelectedSenders: Set<String> = emptySet()
        private const val TAG = "SmsReceiver"
    }
}
