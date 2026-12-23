package com.clearsms.app.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clearsms.app.data.local.prefs.UserPreferencesRepository
import com.clearsms.app.domain.model.BackupProgress
import com.clearsms.app.domain.model.BlockedSender
import com.clearsms.app.domain.model.PassbookSummary
import com.clearsms.app.domain.model.ThemeMode
import com.clearsms.app.domain.model.TransactionRecord
import com.clearsms.app.domain.model.TransactionType
import com.clearsms.app.domain.model.UserPreferences
import com.clearsms.app.domain.repository.SmsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val smsRepository: SmsRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val blockedSenders: StateFlow<List<BlockedSender>> = smsRepository.observeBlockedSenders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val totalMessages: StateFlow<Int> = smsRepository.observeTotalMessageCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val backupProgress: StateFlow<BackupProgress> = smsRepository.observeBackupProgress()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BackupProgress())

    val transactions: StateFlow<List<TransactionRecord>> = smsRepository.observeTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val passbookSummary: StateFlow<PassbookSummary> = transactions.map { list ->
        PassbookSummary(
            totalDebited = list.filter { it.type == TransactionType.DEBIT }.sumOf { it.amount },
            totalCredited = list.filter { it.type == TransactionType.CREDIT || it.type == TransactionType.REFUND }.sumOf { it.amount },
            transactionCount = list.size,
            billDueCount = list.count { it.type == TransactionType.BILL_DUE }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PassbookSummary())

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setAutoCategorize(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoCategorize(enabled) }
    }

    fun setOtpExpiryMinutes(minutes: Int) {
        viewModelScope.launch { preferencesRepository.setOtpExpiryMinutes(minutes) }
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setBiometricLock(enabled) }
    }

    fun setOfflinePassbook(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setOfflinePassbook(enabled) }
    }

    fun setLanguage(langCode: String) {
        viewModelScope.launch { preferencesRepository.setAppLanguage(langCode) }
    }

    fun unblockSender(address: String) {
        viewModelScope.launch { smsRepository.unblockSender(address) }
    }

    fun exportBackup(uri: Uri, passphrase: String?) {
        viewModelScope.launch { smsRepository.exportBackup(uri, passphrase?.takeIf { it.isNotBlank() }) }
    }

    fun importBackup(uri: Uri, passphrase: String?) {
        viewModelScope.launch { smsRepository.importBackup(uri, passphrase?.takeIf { it.isNotBlank() }) }
    }

    fun updateTransactionEstimate(record: TransactionRecord, newAmount: Double, newMerchant: String?) {
        viewModelScope.launch {
            smsRepository.updateTransactionEstimate(record.copy(amount = newAmount, merchant = newMerchant, isUserCorrected = true))
        }
    }

    fun clearAllLocalData() {
        viewModelScope.launch { smsRepository.clearAllLocalData() }
    }
}
