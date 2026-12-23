package com.clearsms.app.receiver

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.clearsms.app.data.local.db.MessageDao
import com.clearsms.app.data.telephony.SmsSender
import com.clearsms.app.domain.model.DeliveryStatus
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class SmsSentStatusReceiver : BroadcastReceiver() {

    @Inject lateinit var messageDao: MessageDao

    override fun onReceive(context: Context, intent: Intent) {
        val messageId = intent.getLongExtra(SmsSender.EXTRA_MESSAGE_ID, -1L)
        if (messageId <= 0L) return

        val status = when (intent.action) {
            SmsSender.ACTION_SMS_SENT -> if (resultCode == Activity.RESULT_OK) DeliveryStatus.SENT else DeliveryStatus.FAILED
            SmsSender.ACTION_SMS_DELIVERED -> if (resultCode == Activity.RESULT_OK) DeliveryStatus.DELIVERED else DeliveryStatus.SENT
            else -> return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                messageDao.updateDeliveryStatus(messageId, status)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
