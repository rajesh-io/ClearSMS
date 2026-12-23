package com.clearsms.app.ui.reminders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clearsms.app.domain.model.Reminder
import com.clearsms.app.domain.model.ReminderRecurrence
import com.clearsms.app.domain.model.ReminderStatus
import com.clearsms.app.ui.components.EmptyStateView
import com.clearsms.app.ui.util.FormattingUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(viewModel: RemindersViewModel) {
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val suggested = reminders.filter { it.status == ReminderStatus.SUGGESTED }
    val active = reminders.filter { it.status == ReminderStatus.CONFIRMED }
    val completed = reminders.filter { it.status == ReminderStatus.COMPLETED }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<Reminder?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Column {
                        Text("Reminders", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Smart suggestions require your confirmation",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = RoundedCornerShape(18.dp),
                elevation = FloatingActionButtonDefaults.elevation(2.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add reminder")
            }
        }
    ) { padding ->
        if (reminders.isEmpty()) {
            EmptyStateView(
                icon = Icons.AutoMirrored.Rounded.EventNote,
                title = "No reminders yet",
                subtitle = "Bill due dates, appointments, and travel bookings detected in SMS appear here as suggestions.",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                action = {
                    Button(onClick = { showAddDialog = true }) { Text("Create Reminder") }
                }
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (suggested.isNotEmpty()) {
                    item {
                        Text(
                            "Suggested from SMS (${suggested.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(suggested, key = { "s_${it.id}" }) { r ->
                        ReminderCard(
                            reminder = r,
                            onConfirm = { viewModel.confirmReminder(r) },
                            onEdit = { editingReminder = r },
                            onDismiss = { viewModel.dismissReminder(r.id) },
                            onComplete = {},
                            onDelete = { viewModel.deleteReminder(r.id) }
                        )
                    }
                }

                if (active.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Upcoming (${active.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    items(active, key = { "a_${it.id}" }) { r ->
                        ReminderCard(
                            reminder = r,
                            onConfirm = {},
                            onEdit = { editingReminder = r },
                            onDismiss = {},
                            onComplete = { viewModel.completeReminder(r.id) },
                            onDelete = { viewModel.deleteReminder(r.id) }
                        )
                    }
                }

                if (completed.isNotEmpty()) {
                    item {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Completed (${completed.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(completed, key = { "c_${it.id}" }) { r ->
                        ReminderCard(
                            reminder = r,
                            onConfirm = {},
                            onEdit = { editingReminder = r },
                            onDismiss = {},
                            onComplete = {},
                            onDelete = { viewModel.deleteReminder(r.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        ReminderEditorDialog(
            titleHeading = "New Reminder",
            initialTitle = "",
            initialDescription = "",
            initialRecurrence = ReminderRecurrence.NONE,
            onDismiss = { showAddDialog = false },
            onSave = { title, desc, hoursFromNow, recurrence ->
                val dueAt = System.currentTimeMillis() + hoursFromNow * 3_600_000L
                viewModel.createCustomReminder(title, desc, dueAt, "Personal", recurrence)
                showAddDialog = false
            }
        )
    }

    editingReminder?.let { existing ->
        ReminderEditorDialog(
            titleHeading = "Edit Reminder",
            initialTitle = existing.title,
            initialDescription = existing.description,
            initialRecurrence = existing.recurrence,
            onDismiss = { editingReminder = null },
            onSave = { title, desc, hoursFromNow, recurrence ->
                val dueAt = if (hoursFromNow > 0) System.currentTimeMillis() + hoursFromNow * 3_600_000L else existing.dueAt
                viewModel.updateReminder(existing, title, desc, dueAt, recurrence)
                editingReminder = null
            }
        )
    }
}

@Composable
private fun ReminderCard(
    reminder: Reminder,
    onConfirm: () -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
    onComplete: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (reminder.status == ReminderStatus.SUGGESTED) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    reminder.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Text(
                        reminder.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(Modifier.height(5.dp))
            Text(
                FormattingUtils.formatDateTime(reminder.dueAt) +
                    if (reminder.recurrence != ReminderRecurrence.NONE) " • ${reminder.recurrence.label}" else "",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (reminder.description.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(reminder.description, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                when (reminder.status) {
                    ReminderStatus.SUGGESTED -> {
                        Button(onClick = onConfirm, shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Rounded.Check, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Confirm")
                        }
                        TextButton(onClick = onEdit) {
                            Icon(Icons.Rounded.Edit, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit")
                        }
                        TextButton(onClick = onDismiss) { Text("Dismiss") }
                    }
                    ReminderStatus.CONFIRMED -> {
                        TextButton(onClick = onComplete) { Text("Mark Done") }
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    else -> {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderEditorDialog(
    titleHeading: String,
    initialTitle: String,
    initialDescription: String,
    initialRecurrence: ReminderRecurrence,
    onDismiss: () -> Unit,
    onSave: (title: String, desc: String, hoursFromNow: Long, recurrence: ReminderRecurrence) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var description by remember { mutableStateOf(initialDescription) }
    var hours by remember { mutableStateOf(if (initialTitle.isEmpty()) 24L else 0L) }
    var recurrence by remember { mutableStateOf(initialRecurrence) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(titleHeading) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Notes (optional)") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Schedule", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2L to "2h", 24L to "Tomorrow", 168L to "1 wk").forEach { (h, label) ->
                        FilterChip(selected = hours == h, onClick = { hours = h }, label = { Text(label) })
                    }
                }
                Text("Repeat", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(ReminderRecurrence.NONE, ReminderRecurrence.WEEKLY, ReminderRecurrence.MONTHLY).forEach { r ->
                        FilterChip(selected = recurrence == r, onClick = { recurrence = r }, label = { Text(r.label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, description, hours, recurrence) },
                enabled = title.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
