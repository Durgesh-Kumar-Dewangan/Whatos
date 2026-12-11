package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.ui.graphics.vector.ImageVector

sealed class AppRoute(val route: String, val title: String) {
    data object Home : AppRoute("home", "Home")
    data object Groups : AppRoute("groups", "Groups")
    data object Inbox : AppRoute("inbox", "Notifications")
    data object AskAi : AppRoute("ask_ai", "Ask Your WhatsApp")
    data object Tasks : AppRoute("tasks", "Tasks & Reminders")
    data object Files : AppRoute("files", "Files & Links")
    data object Digest : AppRoute("digest", "Daily Summary")
    data object Voice : AppRoute("voice", "Voice Assistant")
    data object Providers : AppRoute("providers", "AI Providers")
    data object Settings : AppRoute("settings", "Settings")
    data object ThemeStudio : AppRoute("theme_studio", "Theme & Appearance")
    data object SetupWizard : AppRoute("setup_wizard", "Notification Setup")
}

data class BottomNavItem(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

val PrimaryBottomNavItems = listOf(
    BottomNavItem(AppRoute.Home, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    BottomNavItem(AppRoute.Groups, "Chats", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_chats"),
    BottomNavItem(AppRoute.Tasks, "Tasks", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle, "nav_tasks"),
    BottomNavItem(AppRoute.Files, "Files", Icons.Filled.Folder, Icons.Outlined.Folder, "nav_files"),
    BottomNavItem(AppRoute.Settings, "More", Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz, "nav_more")
)
