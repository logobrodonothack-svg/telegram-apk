package com.example.data

import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

interface ChatDataSource {
    val isGuestMode: Boolean
    val currentUserId: String

    fun observeProfile(): Flow<UserProfile?>
    fun observeChats(): Flow<List<ChatItem>>
    fun observeMessages(chatId: String): Flow<List<ChatMessage>>
    fun observePosts(): Flow<List<ProfilePost>>

    suspend fun ensureStarterData(
        defaultDisplayName: String,
        defaultEmail: String,
        defaultPhotoUrl: String,
        defaultDarkMode: Boolean,
    ): Result<Unit>

    suspend fun sendMessage(
        chatId: String,
        text: String,
        senderName: String,
        replyTo: ChatMessage? = null,
        mediaUrl: String = "",
        mediaType: String = "",
    ): Result<Unit>

    suspend fun editMessage(
        chatId: String,
        messageId: String,
        newText: String,
    ): Result<Unit>

    suspend fun deleteMessage(
        chatId: String,
        messageId: String,
    ): Result<Unit>

    suspend fun setReaction(
        chatId: String,
        messageId: String,
        reaction: String,
    ): Result<Unit>

    suspend fun createChat(
        title: String,
        subtitle: String,
        chatType: ChatType,
        avatarColorHex: Long,
        photoUrl: String = "",
        initialMessage: String = "",
        senderName: String = "You",
    ): Result<String>

    suspend fun updateChatDetails(
        chatId: String,
        title: String,
        subtitle: String,
        photoUrl: String,
        inviteLink: String,
        memberCount: Long,
        adminCount: Long,
    ): Result<Unit>

    suspend fun togglePin(chatId: String, pinned: Boolean): Result<Unit>
    suspend fun toggleMute(chatId: String, muted: Boolean): Result<Unit>
    suspend fun markChatRead(chatId: String): Result<Unit>
    suspend fun deleteChat(chatId: String): Result<Unit>

    suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        phone: String = "",
        birthday: String = "",
    ): Result<Unit>

    suspend fun updateProfilePhoto(photoUrl: String): Result<Unit>
    suspend fun updateCopyrightStrikes(strikes: Int): Result<Unit>

    suspend fun createPost(
        title: String,
        description: String,
        mediaUrl: String,
        mediaType: String = "IMAGE",
        archived: Boolean = false,
    ): Result<String>

    suspend fun togglePostArchived(postId: String, archived: Boolean): Result<Unit>
    suspend fun deletePost(postId: String): Result<Unit>

    suspend fun updateThemePreference(darkModeEnabled: Boolean): Result<Unit>
    suspend fun updateNotificationPreference(enabled: Boolean): Result<Unit>
}

fun buildInitials(title: String): String {
    val parts = title.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        parts.isEmpty() -> "T"
        parts.size == 1 -> parts[0].take(2).uppercase(Locale.getDefault())
        else -> (parts[0].take(1) + parts[1].take(1)).uppercase(Locale.getDefault())
    }
}

fun buildInviteSlug(title: String): String {
    val slug = title.lowercase(Locale.getDefault())
        .replace(Regex("[^a-z0-9]"), "")
        .ifBlank { "telegram" }
        .take(24)
    return "t.me/$slug"
}

fun formatChatTimestamp(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return ""
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { time = date }
    return when {
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) ->
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR) < 7 ->
            SimpleDateFormat("EEE", Locale.getDefault()).format(date)
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(date)
    }
}

fun formatMessageTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: return ""
    return SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
}

fun defaultDirectoryContacts(): List<ContactEntry> = listOf(
    ContactEntry(
        id = "contact_alex",
        name = "Alex Rivera",
        handle = "@alex_rivera",
        status = "online",
        avatarColorHex = 0xFF5C6BC0,
        online = true,
    ),
    ContactEntry(
        id = "contact_maya",
        name = "Maya Lin",
        handle = "@mayalin_ux",
        status = "online",
        avatarColorHex = 0xFF26A69A,
        online = true,
    ),
    ContactEntry(
        id = "contact_jordan",
        name = "Jordan Park",
        handle = "@jpark",
        status = "last seen 12m ago",
        avatarColorHex = 0xFFFF7043,
        online = false,
    ),
    ContactEntry(
        id = "contact_sofia",
        name = "Sofia Morales",
        handle = "@sofia_m",
        status = "last seen recently",
        avatarColorHex = 0xFFAB47BC,
        online = false,
    ),
    ContactEntry(
        id = "contact_noah",
        name = "Noah Kim",
        handle = "@noah_builds",
        status = "online",
        avatarColorHex = 0xFF66BB6A,
        online = true,
        verified = true,
    ),
    ContactEntry(
        id = "contact_elena",
        name = "Elena Rossi",
        handle = "@elena_rossi",
        status = "last seen 1h ago",
        avatarColorHex = 0xFFEF5350,
        online = false,
    ),
)
