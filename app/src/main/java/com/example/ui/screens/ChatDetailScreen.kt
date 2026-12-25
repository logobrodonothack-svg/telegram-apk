package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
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
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ChatItem
import com.example.data.ChatMessage
import com.example.data.ChatType
import com.example.data.MediaStorageHelper
import com.example.data.UiState
import com.example.data.formatMessageTime
import com.example.ui.components.FullScreenMediaDialog
import com.example.ui.components.MediaThumbnailBox
import com.example.ui.components.TelegramAvatar
import com.example.ui.components.VerifiedBadge
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalTelegramColors
import kotlinx.coroutines.launch

private val QuickReactions = listOf("❤️", "👍", "🔥", "😂", "😮", "🙏")
private val QuickEmojis = listOf("😊", "😂", "❤️", "👍", "🔥", "🎉", "🙏", "✨", "🚀", "😎", "👋", "💡")

@Composable
fun ChatDetailScreen(
    chat: ChatItem,
    messagesState: UiState<List<ChatMessage>>,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onSendMessage: (text: String, replyTo: ChatMessage?, mediaUrl: String, mediaType: String) -> Unit,
    onEditMessage: (String, String) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onReactMessage: (String, String) -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onDeleteChat: () -> Unit,
    onOpenChatInfo: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val extras = LocalTelegramColors.current
    val listState = rememberLazyListState()

    var composerText by remember(chat.id) { mutableStateOf("") }
    var replyTarget by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var editTarget by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var showEmojiTray by remember(chat.id) { mutableStateOf(false) }
    var headerMenuExpanded by remember(chat.id) { mutableStateOf(false) }

    // Pending photo/video + caption composer state
    var pendingMediaUrl by remember(chat.id) { mutableStateOf<String?>(null) }
    var pendingMediaType by remember(chat.id) { mutableStateOf("IMAGE") }
    var mediaCaption by remember(chat.id) { mutableStateOf("") }
    var isSavingMedia by remember(chat.id) { mutableStateOf(false) }
    var previewLightboxMessage by remember { mutableStateOf<ChatMessage?>(null) }

    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            isSavingMedia = true
            scope.launch {
                MediaStorageHelper.savePickedMedia(context, uri)
                    .onSuccess { saved ->
                        pendingMediaUrl = saved.mediaUrl
                        pendingMediaType = saved.mediaType
                        mediaCaption = composerText.trim()
                    }
                    .onFailure { err ->
                        onNotify(err.localizedMessage ?: "Failed to attach photo or video.")
                    }
                isSavingMedia = false
            }
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        // Top App Bar
        Surface(
            color = extras.headerSurface,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("chat_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenChatInfo() }
                        .padding(vertical = 4.dp, horizontal = 4.dp)
                        .testTag("chat_header_info_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TelegramAvatar(
                        title = chat.title,
                        colorHex = chat.avatarColorHex,
                        size = 42.dp,
                        initials = chat.avatarInitials,
                        photoUrl = chat.photoUrl,
                        chatType = chat.type,
                        showOnlineDot = chat.online && chat.type == ChatType.DIRECT,
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = chat.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (chat.verified) {
                                Spacer(modifier = Modifier.width(4.dp))
                                VerifiedBadge(size = 15.dp)
                            }
                        }
                        Text(
                            text = when {
                                chat.subtitle.isNotBlank() -> chat.subtitle
                                chat.type == ChatType.CHANNEL -> "public channel"
                                chat.type == ChatType.GROUP -> "${chat.memberCount} members"
                                chat.type == ChatType.SAVED -> "private cloud notes"
                                chat.online -> "online"
                                else -> chat.type.label.lowercase()
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (chat.online && chat.type == ChatType.DIRECT) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Box {
                    IconButton(
                        onClick = { headerMenuExpanded = true },
                        modifier = Modifier.testTag("chat_more_menu_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Chat options",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    DropdownMenu(
                        expanded = headerMenuExpanded,
                        onDismissRequest = { headerMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    when (chat.type) {
                                        ChatType.CHANNEL -> "View Channel"
                                        ChatType.GROUP -> "View Group"
                                        else -> "View Chat Info"
                                    }
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                            onClick = { headerMenuExpanded = false; onOpenChatInfo() },
                        )
                        DropdownMenuItem(
                            text = { Text(if (chat.pinned) "Unpin chat" else "Pin chat") },
                            leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                            onClick = { headerMenuExpanded = false; onTogglePin() },
                        )
                        DropdownMenuItem(
                            text = { Text(if (chat.muted) "Unmute" else "Mute") },
                            leadingIcon = {
                                Icon(
                                    if (chat.muted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                    contentDescription = null,
                                )
                            },
                            onClick = { headerMenuExpanded = false; onToggleMute() },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete chat", color = ErrorRed) },
                            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ErrorRed) },
                            onClick = { headerMenuExpanded = false; onDeleteChat() },
                        )
                    }
                }
            }
        }

        // Message List over Telegram Doodle Wallpaper
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val wallpaperRes = if (extras.isDark) R.drawable.img_wallpaper_dark else R.drawable.img_wallpaper_light
            val previewPainter = if (LocalInspectionMode.current) painterResource(wallpaperRes) else null
            AsyncImage(
                model = wallpaperRes,
                contentDescription = null,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            when (messagesState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }

                is UiState.Error -> Box(
                    Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(
                            text = messagesState.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }

                is UiState.Success -> {
                    if (messages.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(18.dp),
                            ) {
                                Text(
                                    text = "No messages yet — send text, a photo, or a video!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("messages_list"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                MessageBubble(
                                    message = msg,
                                    showSenderName = chat.type == ChatType.GROUP && !msg.outgoing,
                                    onOpenMedia = { previewLightboxMessage = msg },
                                    onReply = {
                                        editTarget = null
                                        replyTarget = msg
                                    },
                                    onEdit = {
                                        replyTarget = null
                                        editTarget = msg
                                        composerText = msg.text
                                    },
                                    onCopy = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Message", msg.text.ifBlank { "Photo" }))
                                        onNotify("Copied to clipboard")
                                    },
                                    onReact = { emoji -> onReactMessage(msg.id, emoji) },
                                    onDelete = { onDeleteMessage(msg.id) },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Composer Area
        Surface(
            color = extras.headerSurface,
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            Column {
                AnimatedVisibility(visible = replyTarget != null || editTarget != null) {
                    val isEdit = editTarget != null
                    val label = if (isEdit) "Editing message" else "Reply to ${replyTarget?.senderName.orEmpty()}"
                    val preview = (editTarget?.text ?: replyTarget?.text)?.ifBlank { "Photo" }.orEmpty()
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (isEdit) Icons.Rounded.Edit else Icons.AutoMirrored.Rounded.Reply,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(30.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = preview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = {
                                    replyTarget = null
                                    if (editTarget != null) {
                                        editTarget = null
                                        composerText = ""
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel")
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }

                AnimatedVisibility(visible = showEmojiTray) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        QuickEmojis.forEach { emoji ->
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { composerText += emoji },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = emoji, fontSize = 22.sp)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    IconButton(
                        onClick = { showEmojiTray = !showEmojiTray },
                        modifier = Modifier.testTag("emoji_toggle_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mood,
                            contentDescription = "Toggle emojis",
                            tint = if (showEmojiTray) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    TextField(
                        value = composerText,
                        onValueChange = { if (it.length <= 4000) composerText = it },
                        placeholder = { Text(stringResource(R.string.message_hint)) },
                        maxLines = 5,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("message_input"),
                    )

                    // Attach photo/video button for captioned media messages
                    if (editTarget == null) {
                        IconButton(
                            onClick = {
                                mediaPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                            enabled = !isSavingMedia,
                            modifier = Modifier.testTag("attach_media_button"),
                        ) {
                            if (isSavingMedia) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = "Attach photo or video with caption",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    val canSend = composerText.trim().isNotEmpty()
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSend) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                            .clickable(enabled = canSend) {
                                val textToSend = composerText.trim()
                                val currentEdit = editTarget
                                if (currentEdit != null) {
                                    onEditMessage(currentEdit.id, textToSend)
                                    editTarget = null
                                } else {
                                    onSendMessage(textToSend, replyTarget, "", "")
                                    replyTarget = null
                                }
                                composerText = ""
                                showEmojiTray = false
                            }
                            .testTag("send_message_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (editTarget != null) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.Send,
                            contentDescription = if (editTarget != null) "Save edit" else "Send message",
                            tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }
        }
    }

    // Photo/Video Caption Composer Dialog
    val mediaToSend = pendingMediaUrl
    if (mediaToSend != null) {
        Dialog(
            onDismissRequest = { pendingMediaUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (pendingMediaType == "VIDEO") "Send Video" else "Send Photo",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { pendingMediaUrl = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    MediaThumbnailBox(
                        mediaUrl = mediaToSend,
                        mediaType = pendingMediaType,
                        contentDescription = "Selected media preview",
                        playIconSize = 48.dp,
                        showVideoLabel = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(16.dp)),
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = mediaCaption,
                        onValueChange = { if (it.length <= 4000) mediaCaption = it },
                        label = { Text("Add a caption...") },
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("media_caption_input"),
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            onSendMessage(mediaCaption.trim(), replyTarget, mediaToSend, pendingMediaType)
                            pendingMediaUrl = null
                            mediaCaption = ""
                            composerText = ""
                            replyTarget = null
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("send_media_caption_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send")
                    }
                }
            }
        }
    }

    // Full-screen Photo/Video Viewer Lightbox
    val lightboxMsg = previewLightboxMessage
    if (lightboxMsg != null && lightboxMsg.mediaUrl.isNotBlank()) {
        FullScreenMediaDialog(
            mediaUrl = lightboxMsg.mediaUrl,
            mediaType = lightboxMsg.mediaType,
            title = lightboxMsg.senderName,
            caption = lightboxMsg.text,
            onDismiss = { previewLightboxMessage = null },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubble(
    message: ChatMessage,
    showSenderName: Boolean,
    onOpenMedia: () -> Unit,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onReact: (String) -> Unit,
    onDelete: () -> Unit,
) {
    val extras = LocalTelegramColors.current
    var menuOpen by remember { mutableStateOf(false) }

    val hasMedia = message.mediaUrl.isNotBlank()
    val bubbleColor = if (message.outgoing) extras.outgoingBubble else extras.incomingBubble
    val metaColor = if (message.outgoing) extras.outgoingMeta else extras.incomingMeta
    val bubbleShape = if (message.outgoing) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 5.dp)
    } else {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 5.dp, bottomEnd = 18.dp)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.outgoing) Arrangement.End else Arrangement.Start,
    ) {
        Box {
            Surface(
                color = bubbleColor,
                shape = bubbleShape,
                tonalElevation = 1.dp,
                shadowElevation = 0.8.dp,
                modifier = Modifier
                    .widthIn(min = if (hasMedia) 210.dp else 84.dp, max = 300.dp)
                    .clip(bubbleShape)
                    .combinedClickable(
                        onClick = { if (hasMedia) onOpenMedia() else menuOpen = true },
                        onLongClick = { menuOpen = true },
                    ),
            ) {
                Column(
                    modifier = Modifier.padding(if (hasMedia) 5.dp else 0.dp),
                ) {
                    if (showSenderName && message.senderName.isNotBlank()) {
                        Text(
                            text = message.senderName,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 2.dp),
                        )
                    }

                    if (message.replyToText.isNotBlank()) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.11f))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(24.dp)
                                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = message.replyToSender.ifBlank { "Reply" },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = message.replyToText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (hasMedia) {
                        MediaThumbnailBox(
                            mediaUrl = message.mediaUrl,
                            mediaType = message.mediaType,
                            contentDescription = message.text.ifBlank { if (message.isVideo) "Video attachment" else "Photo attachment" },
                            playIconSize = 46.dp,
                            showVideoLabel = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(14.dp)),
                        )
                    }

                    Column(
                        modifier = Modifier.padding(
                            start = if (hasMedia) 7.dp else 12.dp,
                            end = if (hasMedia) 7.dp else 12.dp,
                            top = if (hasMedia && message.text.isNotBlank()) 6.dp else if (hasMedia) 4.dp else 7.dp,
                            bottom = if (hasMedia) 3.dp else 7.dp,
                        ),
                    ) {
                        if (message.text.isNotBlank()) {
                            Text(
                                text = message.text,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                        }

                        Row(
                            modifier = Modifier.align(Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (message.reaction.isNotBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    shape = CircleShape,
                                ) {
                                    Text(
                                        text = message.reaction,
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            Text(
                                text = formatMessageTime(message.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = metaColor,
                            )
                            if (message.outgoing) {
                                Icon(
                                    imageVector = Icons.Rounded.DoneAll,
                                    contentDescription = if (message.read) "Read" else "Sent",
                                    tint = metaColor,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    QuickReactions.forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (message.reaction == emoji) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    menuOpen = false
                                    onReact(emoji)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(emoji, fontSize = 18.sp)
                        }
                    }
                }
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Reply") },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null) },
                    onClick = { menuOpen = false; onReply() },
                )
                DropdownMenuItem(
                    text = { Text("Copy") },
                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                    onClick = { menuOpen = false; onCopy() },
                )
                if (message.outgoing && message.text.isNotBlank()) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                        onClick = { menuOpen = false; onEdit() },
                    )
                }
                DropdownMenuItem(
                    text = { Text("Delete", color = ErrorRed) },
                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ErrorRed) },
                    onClick = { menuOpen = false; onDelete() },
                )
            }
        }
    }
}
