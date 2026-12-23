package com.clearsms.app.ui.travel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clearsms.app.domain.model.TravelBooking
import com.clearsms.app.domain.repository.SmsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class TravelViewModel @Inject constructor(
    smsRepository: SmsRepository
) : ViewModel() {
    val bookings: StateFlow<List<TravelBooking>> = smsRepository.observeTravelBookings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
