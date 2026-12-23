package com.clearsms.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.clearsms.app.domain.repository.SmsRepository
import com.clearsms.app.ui.util.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Default SMS app receiver for incoming SMS_DELIVER broadcasts.
 * Never logs message bodies or OTP contents.
 */
@AndroidEntryPoint
class SmsDeliverReceiver : BroadcastReceiver() {

    @Inject lateinit var smsRepository: SmsRepository

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        val address = messages.first().originatingAddress.orEmpty().ifBlank { "Unknown" }
        val body = messages.joinToString(separator = "") { it.messageBody.orEmpty() }
        val timestamp = messages.first().timestampMillis

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val saved = smsRepository.ingestIncomingSms(address, body, timestamp)
                NotificationHelper.showIncomingSms(context, saved)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
