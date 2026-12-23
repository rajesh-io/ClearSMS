package com.clearsms.app.ui.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.clearsms.app.domain.model.UserPreferences
import com.clearsms.app.ui.conversation.ConversationScreen
import com.clearsms.app.ui.conversation.ConversationViewModel
import com.clearsms.app.ui.inbox.InboxScreen
import com.clearsms.app.ui.inbox.InboxViewModel
import com.clearsms.app.ui.onboarding.OnboardingScreen
import com.clearsms.app.ui.otp.OtpInboxScreen
import com.clearsms.app.ui.reminders.RemindersScreen
import com.clearsms.app.ui.reminders.RemindersViewModel
import com.clearsms.app.ui.search.SearchScreen
import com.clearsms.app.ui.search.SearchViewModel
import com.clearsms.app.ui.settings.BackupRestoreScreen
import com.clearsms.app.ui.settings.OfflinePassbookScreen
import com.clearsms.app.ui.settings.PrivacyDashboardScreen
import com.clearsms.app.ui.settings.SettingsScreen
import com.clearsms.app.ui.settings.SettingsViewModel
import com.clearsms.app.ui.spam.ArchivedScreen
import com.clearsms.app.ui.spam.SpamScreen
import com.clearsms.app.ui.spam.StarredScreen
import com.clearsms.app.ui.travel.TravelScreen
import com.clearsms.app.ui.travel.TravelViewModel

@Composable
fun ClearSmsNavHost(prefs: UserPreferences) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val topLevelRoutes = TopLevelDestination.entries.map { it.route }.toSet()
    val showBottomBar = currentDestination?.route in topLevelRoutes

    val startDestination = if (prefs.onboardingCompleted) Routes.INBOX else Routes.ONBOARDING

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 0.dp
                ) {
                    TopLevelDestination.entries.forEach { dest ->
                        val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() },
            modifier = if (showBottomBar) Modifier.padding(bottom = innerPadding.calculateBottomPadding()) else Modifier
        ) {
            composable(Routes.ONBOARDING) {
                val vm: InboxViewModel = hiltViewModel()
                OnboardingScreen(
                    onComplete = { loadDemo ->
                        vm.completeOnboarding(loadDemo)
                        navController.navigate(Routes.INBOX) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.INBOX) {
                val vm: InboxViewModel = hiltViewModel()
                InboxScreen(
                    viewModel = vm,
                    onOpenConversation = { conv ->
                        navController.navigate(Routes.conversation(conv.threadId, conv.address, conv.displayName))
                    },
                    onOpenSearch = {
                        navController.navigate(Routes.SEARCH) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenOtpVault = { navController.navigate(Routes.OTP_VAULT) },
                    onOpenSpam = { navController.navigate(Routes.SPAM_FOLDER) },
                    onOpenStarred = { navController.navigate(Routes.STARRED) },
                    onOpenArchived = { navController.navigate(Routes.ARCHIVED) }
                )
            }

            composable(
                route = Routes.CONVERSATION,
                arguments = listOf(
                    navArgument("threadId") { type = NavType.LongType },
                    navArgument("address") { type = NavType.StringType },
                    navArgument("displayName") { type = NavType.StringType }
                )
            ) { entry ->
                val vm: ConversationViewModel = hiltViewModel()
                val threadId = entry.arguments?.getLong("threadId") ?: 0L
                val address = Routes.decodeParam(entry.arguments?.getString("address"))
                val displayName = Routes.decodeParam(entry.arguments?.getString("displayName"))
                ConversationScreen(
                    threadId = threadId,
                    address = address,
                    displayName = displayName,
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.OTP_VAULT) {
                val vm: InboxViewModel = hiltViewModel()
                OtpInboxScreen(
                    viewModel = vm,
                    otpExpiryMinutes = prefs.otpExpiryMinutes,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.SPAM_FOLDER) {
                val vm: InboxViewModel = hiltViewModel()
                SpamScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Routes.STARRED) {
                val vm: InboxViewModel = hiltViewModel()
                StarredScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Routes.ARCHIVED) {
                val vm: InboxViewModel = hiltViewModel()
                ArchivedScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Routes.REMINDERS) {
                val vm: RemindersViewModel = hiltViewModel()
                RemindersScreen(viewModel = vm)
            }

            composable(Routes.TRAVEL) {
                val vm: TravelViewModel = hiltViewModel()
                TravelScreen(viewModel = vm)
            }

            composable(Routes.SEARCH) {
                val vm: SearchViewModel = hiltViewModel()
                SearchScreen(
                    viewModel = vm,
                    onOpenMessage = { msg ->
                        navController.navigate(Routes.conversation(msg.threadId, msg.address, msg.senderHeader))
                    }
                )
            }

            composable(Routes.SETTINGS) {
                val vm: SettingsViewModel = hiltViewModel()
                SettingsScreen(
                    viewModel = vm,
                    onOpenPrivacyDashboard = { navController.navigate(Routes.PRIVACY_DASHBOARD) },
                    onOpenBackupRestore = { navController.navigate(Routes.BACKUP_RESTORE) },
                    onOpenOfflinePassbook = { navController.navigate(Routes.OFFLINE_PASSBOOK) }
                )
            }

            composable(Routes.PRIVACY_DASHBOARD) {
                val vm: SettingsViewModel = hiltViewModel()
                PrivacyDashboardScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Routes.BACKUP_RESTORE) {
                val vm: SettingsViewModel = hiltViewModel()
                BackupRestoreScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }

            composable(Routes.OFFLINE_PASSBOOK) {
                val vm: SettingsViewModel = hiltViewModel()
                OfflinePassbookScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }
        }
    }
}
