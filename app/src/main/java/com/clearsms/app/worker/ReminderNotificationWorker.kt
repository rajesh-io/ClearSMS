package com.clearsms.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.clearsms.app.ui.util.NotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

@HiltWorker
class ReminderNotificationWorker @AssistedInject constructor(
    @Assisted private val appContext: Context,
    @Assisted params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getLong(KEY_REMINDER_ID, 0L)
        val title = inputData.getString(KEY_TITLE) ?: "ClearSMS Reminder"
        val description = inputData.getString(KEY_DESCRIPTION).orEmpty()
        NotificationHelper.showReminderNotification(appContext, id, title, description)
        return Result.success()
    }

    companion object {
        const val KEY_REMINDER_ID = "reminder_id"
        const val KEY_TITLE = "title"
        const val KEY_DESCRIPTION = "description"

        fun schedule(context: Context, reminderId: Long, title: String, description: String, triggerAtMillis: Long) {
            val delay = (triggerAtMillis - System.currentTimeMillis()).coerceAtLeast(1_000L)
            val data = Data.Builder()
                .putLong(KEY_REMINDER_ID, reminderId)
                .putString(KEY_TITLE, title)
                .putString(KEY_DESCRIPTION, description)
                .build()
            val request = OneTimeWorkRequestBuilder<ReminderNotificationWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .addTag("reminder_$reminderId")
                .build()
            WorkManager.getInstance(context).enqueue(request)
        }
    }
}
