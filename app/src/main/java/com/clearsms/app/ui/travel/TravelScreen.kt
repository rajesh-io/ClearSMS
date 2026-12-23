package com.clearsms.app.ui.travel

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clearsms.app.domain.model.BookingType
import com.clearsms.app.domain.model.TravelBooking
import com.clearsms.app.ui.components.EmptyStateView
import com.clearsms.app.ui.util.FormattingUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelScreen(viewModel: TravelViewModel) {
    val context = LocalContext.current
    val bookings by viewModel.bookings.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Travel & Bookings", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            "Parsed locally • No live status fetched offline",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        }
    ) { padding ->
        if (bookings.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.FlightTakeoff,
                title = "No bookings detected",
                subtitle = "Indian Railways PNRs, flight itineraries, bus tickets, hotels, movies, and deliveries will organize here.",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(bookings, key = { it.id }) { booking ->
                    TravelBookingCard(
                        booking = booking,
                        onCopyRef = {
                            val cm = context.getSystemService(ClipboardManager::class.java)
                            cm?.setPrimaryClip(ClipData.newPlainText("Ref", booking.referenceNumber))
                            Toast.makeText(context, "Reference copied", Toast.LENGTH_SHORT).show()
                        },
                        onAddCalendar = {
                            val intent = Intent(Intent.ACTION_INSERT).apply {
                                data = CalendarContract.Events.CONTENT_URI
                                putExtra(CalendarContract.Events.TITLE, booking.title)
                                putExtra(CalendarContract.Events.DESCRIPTION, booking.rawSnippet)
                                booking.travelDate?.let { putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, it) }
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        onOpenWebsite = { url ->
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TravelBookingCard(
    booking: TravelBooking,
    onCopyRef: () -> Unit,
    onAddCalendar: () -> Unit,
    onOpenWebsite: (String) -> Unit
) {
    val icon: ImageVector = when (booking.type) {
        BookingType.TRAIN -> Icons.Rounded.Train
        BookingType.FLIGHT -> Icons.Rounded.FlightTakeoff
        BookingType.BUS -> Icons.Rounded.DirectionsBus
        BookingType.HOTEL -> Icons.Rounded.Hotel
        BookingType.MOVIE -> Icons.Rounded.Movie
        BookingType.DELIVERY -> Icons.Rounded.LocalShipping
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(booking.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(booking.provider, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Ref: ${booking.referenceNumber}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                )
                booking.travelDate?.let {
                    Text(
                        FormattingUtils.formatDate(it),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                booking.rawSnippet,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onCopyRef) {
                    Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy Ref")
                }
                TextButton(onClick = onAddCalendar) {
                    Icon(Icons.Rounded.CalendarToday, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Calendar")
                }
                booking.officialUrl?.let { url ->
                    TextButton(onClick = { onOpenWebsite(url) }) {
                        Icon(Icons.Rounded.OpenInBrowser, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Official Site")
                    }
                }
            }
        }
    }
}
