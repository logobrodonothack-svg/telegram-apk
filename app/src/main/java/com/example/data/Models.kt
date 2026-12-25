package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ChatType(val label: String) {
    SAVED("Saved"),
    DIRECT("Direct"),
    GROUP("Group"),
    CHANNEL("Channel");

    companion object {
        fun fromRaw(raw: String?): ChatType =
            entries.firstOrNull { it.name == raw } ?: DIRECT
    }
}

enum class ChatFolder(val label: String) {
    ALL("All"),
    PERSONAL("Personal"),
    GROUPS("Groups"),
    CHANNELS("Channels"),
}

sealed interface SessionMode {
    data object Guest : SessionMode
    data class SignedIn(val uid: String) : SessionMode
    data object SignedOut : SessionMode
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "Telegram User",
    val username: String = "",
    val bio: String = "",
    val phone: String = "",
    val birthday: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val copyrightStrikes: Long = 0L,
    val darkModeEnabled: Boolean = false,
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val strikeCount: Int get() = copyrightStrikes.toInt().coerceIn(0, 3)
    val accountDiscontinued: Boolean get() = strikeCount >= 3
}

@Keep
@IgnoreExtraProperties
data class ChatItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val chatType: String = ChatType.DIRECT.name,
    val avatarColorHex: Long = 0xFF2AABEE,
    val avatarInitials: String = "",
    val photoUrl: String = "",
    val inviteLink: String = "",
    val memberCount: Long = 1L,
    val adminCount: Long = 1L,
    val lastMessageText: String = "",
    @ServerTimestamp val lastMessageTime: Timestamp? = null,
    val lastSenderName: String = "",
    val unreadCount: Long = 0L,
    val pinned: Boolean = false,
    val muted: Boolean = false,
    val verified: Boolean = false,
    val online: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val type: ChatType
        get() = ChatType.fromRaw(chatType)

    val effectiveInviteLink: String
        get() = inviteLink.ifBlank {
            val slug = title.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "telegram" }.take(24)
            "t.me/$slug"
        }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chatId: String = "",
    val senderName: String = "",
    val text: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "",
    val outgoing: Boolean = true,
    val read: Boolean = true,
    val replyToMessageId: String = "",
    val replyToText: String = "",
    val replyToSender: String = "",
    val reaction: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val isVideo: Boolean get() = mediaType.equals("VIDEO", ignoreCase = true)
}

@Keep
@IgnoreExtraProperties
data class ProfilePost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val mediaUrl: String = "",
    val mediaType: String = "IMAGE",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val isVideo: Boolean get() = mediaType.equals("VIDEO", ignoreCase = true)
}

data class ContactEntry(
    val id: String,
    val name: String,
    val handle: String,
    val status: String,
    val avatarColorHex: Long,
    val online: Boolean,
    val verified: Boolean = false,
)

enum class MainTab(val label: String) {
    CHATS("Chats"),
    CONTACTS("Contacts"),
    SETTINGS("Settings"),
    PROFILE("Profile"),
}
