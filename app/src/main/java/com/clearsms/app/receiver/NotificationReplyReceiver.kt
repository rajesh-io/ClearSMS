package com.clearsms.app.receiver

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.clearsms.app.domain.repository.SmsRepository
import com.clearsms.app.ui.util.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NotificationReplyReceiver : BroadcastReceiver() {

    @Inject lateinit var smsRepository: SmsRepository

    override fun onReceive(context: Context, intent: Intent) {
        val notifId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, -1)
        when (intent.action) {
            NotificationHelper.ACTION_COPY_OTP -> {
                val otp = intent.getStringExtra(NotificationHelper.EXTRA_OTP).orEmpty()
                if (otp.isNotEmpty()) {
                    val cm = context.getSystemService(ClipboardManager::class.java)
                    cm?.setPrimaryClip(ClipData.newPlainText("OTP", otp))
                    Toast.makeText(context, "OTP copied to clipboard", Toast.LENGTH_SHORT).show()
                }
                if (notifId > 0) NotificationManagerCompat.from(context).cancel(notifId)
            }
            NotificationHelper.ACTION_MARK_READ -> {
                val threadId = intent.getLongExtra(NotificationHelper.EXTRA_THREAD_ID, -1L)
                if (threadId > 0) {
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            smsRepository.markThreadRead(threadId)
                        } finally {
                            if (notifId > 0) NotificationManagerCompat.from(context).cancel(notifId)
                            pending.finish()
                        }
                    }
                }
            }
            NotificationHelper.ACTION_INLINE_REPLY -> {
                val replyText = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(NotificationHelper.KEY_REPLY_TEXT)?.toString().orEmpty()
                val address = intent.getStringExtra(NotificationHelper.EXTRA_ADDRESS).orEmpty()
                val threadId = intent.getLongExtra(NotificationHelper.EXTRA_THREAD_ID, -1L).takeIf { it > 0 }
                if (replyText.isNotBlank() && address.isNotBlank()) {
                    val pending = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            smsRepository.sendSms(address, replyText, threadId)
                            threadId?.let { smsRepository.markThreadRead(it) }
                        } finally {
                            if (notifId > 0) NotificationManagerCompat.from(context).cancel(notifId)
                            pending.finish()
                        }
                    }
                }
            }
        }
    }
}
