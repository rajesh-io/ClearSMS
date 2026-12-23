package com.clearsms.app.ui.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.clearsms.app.MainActivity
import com.clearsms.app.R
import com.clearsms.app.data.telephony.SmsRoleHelper
import com.clearsms.app.domain.model.SmsCategory
import com.clearsms.app.domain.model.SmsMessage

object NotificationHelper {
    const val CHANNEL_MESSAGES = "channel_messages"
    const val CHANNEL_OTP = "channel_otp"
    const val CHANNEL_REMINDERS = "channel_reminders"

    const val ACTION_INLINE_REPLY = "com.clearsms.app.ACTION_INLINE_REPLY"
    const val ACTION_MARK_READ = "com.clearsms.app.ACTION_MARK_READ"
    const val ACTION_COPY_OTP = "com.clearsms.app.ACTION_COPY_OTP"

    const val KEY_REPLY_TEXT = "key_reply_text"
    const val EXTRA_THREAD_ID = "extra_thread_id"
    const val EXTRA_ADDRESS = "extra_address"
    const val EXTRA_OTP = "extra_otp"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_MESSAGES, "Messages", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Incoming personal and important SMS alerts"
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_OTP, "OTP Alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Time-sensitive OTP codes with quick copy action"
            }
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_REMINDERS, "Smart Reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "Local notifications for confirmed bill and travel reminders"
            }
        )
    }

    fun showIncomingSms(context: Context, msg: SmsMessage) {
        if (msg.isSpam || !SmsRoleHelper.hasNotificationPermission(context)) return
        ensureChannels(context)

        val notifId = (msg.threadId % Int.MAX_VALUE).toInt()
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openIntent = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java).apply {
                this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_THREAD_ID, msg.threadId)
            },
            flags
        )

        val isOtp = msg.category == SmsCategory.OTP && !msg.extractedOtp.isNullOrBlank()
        val channelId = if (isOtp) CHANNEL_OTP else CHANNEL_MESSAGES

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(if (isOtp) "OTP from ${msg.senderHeader}" else msg.senderHeader)
            .setContentText(if (isOtp) "Code: ${msg.extractedOtp}" else msg.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(msg.body))
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        if (isOtp) {
            val copyIntent = PendingIntent.getBroadcast(
                context,
                notifId + 20_000,
                Intent(ACTION_COPY_OTP).apply {
                    setPackage(context.packageName)
                    putExtra(EXTRA_OTP, msg.extractedOtp)
                    putExtra(EXTRA_NOTIFICATION_ID, notifId)
                },
                flags
            )
            builder.addAction(0, "Copy OTP", copyIntent)
        } else {
            val remoteInput = RemoteInput.Builder(KEY_REPLY_TEXT).setLabel("Reply").build()
            val replyPending = PendingIntent.getBroadcast(
                context,
                notifId + 10_000,
                Intent(ACTION_INLINE_REPLY).apply {
                    setPackage(context.packageName)
                    putExtra(EXTRA_THREAD_ID, msg.threadId)
                    putExtra(EXTRA_ADDRESS, msg.address)
                    putExtra(EXTRA_NOTIFICATION_ID, notifId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            val replyAction = NotificationCompat.Action.Builder(0, "Reply", replyPending)
                .addRemoteInput(remoteInput)
                .build()
            val readPending = PendingIntent.getBroadcast(
                context,
                notifId + 30_000,
                Intent(ACTION_MARK_READ).apply {
                    setPackage(context.packageName)
                    putExtra(EXTRA_THREAD_ID, msg.threadId)
                    putExtra(EXTRA_NOTIFICATION_ID, notifId)
                },
                flags
            )
            builder.addAction(replyAction)
            builder.addAction(0, "Mark read", readPending)
        }

        runCatching { NotificationManagerCompat.from(context).notify(notifId, builder.build()) }
    }

    fun showReminderNotification(context: Context, reminderId: Long, title: String, description: String) {
        if (!SmsRoleHelper.hasNotificationPermission(context)) return
        ensureChannels(context)
        val notifId = (reminderId + 50_000).toInt()
        val openIntent = PendingIntent.getActivity(
            context,
            notifId,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(description)
            .setStyle(NotificationCompat.BigTextStyle().bigText(description))
            .setContentIntent(openIntent)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(notifId, notification) }
    }
}
