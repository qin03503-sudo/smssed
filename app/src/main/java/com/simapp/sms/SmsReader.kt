package com.simapp.sms

import android.content.ContentResolver
import android.net.Uri
import android.provider.Telephony
import com.simapp.model.SmsMessage

class SmsReader(private val contentResolver: ContentResolver) {

    private val uri: Uri = Telephony.Sms.CONTENT_URI

    fun getAllSenders(): List<Pair<String, String>> {
        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY
        )
        val cursor = contentResolver.query(
            uri, projection, null, null,
            "${Telephony.Sms.DATE} DESC"
        )
        val senders = linkedMapOf<String, String>()
        cursor?.use {
            val addressIdx = it.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIdx = it.getColumnIndex(Telephony.Sms.BODY)
            while (it.moveToNext()) {
                val address = it.getString(addressIdx) ?: continue
                val body = it.getString(bodyIdx) ?: ""
                if (address !in senders) {
                    senders[address] = body
                }
            }
        }
        return senders.toList()
    }

    fun getMessagesFromSenders(senders: Set<String>, sinceTimestamp: Long = 0L): List<SmsMessage> {
        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.TYPE
        )
        val senderClause = senders.joinToString(" OR ") {
            "${Telephony.Sms.ADDRESS} = ?"
        }
        val selection = if (sinceTimestamp > 0L) {
            "($senderClause) AND ${Telephony.Sms.DATE} > $sinceTimestamp"
        } else {
            senderClause
        }
        val selectionArgs = senders.toTypedArray()

        val cursor = contentResolver.query(
            uri, projection, selection, selectionArgs,
            "${Telephony.Sms.DATE} ASC"
        )
        val messages = mutableListOf<SmsMessage>()
        cursor?.use {
            val idIdx = it.getColumnIndex(Telephony.Sms._ID)
            val addrIdx = it.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIdx = it.getColumnIndex(Telephony.Sms.BODY)
            val dateIdx = it.getColumnIndex(Telephony.Sms.DATE)
            val typeIdx = it.getColumnIndex(Telephony.Sms.TYPE)
            while (it.moveToNext()) {
                val type = when (it.getInt(typeIdx)) {
                    Telephony.Sms.MESSAGE_TYPE_INBOX -> "inbox"
                    Telephony.Sms.MESSAGE_TYPE_SENT -> "sent"
                    else -> "unknown"
                }
                messages.add(
                    SmsMessage(
                        id = it.getLong(idIdx),
                        sender = it.getString(addrIdx) ?: "",
                        phone = it.getString(addrIdx) ?: "",
                        body = it.getString(bodyIdx) ?: "",
                        timestamp = it.getLong(dateIdx),
                        type = type
                    )
                )
            }
        }
        return messages
    }
}
