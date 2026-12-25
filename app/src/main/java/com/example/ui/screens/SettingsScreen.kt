package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserProfile
import com.example.ui.components.GoogleSignInButton
import com.example.ui.components.TelegramAvatar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalTelegramColors

@Composable
fun SettingsScreen(
    profile: UserProfile?,
    isGuestMode: Boolean,
    darkModeEnabled: Boolean,
    notificationsEnabled: Boolean,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onUpdateProfile: (displayName: String, username: String, bio: String, phone: String, birthday: String) -> Unit,
    onOpenSavedMessages: () -> Unit,
    onOpenAccountStatus: () -> Unit,
    onGoogleAuthSuccess: () -> Unit,
    onGoogleAuthError: (String) -> Unit,
    onSignOutOrExitGuest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalTelegramColors.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }

    val displayName = profile?.displayName?.ifBlank { null }
        ?: if (isGuestMode) "Guest User" else "Telegram User"
    val handle = profile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
        ?: if (isGuestMode) "@guest_preview" else "Add a username"
    val bio = profile?.bio?.ifBlank { null }
        ?: if (isGuestMode) "Browsing locally in Guest Mode" else "Synced with Google Cloud"

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
    ) {
        // Profile Header
        Surface(color = extras.headerSurface, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TelegramAvatar(
                        title = displayName,
                        colorHex = if (isGuestMode) 0xFF5C6BC0 else 0xFF2AABEE,
                        size = 68.dp,
                        photoUrl = profile?.photoUrl.orEmpty(),
                        showOnlineDot = true,
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (!profile?.email.isNullOrBlank()) {
                            Text(
                                text = profile?.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isGuestMode) Icons.Rounded.PersonOutline else Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = if (isGuestMode) MaterialTheme.colorScheme.primary else Color(0xFF2EA043),
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isGuestMode) "Guest Mode · Local only" else "Google Account · Synced",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isGuestMode) MaterialTheme.colorScheme.primary else Color(0xFF2EA043),
                            )
                        }
                    }
                }
            }
        }

        // Guest Upgrade Card with live Continue with Google Button
        if (isGuestMode) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Sign in to sync your chats",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Continue with Google to back up your conversations, profile, and settings to the cloud.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    GoogleSignInButton(
                        onAuthSuccess = onGoogleAuthSuccess,
                        onAuthError = onGoogleAuthError,
                        label = stringResource(R.string.continue_with_google),
                        testTag = "settings_google_login_button",
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Account Info Section
        SectionHeader("Account")
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column {
                SettingsRow(
                    icon = Icons.Rounded.Edit,
                    title = "Edit Profile",
                    subtitle = "$handle · $bio",
                    onClick = { showEditDialog = true },
                    testTag = "settings_edit_profile",
                )
                HorizontalDivider(modifier = Modifier.padding(start = 58.dp), thickness = 0.5.dp)
                SettingsRow(
                    icon = Icons.Rounded.Bookmark,
                    title = "Saved Messages",
                    subtitle = if (isGuestMode) "Local notes" else "Synced cloud notes",
                    onClick = onOpenSavedMessages,
                    testTag = "settings_saved_messages",
                )
                HorizontalDivider(modifier = Modifier.padding(start = 58.dp), thickness = 0.5.dp)
                val strikes = profile?.strikeCount ?: 0
                val statusIcon = when (strikes) {
                    0 -> Icons.Rounded.VerifiedUser
                    1, 2 -> Icons.Rounded.WarningAmber
                    else -> Icons.Rounded.GppBad
                }
                val statusText = when (strikes) {
                    0 -> "0/3 · No Copyright Strike"
                    1 -> "1/3 · 1 Copyright Strike"
                    2 -> "2/3 · 2 Copyright Strikes"
                    else -> "3/3 · Telegram account discontinued"
                }
                SettingsRow(
                    icon = statusIcon,
                    title = "Account Status",
                    subtitle = statusText,
                    onClick = onOpenAccountStatus,
                    testTag = "settings_account_status",
                    iconTint = when (strikes) {
                        0 -> Color(0xFF2EA043)
                        1 -> Color(0xFFD99A00)
                        2 -> Color(0xFFEF6C00)
                        else -> ErrorRed
                    },
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Preferences Section
        SectionHeader("Preferences")
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column {
                SettingsSwitchRow(
                    icon = Icons.Rounded.DarkMode,
                    title = "Dark Mode",
                    subtitle = "Switch between day and night theme",
                    checked = darkModeEnabled,
                    onCheckedChange = onToggleDarkMode,
                    testTag = "settings_dark_mode_switch",
                )
                HorizontalDivider(modifier = Modifier.padding(start = 58.dp), thickness = 0.5.dp)
                SettingsSwitchRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Notifications",
                    subtitle = "Alerts for new messages",
                    checked = notificationsEnabled,
                    onCheckedChange = onToggleNotifications,
                    testTag = "settings_notifications_switch",
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Session Section
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showSignOutDialog = true }
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .testTag("settings_sign_out_button"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = ErrorRed,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(18.dp))
                Text(
                    text = if (isGuestMode) stringResource(R.string.exit_guest_mode) else stringResource(R.string.sign_out),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = ErrorRed,
                )
            }
        }

        Spacer(modifier = Modifier.height(110.dp))
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialDisplayName = displayName,
            initialUsername = profile?.username.orEmpty(),
            initialBio = profile?.bio.orEmpty(),
            initialPhone = profile?.phone.orEmpty(),
            initialBirthday = profile?.birthday.orEmpty(),
            onDismiss = { showEditDialog = false },
            onSave = { name, user, newBio, newPhone, newBirthday ->
                onUpdateProfile(name, user, newBio, newPhone, newBirthday)
                showEditDialog = false
            },
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text(if (isGuestMode) "Exit Guest Mode?" else "Sign out of Telegram?") },
            text = {
                Text(
                    if (isGuestMode) {
                        "You will return to the welcome screen where you can sign in with Google or start a new guest session."
                    } else {
                        "Your cloud chats stay safely stored in your Google account for when you sign back in."
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        onSignOutOrExitGuest()
                    }
                ) {
                    Text(if (isGuestMode) "Exit" else "Sign out", color = ErrorRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
    iconTint: Color? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint ?: MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
