package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatItem
import com.example.data.ChatType
import com.example.data.formatChatTimestamp
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalTelegramColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatListRow(
    chat: ChatItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val extras = LocalTelegramColors.current
    val timeText = formatChatTimestamp(chat.lastMessageTime ?: chat.createdAt)
    val rowBg = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    } else {
        Color.Transparent
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { menuExpanded = true },
                )
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("chat_row_${chat.id}"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TelegramAvatar(
                title = chat.title,
                colorHex = chat.avatarColorHex,
                size = 54.dp,
                initials = chat.avatarInitials,
                photoUrl = chat.photoUrl,
                chatType = chat.type,
                showOnlineDot = chat.online && chat.type == ChatType.DIRECT,
            )

            Spacer(modifier = Modifier.width(13.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = chat.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (chat.verified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        VerifiedBadge(size = 16.dp)
                    }
                    if (chat.muted) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = "Muted",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (chat.lastSenderName == "You" && chat.unreadCount == 0L) {
                        Icon(
                            imageVector = Icons.Rounded.DoneAll,
                            contentDescription = "Read",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(16.dp)
                                .padding(end = 3.dp),
                        )
                    }
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = if (chat.unreadCount > 0 && !chat.muted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val previewPrefix = when {
                        chat.type == ChatType.GROUP && chat.lastSenderName.isNotBlank() &&
                            !chat.lastMessageText.startsWith("${chat.lastSenderName}:") ->
                            "${chat.lastSenderName}: "
                        chat.lastSenderName == "You" && chat.type != ChatType.SAVED -> "You: "
                        else -> ""
                    }
                    Text(
                        text = previewPrefix + chat.lastMessageText.ifBlank { chat.subtitle },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (chat.pinned && chat.unreadCount == 0L) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pinned",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        if (chat.unreadCount > 0L) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (chat.muted) extras.mutedBadge else MaterialTheme.colorScheme.primary
                                    )
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (chat.unreadCount > 99) "99+" else chat.unreadCount.toString(),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(start = 83.dp, end = 16.dp),
            thickness = 0.6.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
        ) {
            DropdownMenuItem(
                text = { Text(if (chat.pinned) "Unpin chat" else "Pin to top") },
                leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onTogglePin()
                },
            )
            DropdownMenuItem(
                text = { Text(if (chat.muted) "Unmute notifications" else "Mute notifications") },
                leadingIcon = {
                    Icon(
                        if (chat.muted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                        contentDescription = null,
                    )
                },
                onClick = {
                    menuExpanded = false
                    onToggleMute()
                },
            )
            DropdownMenuItem(
                text = { Text("Delete chat", color = ErrorRed) },
                leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = ErrorRed) },
                onClick = {
                    menuExpanded = false
                    onDelete()
                },
            )
        }
    }
}
