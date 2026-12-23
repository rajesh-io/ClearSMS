package com.clearsms.app.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clearsms.app.domain.model.SearchFilter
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
class SearchViewModel @Inject constructor(
    private val smsRepository: SmsRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(SearchFilter())
    val filter: StateFlow<SearchFilter> = _filter.asStateFlow()

    val results: StateFlow<List<SmsMessage>> = _filter
        .flatMapLatest { smsRepository.searchMessages(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentSearches: StateFlow<List<String>> = smsRepository.observeRecentSearches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun updateQuery(query: String) {
        _filter.value = _filter.value.copy(query = query)
    }

    fun selectCategory(category: SmsCategory?) {
        _filter.value = _filter.value.copy(category = category)
    }

    fun toggleOtpOnly() {
        _filter.value = _filter.value.copy(otpOnly = !_filter.value.otpOnly)
    }

    fun commitSearch(query: String) {
        _filter.value = _filter.value.copy(query = query)
        viewModelScope.launch { smsRepository.recordSearch(query) }
    }

    fun clearHistory() {
        viewModelScope.launch { smsRepository.clearSearchHistory() }
    }
}
