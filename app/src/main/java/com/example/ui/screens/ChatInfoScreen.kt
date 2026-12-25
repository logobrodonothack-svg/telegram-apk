package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatItem
import com.example.data.ChatMessage
import com.example.data.ChatType
import com.example.data.MediaStorageHelper
import com.example.data.formatChatTimestamp
import com.example.ui.components.FullScreenMediaDialog
import com.example.ui.components.MediaThumbnailBox
import com.example.ui.components.TelegramAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TelegramBlue
import kotlinx.coroutines.launch

private enum class ChatInfoTab(val label: String) {
    MEDIA("Media"),
    FILES("Files"),
    LINKS("Links"),
}

private val UrlRegex = Regex("""(https?://\S+|t\.me/\S+)""", RegexOption.IGNORE_CASE)

@Composable
fun ChatInfoScreen(
    chat: ChatItem,
    messages: List<ChatMessage>,
    onBack: () -> Unit,
    onToggleMute: () -> Unit,
    onTogglePin: () -> Unit,
    onAddStory: () -> Unit,
    onUpdateDetails: (title: String, subtitle: String, photoUrl: String, inviteLink: String, memberCount: Long, adminCount: Long) -> Unit,
    onDeleteChat: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val extras = LocalTelegramColors.current
    val pageBg = if (extras.isDark) Color(0xFF0E1621) else Color(0xFFEFF3F6)
    val cardColor = if (extras.isDark) Color(0xFF17212B) else Color.White

    var selectedTab by remember { mutableStateOf(ChatInfoTab.MEDIA) }
    var menuExpanded by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var viewingMedia by remember { mutableStateOf<ChatMessage?>(null) }

    val mediaMessages = remember(messages) {
        messages.filter { it.mediaUrl.isNotBlank() }.reversed()
    }
    val extractedLinks = remember(messages, chat.inviteLink, chat.title) {
        val list = linkedSetOf<String>()
        if (chat.type == ChatType.CHANNEL || chat.type == ChatType.GROUP || chat.inviteLink.isNotBlank()) {
            list.add(chat.effectiveInviteLink)
        }
        messages.forEach { msg ->
            UrlRegex.findAll(msg.text).forEach { m ->
                list.add(m.value.trimEnd('.', ',', ')', ';'))
            }
        }
        list.toList()
    }

    val typeSubtitle = when {
        chat.subtitle.isNotBlank() -> chat.subtitle
        chat.type == ChatType.CHANNEL -> "public channel"
        chat.type == ChatType.GROUP -> "group · ${chat.memberCount} members"
        chat.type == ChatType.SAVED -> "private cloud notes"
        chat.online -> "online"
        else -> "direct chat"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top Bar: Floating Back Button & Edit/More Pill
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
                    onClick = onBack,
                    modifier = Modifier.testTag("chat_info_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = cardColor,
                shadowElevation = 2.dp,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier.testTag("chat_info_edit_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit info",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("chat_info_more_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(if (chat.pinned) "Unpin" else "Pin to top") },
                                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                                onClick = { menuExpanded = false; onTogglePin() },
                            )
                            DropdownMenuItem(
                                text = { Text("Copy invite link") },
                                leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    copyToClipboard(context, "Invite Link", chat.effectiveInviteLink)
                                    onNotify("Invite link copied")
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Delete ${chat.type.label.lowercase()}", color = ErrorRed) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ErrorRed)
                                },
                                onClick = { menuExpanded = false; showDeleteConfirm = true },
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Large Centered Avatar
        Box(
            modifier = Modifier
                .size(112.dp)
                .clip(CircleShape)
                .clickable { showEditDialog = true }
                .testTag("chat_info_avatar"),
            contentAlignment = Alignment.Center,
        ) {
            TelegramAvatar(
                title = chat.title,
                colorHex = chat.avatarColorHex,
                size = 108.dp,
                initials = chat.avatarInitials,
                photoUrl = chat.photoUrl,
                chatType = if (chat.photoUrl.isBlank()) chat.type else null,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = chat.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            if (chat.verified) {
                Spacer(modifier = Modifier.width(6.dp))
                VerifiedBadge(size = 19.dp)
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = typeSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(20.dp))

        // 3 Quick Action Cards (matching Telegram Channel Info screenshot)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val isBroadcast = chat.type == ChatType.CHANNEL || chat.type == ChatType.GROUP
            InfoActionCard(
                icon = if (isBroadcast) Icons.Rounded.GraphicEq else Icons.Rounded.Call,
                label = if (isBroadcast) "Live Stream" else "Call",
                cardColor = cardColor,
                onClick = {
                    onNotify(if (isBroadcast) "Starting live stream preview..." else "Calling ${chat.title}...")
                },
                modifier = Modifier.weight(1f).testTag("chat_info_action_stream"),
            )
            InfoActionCard(
                icon = if (chat.muted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                label = if (chat.muted) "Unmute" else "Mute",
                cardColor = cardColor,
                onClick = onToggleMute,
                modifier = Modifier.weight(1f).testTag("chat_info_action_mute"),
            )
            InfoActionCard(
                icon = if (isBroadcast) Icons.Rounded.AddCircleOutline else Icons.Rounded.PushPin,
                label = if (isBroadcast) "Add Story" else if (chat.pinned) "Unpin" else "Pin",
                cardColor = cardColor,
                onClick = { if (isBroadcast) onAddStory() else onTogglePin() },
                modifier = Modifier.weight(1f).testTag("chat_info_action_story"),
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Invite Link Card
        Surface(
            color = cardColor,
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .clickable {
                    copyToClipboard(context, "Invite Link", chat.effectiveInviteLink)
                    onNotify("Invite link copied")
                }
                .testTag("chat_info_invite_link_card"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = chat.effectiveInviteLink,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Invite Link",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = { showQrDialog = true },
                    modifier = Modifier.testTag("chat_info_qr_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = "Show QR code",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Subscribers / Members, Administrators, Channel/Group Settings Card
        Surface(
            color = cardColor,
            shape = RoundedCornerShape(22.dp),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                InfoStatRow(
                    icon = Icons.Rounded.Groups,
                    label = when (chat.type) {
                        ChatType.CHANNEL -> "Subscribers"
                        ChatType.GROUP -> "Members"
                        else -> "Participants"
                    },
                    value = formatCompactCount(chat.memberCount),
                    onClick = { showEditDialog = true },
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 58.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                InfoStatRow(
                    icon = Icons.Rounded.AdminPanelSettings,
                    label = "Administrators",
                    value = formatCompactCount(chat.adminCount),
                    onClick = { showEditDialog = true },
                )
                HorizontalDivider(
                    modifier = Modifier.padding(start = 58.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                InfoStatRow(
                    icon = Icons.Rounded.Tune,
                    label = when (chat.type) {
                        ChatType.CHANNEL -> "Channel Settings"
                        ChatType.GROUP -> "Group Settings"
                        else -> "Chat Settings"
                    },
                    value = "",
                    onClick = { showEditDialog = true },
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Segmented Pill Tabs: Media | Files | Links
        Surface(
            color = if (extras.isDark) Color(0xFF1A2633) else Color(0xFFE3E9EF),
            shape = CircleShape,
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                ChatInfoTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    Surface(
                        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shape = CircleShape,
                        shadowElevation = if (selected) 1.dp else 0.dp,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { selectedTab = tab }
                            .testTag("chat_info_tab_${tab.name.lowercase()}"),
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = if (selected) TelegramBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 9.dp),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Tab Content
        when (selectedTab) {
            ChatInfoTab.MEDIA -> {
                if (mediaMessages.isEmpty()) {
                    InfoEmptyState(
                        icon = Icons.Rounded.PhotoLibrary,
                        title = "No shared media yet",
                        subtitle = "Send a photo or video in this chat to see it appear in this grid.",
                        cardColor = cardColor,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        mediaMessages.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                rowItems.forEach { msg ->
                                    MediaThumbnailBox(
                                        mediaUrl = msg.mediaUrl,
                                        mediaType = msg.mediaType,
                                        contentDescription = msg.text.ifBlank { if (msg.isVideo) "Video" else "Photo" },
                                        playIconSize = 32.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { viewingMedia = msg },
                                    )
                                }
                                repeat(3 - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            ChatInfoTab.FILES -> {
                if (mediaMessages.isEmpty()) {
                    InfoEmptyState(
                        icon = Icons.Rounded.Description,
                        title = "No shared files yet",
                        subtitle = "Attachments sent in this conversation will be listed here.",
                        cardColor = cardColor,
                    )
                } else {
                    Surface(
                        color = cardColor,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            mediaMessages.forEachIndexed { idx, msg ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewingMedia = msg }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(TelegramBlue.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = if (msg.isVideo) Icons.Rounded.Videocam else Icons.Rounded.PhotoLibrary,
                                            contentDescription = null,
                                            tint = TelegramBlue,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = msg.text.ifBlank { if (msg.isVideo) "Video clip" else "Image attachment" },
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${if (msg.isVideo) "VIDEO" else "PHOTO"} · ${msg.senderName} · ${formatChatTimestamp(msg.createdAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (idx < mediaMessages.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 72.dp),
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ChatInfoTab.LINKS -> {
                if (extractedLinks.isEmpty()) {
                    InfoEmptyState(
                        icon = Icons.Rounded.Link,
                        title = "No links shared",
                        subtitle = "Links sent inside messages will show up here automatically.",
                        cardColor = cardColor,
                    )
                } else {
                    Surface(
                        color = cardColor,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            extractedLinks.forEachIndexed { idx, link ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            copyToClipboard(context, "Link", link)
                                            onNotify("Link copied")
                                        }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(TelegramBlue.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Link, contentDescription = null, tint = TelegramBlue)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = link,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = TelegramBlue,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (idx < extractedLinks.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 68.dp),
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val mediaMsg = viewingMedia
    if (mediaMsg != null) {
        FullScreenMediaDialog(
            mediaUrl = mediaMsg.mediaUrl,
            mediaType = mediaMsg.mediaType,
            title = mediaMsg.senderName,
            caption = mediaMsg.text,
            onDismiss = { viewingMedia = null },
        )
    }

    if (showQrDialog) {
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text(chat.title, textAlign = TextAlign.Center) },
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
                                contentDescription = "Invite QR",
                                tint = TelegramBlue,
                                modifier = Modifier.size(120.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = chat.effectiveInviteLink,
                        style = MaterialTheme.typography.titleMedium,
                        color = TelegramBlue,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        copyToClipboard(context, "Invite Link", chat.effectiveInviteLink)
                        onNotify("Invite link copied")
                        showQrDialog = false
                    }
                ) { Text("Copy Link") }
            },
            dismissButton = {
                TextButton(onClick = { showQrDialog = false }) { Text("Close") }
            },
        )
    }

    if (showEditDialog) {
        EditChatDialog(
            chat = chat,
            onDismiss = { showEditDialog = false },
            onSave = { title, sub, photoUrl, invite, members, admins ->
                onUpdateDetails(title, sub, photoUrl, invite, members, admins)
                showEditDialog = false
            },
            onError = onNotify,
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete ${chat.title}?") },
            text = { Text("All messages in this ${chat.type.label.lowercase()} will be permanently removed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteChat()
                    }
                ) { Text("Delete", color = ErrorRed) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun EditChatDialog(
    chat: ChatItem,
    onDismiss: () -> Unit,
    onSave: (title: String, subtitle: String, photoUrl: String, inviteLink: String, memberCount: Long, adminCount: Long) -> Unit,
    onError: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf(chat.title) }
    var subtitle by remember { mutableStateOf(chat.subtitle) }
    var photoUrl by remember { mutableStateOf(chat.photoUrl) }
    var inviteLink by remember { mutableStateOf(chat.effectiveInviteLink) }
    var memberCountText by remember { mutableStateOf(chat.memberCount.toString()) }
    var adminCountText by remember { mutableStateOf(chat.adminCount.toString()) }
    var isSavingPhoto by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            isSavingPhoto = true
            scope.launch {
                MediaStorageHelper.savePickedImage(context, uri)
                    .onSuccess { photoUrl = it }
                    .onFailure { onError(it.localizedMessage ?: "Failed to load image.") }
                isSavingPhoto = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit ${chat.type.label}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clickable(enabled = !isSavingPhoto) {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    TelegramAvatar(
                        title = title.ifBlank { chat.title },
                        colorHex = chat.avatarColorHex,
                        size = 80.dp,
                        photoUrl = photoUrl,
                        chatType = if (photoUrl.isBlank()) chat.type else null,
                    )
                    if (isSavingPhoto) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                    }
                    Surface(
                        shape = CircleShape,
                        color = TelegramBlue,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-2).dp, y = (-2).dp)
                            .size(28.dp)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.AddAPhoto, contentDescription = "Change photo", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { if (it.length <= 120) subtitle = it },
                    label = { Text("Description / Type") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = inviteLink,
                    onValueChange = { if (it.length <= 120) inviteLink = it },
                    label = { Text("Invite Link") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = memberCountText,
                        onValueChange = { memberCountText = it.filter(Char::isDigit).take(7) },
                        label = { Text(if (chat.type == ChatType.CHANNEL) "Subscribers" else "Members") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = adminCountText,
                        onValueChange = { adminCountText = it.filter(Char::isDigit).take(5) },
                        label = { Text("Admins") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = title.trim().isNotEmpty() && !isSavingPhoto,
                onClick = {
                    onSave(
                        title.trim(),
                        subtitle.trim(),
                        photoUrl,
                        inviteLink.trim(),
                        memberCountText.toLongOrNull() ?: chat.memberCount,
                        adminCountText.toLongOrNull() ?: chat.adminCount,
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun InfoActionCard(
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
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(23.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InfoStatRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(24.dp),
        )
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (value.isNotBlank()) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TelegramBlue,
            )
        }
    }
}

@Composable
private fun InfoEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    cardColor: Color,
) {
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
                imageVector = icon,
                contentDescription = null,
                tint = TelegramBlue,
                modifier = Modifier.size(34.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private fun formatCompactCount(count: Long): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f)
    count >= 10_000 -> String.format("%.1fK", count / 1_000f)
    else -> count.toString()
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}
