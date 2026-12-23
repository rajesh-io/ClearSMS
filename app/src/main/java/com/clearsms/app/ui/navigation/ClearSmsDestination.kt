package com.clearsms.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.EventNote
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import java.net.URLDecoder
import java.net.URLEncoder

enum class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    INBOX("inbox", "Inbox", Icons.Filled.Inbox, Icons.Outlined.Inbox),
    REMINDERS("reminders", "Reminders", Icons.AutoMirrored.Filled.EventNote, Icons.AutoMirrored.Outlined.EventNote),
    TRAVEL("travel", "Travel", Icons.Filled.FlightTakeoff, Icons.Outlined.FlightTakeoff),
    SEARCH("search", "Search", Icons.Filled.Search, Icons.Outlined.Search),
    SETTINGS("settings", "Settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

object Routes {
    const val ONBOARDING = "onboarding"
    const val INBOX = "inbox"
    const val REMINDERS = "reminders"
    const val TRAVEL = "travel"
    const val SEARCH = "search"
    const val SETTINGS = "settings"
    const val CONVERSATION = "conversation/{threadId}/{address}/{displayName}"
    const val OTP_VAULT = "otp_vault"
    const val SPAM_FOLDER = "spam_folder"
    const val STARRED = "starred"
    const val ARCHIVED = "archived"
    const val PRIVACY_DASHBOARD = "privacy_dashboard"
    const val BACKUP_RESTORE = "backup_restore"
    const val OFFLINE_PASSBOOK = "offline_passbook"

    fun conversation(threadId: Long, address: String, displayName: String): String {
        val encAddr = URLEncoder.encode(address.ifBlank { "Unknown" }, "UTF-8")
        val encName = URLEncoder.encode(displayName.ifBlank { address.ifBlank { "Unknown" } }, "UTF-8")
        return "conversation/$threadId/$encAddr/$encName"
    }

    fun decodeParam(value: String?): String =
        runCatching { URLDecoder.decode(value.orEmpty(), "UTF-8") }.getOrDefault(value.orEmpty())
}
