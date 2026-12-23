package com.clearsms.app.ui.inbox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clearsms.app.data.local.prefs.UserPreferencesRepository
import com.clearsms.app.domain.model.Conversation
import com.clearsms.app.domain.model.SmsCategory
import com.clearsms.app.domain.model.SmsMessage
import com.clearsms.app.domain.repository.SmsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class InboxViewModel @Inject constructor(
    private val smsRepository: SmsRepository,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow<SmsCategory?>(null)
    val selectedCategory: StateFlow<SmsCategory?> = _selectedCategory.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    val conversations: StateFlow<List<Conversation>> = _selectedCategory
        .flatMapLatest { category -> smsRepository.observeConversations(category) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val otpMessages: StateFlow<List<SmsMessage>> = smsRepository.observeOtpMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val spamMessages: StateFlow<List<SmsMessage>> = smsRepository.observeSpamMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val starredMessages: StateFlow<List<SmsMessage>> = smsRepository.observeStarredMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val archivedConversations: StateFlow<List<Conversation>> = smsRepository.observeArchivedConversations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val totalUnread: StateFlow<Int> = smsRepository.observeTotalUnread()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val otpCount: StateFlow<Int> = smsRepository.observeOtpCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val spamCount: StateFlow<Int> = smsRepository.observeSpamCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun selectCategory(category: SmsCategory?) {
        _selectedCategory.value = category
    }

    fun syncDeviceSms() {
        viewModelScope.launch {
            _isSyncing.value = true
            val count = smsRepository.syncFromDeviceSms()
            _isSyncing.value = false
            _statusMessage.value = if (count > 0) "Synced $count new SMS" else "Inbox is up to date"
        }
    }

    fun loadDemoSamples() {
        viewModelScope.launch {
            _isSyncing.value = true
            val count = smsRepository.seedSyntheticDemoMessages()
            _isSyncing.value = false
            _statusMessage.value = "Loaded $count synthetic sample messages"
        }
    }

    fun completeOnboarding(loadDemo: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
            if (loadDemo) {
                smsRepository.seedSyntheticDemoMessages()
            } else {
                smsRepository.syncFromDeviceSms()
            }
        }
    }

    fun archiveThread(threadId: Long, archived: Boolean) {
        viewModelScope.launch { smsRepository.archiveThread(threadId, archived) }
    }

    fun deleteThread(threadId: Long) {
        viewModelScope.launch { smsRepository.deleteThread(threadId) }
    }

    fun markThreadRead(threadId: Long) {
        viewModelScope.launch { smsRepository.markThreadRead(threadId) }
    }

    fun blockSender(address: String) {
        viewModelScope.launch { smsRepository.blockSender(address) }
    }

    fun unblockSender(address: String) {
        viewModelScope.launch { smsRepository.unblockSender(address) }
    }

    fun restoreFromSpam(messageId: Long, address: String) {
        viewModelScope.launch { smsRepository.markMessageAsSpam(messageId, address, false) }
    }

    fun sendNewMessage(address: String, body: String) {
        viewModelScope.launch {
            val result = smsRepository.sendSms(address, body, null)
            _statusMessage.value = result.fold(
                onSuccess = { "Message sent" },
                onFailure = { it.message ?: "Failed to send message" }
            )
        }
    }

    fun toggleStar(messageId: Long, starred: Boolean) {
        viewModelScope.launch { smsRepository.toggleStar(messageId, starred) }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }
}
