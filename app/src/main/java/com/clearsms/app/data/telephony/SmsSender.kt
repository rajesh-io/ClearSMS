package com.clearsms.app.data.telephony

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.SmsManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sends SMS (including multipart messages) using Android's SmsManager
 * with sent & delivery report PendingIntents.
 */
@Singleton
class SmsSender @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val ACTION_SMS_SENT = "com.clearsms.app.ACTION_SMS_SENT"
        const val ACTION_SMS_DELIVERED = "com.clearsms.app.ACTION_SMS_DELIVERED"
        const val EXTRA_MESSAGE_ID = "extra_message_id"
    }

    fun send(destination: String, body: String, localMessageId: Long): Result<Unit> = runCatching {
        require(SmsRoleHelper.hasSendSmsPermission(context)) {
            "SEND_SMS permission is required to send messages."
        }
        val smsManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        } ?: error("SMS service unavailable on this device.")

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val sentIntent = PendingIntent.getBroadcast(
            context,
            localMessageId.toInt(),
            Intent(ACTION_SMS_SENT).apply {
                setPackage(context.packageName)
                putExtra(EXTRA_MESSAGE_ID, localMessageId)
            },
            flags
        )
        val deliveredIntent = PendingIntent.getBroadcast(
            context,
            (localMessageId + 100_000).toInt(),
            Intent(ACTION_SMS_DELIVERED).apply {
                setPackage(context.packageName)
                putExtra(EXTRA_MESSAGE_ID, localMessageId)
            },
            flags
        )

        val parts = smsManager.divideMessage(body)
        if (parts.size > 1) {
            val sentList = ArrayList(parts.map { sentIntent })
            val deliveredList = ArrayList(parts.map { deliveredIntent })
            smsManager.sendMultipartTextMessage(destination, null, parts, sentList, deliveredList)
        } else {
            smsManager.sendTextMessage(destination, null, body, sentIntent, deliveredIntent)
        }
    }
}
