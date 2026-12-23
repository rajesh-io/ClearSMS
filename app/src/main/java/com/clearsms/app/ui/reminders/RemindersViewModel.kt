package com.clearsms.app.ui.reminders

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clearsms.app.domain.model.Reminder
import com.clearsms.app.domain.model.ReminderRecurrence
import com.clearsms.app.domain.model.ReminderStatus
import com.clearsms.app.domain.repository.SmsRepository
import com.clearsms.app.worker.ReminderNotificationWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RemindersViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val smsRepository: SmsRepository
) : ViewModel() {

    val reminders: StateFlow<List<Reminder>> = smsRepository.observeReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun confirmReminder(reminder: Reminder) {
        viewModelScope.launch {
            smsRepository.updateReminderStatus(reminder.id, ReminderStatus.CONFIRMED)
            ReminderNotificationWorker.schedule(
                context, reminder.id, reminder.title, reminder.description, reminder.dueAt
            )
        }
    }

    fun updateReminder(
        existing: Reminder,
        title: String,
        description: String,
        dueAt: Long,
        recurrence: ReminderRecurrence
    ) {
        viewModelScope.launch {
            val updated = existing.copy(
                title = title,
                description = description,
                dueAt = dueAt,
                recurrence = recurrence
            )
            smsRepository.updateReminder(updated)
            if (updated.status == ReminderStatus.CONFIRMED) {
                ReminderNotificationWorker.schedule(
                    context, updated.id, updated.title, updated.description, updated.dueAt
                )
            }
        }
    }

    fun dismissReminder(id: Long) {
        viewModelScope.launch { smsRepository.updateReminderStatus(id, ReminderStatus.DISMISSED) }
    }

    fun completeReminder(id: Long) {
        viewModelScope.launch { smsRepository.updateReminderStatus(id, ReminderStatus.COMPLETED) }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch { smsRepository.deleteReminder(id) }
    }

    fun createCustomReminder(
        title: String,
        description: String,
        dueAt: Long,
        category: String,
        recurrence: ReminderRecurrence
    ) {
        viewModelScope.launch {
            val id = smsRepository.saveReminder(
                title = title,
                description = description,
                dueAt = dueAt,
                category = category,
                recurrence = recurrence,
                status = ReminderStatus.CONFIRMED
            )
            if (id > 0) {
                ReminderNotificationWorker.schedule(context, id, title, description, dueAt)
            }
        }
    }
}
