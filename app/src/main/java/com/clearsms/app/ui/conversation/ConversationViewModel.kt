package com.clearsms.app.ui.conversation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clearsms.app.domain.model.SmsCategory
import com.clearsms.app.domain.model.SmsMessage
import com.clearsms.app.domain.repository.SmsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ConversationViewModel @Inject constructor(
    private val smsRepository: SmsRepository
) : ViewModel() {

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun observeMessages(threadId: Long): Flow<List<SmsMessage>> =
        smsRepository.observeMessages(threadId)

    fun markRead(threadId: Long) {
        viewModelScope.launch { smsRepository.markThreadRead(threadId) }
    }

    fun sendReply(address: String, body: String, threadId: Long) {
        viewModelScope.launch {
            val result = smsRepository.sendSms(address, body, threadId)
            _feedback.value = result.fold(
                onSuccess = { "Sent" },
                onFailure = { it.message ?: "Unable to send SMS" }
            )
        }
    }

    fun toggleStar(message: SmsMessage) {
        viewModelScope.launch { smsRepository.toggleStar(message.id, !message.isStarred) }
    }

    fun deleteMessage(message: SmsMessage) {
        viewModelScope.launch {
            smsRepository.deleteMessage(message.id, message.threadId)
            _feedback.value = "Message deleted"
        }
    }

    fun recategorize(message: SmsMessage, category: SmsCategory, applyToSender: Boolean) {
        viewModelScope.launch {
            smsRepository.moveMessageCategory(message.id, message.address, category, applyToSender)
            _feedback.value = if (applyToSender) {
                "Learned: future messages from ${message.senderHeader} → ${category.displayName}"
            } else {
                "Moved to ${category.displayName}"
            }
        }
    }

    fun markSpam(message: SmsMessage) {
        viewModelScope.launch {
            smsRepository.markMessageAsSpam(message.id, message.address, true)
            _feedback.value = "Moved to Spam"
        }
    }

    fun blockSender(address: String) {
        viewModelScope.launch {
            smsRepository.blockSender(address)
            _feedback.value = "Sender blocked"
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }
}
