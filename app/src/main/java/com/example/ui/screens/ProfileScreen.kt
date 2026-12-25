package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.ChatItem
import com.example.data.ChatType
import com.example.data.MediaStorageHelper
import com.example.data.ProfilePost
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatChatTimestamp
import com.example.ui.components.FullScreenMediaDialog
import com.example.ui.components.MediaThumbnailBox
import com.example.ui.components.TelegramAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TelegramBlue
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    linkedChannel: ChatItem?,
    postsState: UiState<List<ProfilePost>>,
    isGuestMode: Boolean,
    onUpdateProfilePhoto: (String) -> Unit,
    onUpdateProfile: (displayName: String, username: String, bio: String, phone: String, birthday: String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAccountStatus: () -> Unit,
    onOpenChannel: (ChatItem) -> Unit,
    onCreateChannel: () -> Unit,
    onOpenUploadMedia: () -> Unit,
    onTogglePostArchived: (ProfilePost) -> Unit,
    onDeletePost: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = LocalTelegramColors.current

    var showArchivedTab by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    var selectedPost by remember { mutableStateOf<ProfilePost?>(null) }
    var fullscreenPost by remember { mutableStateOf<ProfilePost?>(null) }
    var isSavingAvatar by remember { mutableStateOf(false) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            isSavingAvatar = true
            scope.launch {
                MediaStorageHelper.savePickedImage(context, uri)
                    .onSuccess { savedUri -> onUpdateProfilePhoto(savedUri) }
                    .onFailure { err -> onNotify(err.localizedMessage ?: "Failed to update profile photo.") }
                isSavingAvatar = false
            }
        }
    }

    val displayName = profile?.displayName?.ifBlank { null }
        ?: if (isGuestMode) "Guest User" else "Telegram User"
    val username = profile?.username.orEmpty()
    val bio = profile?.bio.orEmpty()
    val phone = profile?.phone.orEmpty()
    val birthday = profile?.birthday.orEmpty()

    val pageBg = if (extras.isDark) Color(0xFF0E1621) else Color(0xFFEFF3F6)
    val cardColor = if (extras.isDark) Color(0xFF17212B) else Color.White

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp, bottom = 152.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar with circular QR and More buttons (matching reference screenshot)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = cardColor,
                    shadowElevation = 2.dp,
                ) {
                    IconButton(
                        onClick = { showQrDialog = true },
                        modifier = Modifier.testTag("profile_qr_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCode2,
                            contentDescription = "Profile QR card",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Box {
                    Surface(
                        shape = CircleShape,
                        color = cardColor,
                        shadowElevation = 2.dp,
                    ) {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("profile_menu_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Upload Media") },
                            leadingIcon = { Icon(Icons.Rounded.PhotoCamera, contentDescription = null) },
                            onClick = { menuExpanded = false; onOpenUploadMedia() },
                        )
                        DropdownMenuItem(
                            text = { Text("Edit Info") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = { menuExpanded = false; showEditDialog = true },
                        )
                        DropdownMenuItem(
                            text = { Text("Account Status") },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (profile?.accountDiscontinued == true) Icons.Rounded.GppBad else Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = if (profile?.accountDiscontinued == true) ErrorRed else Color(0xFF2EA043),
                                )
                            },
                            onClick = { menuExpanded = false; onOpenAccountStatus() },
                        )
                        DropdownMenuItem(
                            text = { Text("Settings") },
                            leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                            onClick = { menuExpanded = false; onOpenSettings() },
                        )
                    }
                }
            }

            // Centered Large Profile Avatar
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clickable(enabled = !isSavingAvatar) {
                        avatarPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                    .testTag("profile_avatar_picker"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(106.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                ) {
                    TelegramAvatar(
                        title = displayName,
                        colorHex = if (isGuestMode) 0xFF5C6BC0 else 0xFF2AABEE,
                        size = 106.dp,
                        photoUrl = profile?.photoUrl.orEmpty(),
                    )
                }
                if (isSavingAvatar) {
                    Box(
                        modifier = Modifier
                            .size(106.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = displayName,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "online",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 3 Rounded Action Buttons Row (Set Photo | Edit Info | Settings)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ProfileActionCard(
                    icon = Icons.Rounded.AddAPhoto,
                    label = "Set Photo",
                    cardColor = cardColor,
                    onClick = {
                        avatarPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_set_photo_button"),
                )
                ProfileActionCard(
                    icon = Icons.Rounded.Edit,
                    label = "Edit Info",
                    cardColor = cardColor,
                    onClick = { showEditDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_edit_info_button"),
                )
                ProfileActionCard(
                    icon = Icons.Rounded.Settings,
                    label = "Settings",
                    cardColor = cardColor,
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("profile_settings_button"),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Linked Channel Card
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable {
                        if (linkedChannel != null) onOpenChannel(linkedChannel) else onCreateChannel()
                    }
                    .testTag("profile_channel_card"),
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text(
                        text = "Channel",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = TelegramBlue,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (linkedChannel != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TelegramAvatar(
                                title = linkedChannel.title,
                                colorHex = linkedChannel.avatarColorHex,
                                size = 50.dp,
                                initials = linkedChannel.avatarInitials,
                                photoUrl = linkedChannel.photoUrl,
                                chatType = ChatType.CHANNEL,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = linkedChannel.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    if (linkedChannel.verified) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        VerifiedBadge(size = 15.dp)
                                    }
                                    Spacer(modifier = Modifier.weight(1f))
                                    Icon(
                                        imageVector = Icons.Rounded.DoneAll,
                                        contentDescription = null,
                                        tint = Color(0xFF4DCD5E),
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = formatChatTimestamp(linkedChannel.lastMessageTime ?: linkedChannel.createdAt),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = linkedChannel.lastMessageText.ifBlank { linkedChannel.subtitle },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(TelegramBlue.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = TelegramBlue)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Create a Channel",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Share posts & updates with a custom avatar",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Profile Details Card (Mobile, Username, Birthday, Bio)
            Surface(
                color = cardColor,
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showEditDialog = true }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    ProfileInfoRow(
                        value = phone.ifBlank { "Add mobile number" },
                        label = "Mobile",
                        isPlaceholder = phone.isBlank(),
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    ProfileInfoRow(
                        value = if (username.isNotBlank()) "@$username" else "Set username",
                        label = "Username",
                        isPlaceholder = username.isBlank(),
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    ProfileInfoRow(
                        value = birthday.ifBlank { "Add birthday" },
                        label = "Birthday",
                        isPlaceholder = birthday.isBlank(),
                    )
                    if (bio.isNotBlank()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        ProfileInfoRow(value = bio, label = "Bio", isPlaceholder = false)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Posts | Archived Posts Segmented Pill Toggle
            Surface(
                color = if (extras.isDark) Color(0xFF1A2633) else Color(0xFFE3E9EF),
                shape = CircleShape,
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    SegmentPill(
                        text = "Posts",
                        selected = !showArchivedTab,
                        onClick = { showArchivedTab = false },
                        testTag = "profile_tab_posts",
                    )
                    SegmentPill(
                        text = "Archived Posts",
                        selected = showArchivedTab,
                        onClick = { showArchivedTab = true },
                        testTag = "profile_tab_archived_posts",
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Uploaded Media Grid
            when (postsState) {
                is UiState.Loading -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = TelegramBlue)
                }

                is UiState.Error -> Text(
                    text = postsState.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp),
                )

                is UiState.Success -> {
                    val displayedPosts = postsState.data.filter { it.archived == showArchivedTab }
                    if (displayedPosts.isEmpty()) {
                        Surface(
                            color = cardColor,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = if (showArchivedTab) Icons.Rounded.Archive else Icons.Rounded.PhotoCamera,
                                    contentDescription = null,
                                    tint = TelegramBlue,
                                    modifier = Modifier.size(34.dp),
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = if (showArchivedTab) "No archived posts yet" else "No posts yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (showArchivedTab) {
                                        "Archive any post to keep it tucked away here."
                                    } else {
                                        "Tap \"Add a post\" below to upload media with a title and description."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    } else {
                        // 3-column media grid (safe inside verticalScroll)
                        val rows = displayedPosts.chunked(3)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    rowItems.forEach { post ->
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { selectedPost = post }
                                                .testTag("profile_post_${post.id}"),
                                        ) {
                                            MediaThumbnailBox(
                                                mediaUrl = post.mediaUrl,
                                                mediaType = post.mediaType,
                                                contentDescription = post.title,
                                                playIconSize = 32.dp,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .align(Alignment.BottomCenter)
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                                        )
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 5.dp),
                                            ) {
                                                Text(
                                                    text = post.title,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.SemiBold,
                                                    ),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                    repeat(3 - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Telegram-Blue "Add a post" pill button above floating bottom nav
        Button(
            onClick = onOpenUploadMedia,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = TelegramBlue,
                contentColor = Color.White,
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp)
                .height(50.dp)
                .testTag("profile_add_post_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoCamera,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Add a post",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                ),
            )
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialDisplayName = displayName,
            initialUsername = username,
            initialBio = bio,
            initialPhone = phone,
            initialBirthday = birthday,
            onDismiss = { showEditDialog = false },
            onSave = { name, user, newBio, newPhone, newBirthday ->
                onUpdateProfile(name, user, newBio, newPhone, newBirthday)
                showEditDialog = false
            },
        )
    }

    if (showQrDialog) {
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text(displayName, textAlign = TextAlign.Center) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        color = TelegramBlue.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.size(168.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = "Profile QR graphic",
                                tint = TelegramBlue,
                                modifier = Modifier.size(120.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (username.isNotBlank()) "@$username" else if (isGuestMode) "@guest_preview" else "Telegram Profile",
                        style = MaterialTheme.typography.titleMedium,
                        color = TelegramBlue,
                    )
                    if (bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = bio,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showQrDialog = false }) { Text("Done") }
            },
        )
    }

    // Uploaded Media Post Viewer Dialog
    val viewingPost = selectedPost
    if (viewingPost != null) {
        Dialog(
            onDismissRequest = { selectedPost = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Box(
                        modifier = Modifier.clickable {
                            fullscreenPost = viewingPost
                        }
                    ) {
                        MediaThumbnailBox(
                            mediaUrl = viewingPost.mediaUrl,
                            mediaType = viewingPost.mediaType,
                            contentDescription = viewingPost.title,
                            playIconSize = 52.dp,
                            showVideoLabel = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f),
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp),
                        ) {
                            IconButton(onClick = { selectedPost = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }
                    }
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = viewingPost.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formatChatTimestamp(viewingPost.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (viewingPost.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = viewingPost.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            TextButton(
                                onClick = {
                                    onTogglePostArchived(viewingPost)
                                    selectedPost = null
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = if (viewingPost.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (viewingPost.archived) "Restore" else "Archive")
                            }
                            TextButton(
                                onClick = {
                                    onDeletePost(viewingPost.id)
                                    selectedPost = null
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = ErrorRed,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delete", color = ErrorRed)
                            }
                        }
                    }
                }
            }
        }
    }

    val fsPost = fullscreenPost
    if (fsPost != null) {
        FullScreenMediaDialog(
            mediaUrl = fsPost.mediaUrl,
            mediaType = fsPost.mediaType,
            title = fsPost.title,
            caption = fsPost.description,
            onDismiss = { fullscreenPost = null },
        )
    }
}

@Composable
private fun ProfileActionCard(
    icon: ImageVector,
    label: String,
    cardColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = cardColor,
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ProfileInfoRow(
    value: String,
    label: String,
    isPlaceholder: Boolean,
) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
            color = if (isPlaceholder) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            else MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SegmentPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shape = CircleShape,
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) TelegramBlue else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp),
        )
    }
}
