package com.example.data

import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.Date
import java.util.UUID

/**
 * Strictly local, in-memory repository used when the user selects "Continue as Guest".
 * Never touches Firebase Auth or Firestore.
 */
class GuestChatRepository : ChatDataSource {
    override val isGuestMode: Boolean = true
    override val currentUserId: String = "guest_local"

    private val profileFlow = MutableStateFlow(
        UserProfile(
            userId = currentUserId,
            displayName = "Guest User",
            username = "guest_preview",
            bio = "Exploring Telegram locally — sign in with Google anytime to sync to the cloud.",
            email = "",
            copyrightStrikes = 0L,
            darkModeEnabled = false,
            notificationsEnabled = true,
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now(),
        )
    )

    private val nowSeconds = System.currentTimeMillis() / 1000L

    private val chatsFlow = MutableStateFlow(
        listOf(
            ChatItem(
                id = "guest_saved",
                userId = currentUserId,
                title = "Saved Messages",
                subtitle = "Local notes in Guest Mode",
                chatType = ChatType.SAVED.name,
                avatarColorHex = 0xFF2AABEE,
                avatarInitials = "SM",
                inviteLink = "",
                memberCount = 1L,
                adminCount = 1L,
                lastMessageText = "Try typing a note here or sign in with Google to sync!",
                lastMessageTime = Timestamp(nowSeconds - 120, 0),
                lastSenderName = "Saved Messages",
                unreadCount = 0L,
                pinned = true,
                muted = false,
                verified = false,
                online = true,
                createdAt = Timestamp(nowSeconds - 86400, 0),
                updatedAt = Timestamp(nowSeconds - 120, 0),
            ),
            ChatItem(
                id = "guest_telegram",
                userId = currentUserId,
                title = "Telegram",
                subtitle = "public channel",
                chatType = ChatType.CHANNEL.name,
                avatarColorHex = 0xFF229ED9,
                avatarInitials = "TG",
                inviteLink = "t.me/telegram",
                memberCount = 3L,
                adminCount = 3L,
                lastMessageText = "Welcome! You are browsing in Guest Mode.",
                lastMessageTime = Timestamp(nowSeconds - 420, 0),
                lastSenderName = "Telegram",
                unreadCount = 1L,
                pinned = true,
                muted = false,
                verified = true,
                online = true,
                createdAt = Timestamp(nowSeconds - 172800, 0),
                updatedAt = Timestamp(nowSeconds - 420, 0),
            ),
            ChatItem(
                id = "guest_alex",
                userId = currentUserId,
                title = "Alex Rivera",
                subtitle = "online",
                chatType = ChatType.DIRECT.name,
                avatarColorHex = 0xFF5C6BC0,
                avatarInitials = "AR",
                inviteLink = "t.me/alex_rivera",
                memberCount = 2L,
                adminCount = 1L,
                lastMessageText = "Coffee after the design sync today?",
                lastMessageTime = Timestamp(nowSeconds - 1800, 0),
                lastSenderName = "Alex Rivera",
                unreadCount = 2L,
                pinned = false,
                muted = false,
                verified = false,
                online = true,
                createdAt = Timestamp(nowSeconds - 200000, 0),
                updatedAt = Timestamp(nowSeconds - 1800, 0),
            ),
            ChatItem(
                id = "guest_design_group",
                userId = currentUserId,
                title = "Product Design Crew",
                subtitle = "12 members, 4 online",
                chatType = ChatType.GROUP.name,
                avatarColorHex = 0xFF26A69A,
                avatarInitials = "PD",
                inviteLink = "t.me/productdesigncrew",
                memberCount = 12L,
                adminCount = 3L,
                lastMessageText = "Maya: Shared the updated dark mode palette!",
                lastMessageTime = Timestamp(nowSeconds - 3600, 0),
                lastSenderName = "Maya",
                unreadCount = 4L,
                pinned = false,
                muted = false,
                verified = false,
                online = false,
                createdAt = Timestamp(nowSeconds - 300000, 0),
                updatedAt = Timestamp(nowSeconds - 3600, 0),
            ),
            ChatItem(
                id = "guest_tech_channel",
                userId = currentUserId,
                title = "Tech Pulse Daily",
                subtitle = "public channel",
                chatType = ChatType.CHANNEL.name,
                avatarColorHex = 0xFFFF7043,
                avatarInitials = "TP",
                inviteLink = "t.me/techpulsedaily",
                memberCount = 48200L,
                adminCount = 5L,
                lastMessageText = "Morning digest: Android adaptive layouts and fast Compose tips.",
                lastMessageTime = Timestamp(nowSeconds - 14400, 0),
                lastSenderName = "Tech Pulse Daily",
                unreadCount = 0L,
                pinned = false,
                muted = true,
                verified = true,
                online = false,
                createdAt = Timestamp(nowSeconds - 500000, 0),
                updatedAt = Timestamp(nowSeconds - 14400, 0),
            ),
            ChatItem(
                id = "guest_jordan",
                userId = currentUserId,
                title = "Jordan Park",
                subtitle = "last seen 12m ago",
                chatType = ChatType.DIRECT.name,
                avatarColorHex = 0xFFAB47BC,
                avatarInitials = "JP",
                inviteLink = "t.me/jpark",
                memberCount = 2L,
                adminCount = 1L,
                lastMessageText = "Awesome, see you at the weekend hike!",
                lastMessageTime = Timestamp(nowSeconds - 86400, 0),
                lastSenderName = "You",
                unreadCount = 0L,
                pinned = false,
                muted = false,
                verified = false,
                online = false,
                createdAt = Timestamp(nowSeconds - 600000, 0),
                updatedAt = Timestamp(nowSeconds - 86400, 0),
            ),
        )
    )

    private val messagesFlow = MutableStateFlow(
        mapOf(
            "guest_saved" to listOf(
                ChatMessage(
                    id = "m_s1",
                    userId = currentUserId,
                    chatId = "guest_saved",
                    senderName = "Telegram",
                    text = "Saved Messages keeps your quick notes, links (https://telegram.org), and reminders in one place.",
                    outgoing = false,
                    read = true,
                    createdAt = Timestamp(nowSeconds - 3600, 0),
                    updatedAt = Timestamp(nowSeconds - 3600, 0),
                ),
                ChatMessage(
                    id = "m_s2",
                    userId = currentUserId,
                    chatId = "guest_saved",
                    senderName = "Guest User",
                    text = "Try attaching a photo or video with a caption, or tap any chat header to view its details!",
                    outgoing = true,
                    read = true,
                    reaction = "👍",
                    createdAt = Timestamp(nowSeconds - 120, 0),
                    updatedAt = Timestamp(nowSeconds - 120, 0),
                ),
            ),
            "guest_telegram" to listOf(
                ChatMessage(
                    id = "m_t1",
                    userId = currentUserId,
                    chatId = "guest_telegram",
                    senderName = "Telegram",
                    text = "Welcome! Tap this channel header to view Subscribers, Administrators, Invite Link (t.me/telegram), Media, Files, and Links.",
                    outgoing = false,
                    read = true,
                    createdAt = Timestamp(nowSeconds - 1800, 0),
                    updatedAt = Timestamp(nowSeconds - 1800, 0),
                ),
                ChatMessage(
                    id = "m_t2",
                    userId = currentUserId,
                    chatId = "guest_telegram",
                    senderName = "Telegram",
                    text = "Open Settings → Account Status to review Copyright Strikes (0/3 to 3/3).",
                    outgoing = false,
                    read = false,
                    createdAt = Timestamp(nowSeconds - 420, 0),
                    updatedAt = Timestamp(nowSeconds - 420, 0),
                ),
            ),
            "guest_alex" to listOf(
                ChatMessage(
                    id = "m_a1",
                    userId = currentUserId,
                    chatId = "guest_alex",
                    senderName = "Alex Rivera",
                    text = "Hey! Just checked out the new messaging prototype.",
                    outgoing = false,
                    read = true,
                    createdAt = Timestamp(nowSeconds - 2400, 0),
                    updatedAt = Timestamp(nowSeconds - 2400, 0),
                ),
                ChatMessage(
                    id = "m_a2",
                    userId = currentUserId,
                    chatId = "guest_alex",
                    senderName = "Alex Rivera",
                    text = "The sky-blue palette and wallpaper feel super crisp!",
                    outgoing = false,
                    read = true,
                    reaction = "❤️",
                    createdAt = Timestamp(nowSeconds - 2100, 0),
                    updatedAt = Timestamp(nowSeconds - 2100, 0),
                ),
                ChatMessage(
                    id = "m_a3",
                    userId = currentUserId,
                    chatId = "guest_alex",
                    senderName = "Alex Rivera",
                    text = "Coffee after the design sync today?",
                    outgoing = false,
                    read = false,
                    createdAt = Timestamp(nowSeconds - 1800, 0),
                    updatedAt = Timestamp(nowSeconds - 1800, 0),
                ),
            ),
            "guest_design_group" to listOf(
                ChatMessage(
                    id = "m_d1",
                    userId = currentUserId,
                    chatId = "guest_design_group",
                    senderName = "Jordan",
                    text = "Should we keep rounded 18dp corners on chat bubbles?",
                    outgoing = false,
                    read = true,
                    createdAt = Timestamp(nowSeconds - 5200, 0),
                    updatedAt = Timestamp(nowSeconds - 5200, 0),
                ),
                ChatMessage(
                    id = "m_d2",
                    userId = currentUserId,
                    chatId = "guest_design_group",
                    senderName = "Maya",
                    text = "Yes! Asymmetric tail corners on outgoing and incoming bubbles make reading effortless.",
                    outgoing = false,
                    read = true,
                    replyToMessageId = "m_d1",
                    replyToSender = "Jordan",
                    replyToText = "Should we keep rounded 18dp corners on chat bubbles?",
                    createdAt = Timestamp(nowSeconds - 4400, 0),
                    updatedAt = Timestamp(nowSeconds - 4400, 0),
                ),
                ChatMessage(
                    id = "m_d3",
                    userId = currentUserId,
                    chatId = "guest_design_group",
                    senderName = "Maya",
                    text = "Shared the updated dark mode palette! https://m3.material.io",
                    outgoing = false,
                    read = false,
                    reaction = "🔥",
                    createdAt = Timestamp(nowSeconds - 3600, 0),
                    updatedAt = Timestamp(nowSeconds - 3600, 0),
                ),
            ),
            "guest_tech_channel" to listOf(
                ChatMessage(
                    id = "m_c1",
                    userId = currentUserId,
                    chatId = "guest_tech_channel",
                    senderName = "Tech Pulse Daily",
                    text = "Morning digest: Android adaptive layouts and fast Compose tips at https://developer.android.com/compose",
                    outgoing = false,
                    read = true,
                    createdAt = Timestamp(nowSeconds - 14400, 0),
                    updatedAt = Timestamp(nowSeconds - 14400, 0),
                ),
            ),
            "guest_jordan" to listOf(
                ChatMessage(
                    id = "m_j1",
                    userId = currentUserId,
                    chatId = "guest_jordan",
                    senderName = "Jordan Park",
                    text = "Trailhead at 8:30 AM Saturday works for me!",
                    outgoing = false,
                    read = true,
                    createdAt = Timestamp(nowSeconds - 90000, 0),
                    updatedAt = Timestamp(nowSeconds - 90000, 0),
                ),
                ChatMessage(
                    id = "m_j2",
                    userId = currentUserId,
                    chatId = "guest_jordan",
                    senderName = "You",
                    text = "Awesome, see you at the weekend hike!",
                    outgoing = true,
                    read = true,
                    createdAt = Timestamp(nowSeconds - 86400, 0),
                    updatedAt = Timestamp(nowSeconds - 86400, 0),
                ),
            ),
        )
    )

    private val postsFlow = MutableStateFlow<List<ProfilePost>>(emptyList())

    override fun observeProfile(): Flow<UserProfile?> = profileFlow

    override fun observeChats(): Flow<List<ChatItem>> = chatsFlow.map { list ->
        list.sortedWith(
            compareByDescending<ChatItem> { it.pinned }
                .thenByDescending { it.lastMessageTime?.seconds ?: 0L }
        )
    }

    override fun observeMessages(chatId: String): Flow<List<ChatMessage>> =
        messagesFlow.map { all -> all[chatId].orEmpty() }

    override fun observePosts(): Flow<List<ProfilePost>> =
        postsFlow.map { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    override suspend fun ensureStarterData(
        defaultDisplayName: String,
        defaultEmail: String,
        defaultPhotoUrl: String,
        defaultDarkMode: Boolean,
    ): Result<Unit> {
        profileFlow.update { it.copy(darkModeEnabled = defaultDarkMode) }
        return Result.success(Unit)
    }

    override suspend fun sendMessage(
        chatId: String,
        text: String,
        senderName: String,
        replyTo: ChatMessage?,
        mediaUrl: String,
        mediaType: String,
    ): Result<Unit> {
        val trimmed = text.trim()
        val cleanMedia = mediaUrl.trim()
        val cleanType = mediaType.ifBlank { "IMAGE" }.uppercase()
        if (trimmed.isEmpty() && cleanMedia.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a message or attach media."))
        }
        val ts = Timestamp(Date())
        val isVideo = cleanType == "VIDEO"
        val newMsg = ChatMessage(
            id = "gm_${UUID.randomUUID().toString().take(8)}",
            userId = currentUserId,
            chatId = chatId,
            senderName = senderName.ifBlank { profileFlow.value.displayName },
            text = trimmed,
            mediaUrl = cleanMedia,
            mediaType = if (cleanMedia.isNotEmpty()) cleanType else "",
            outgoing = true,
            read = true,
            replyToMessageId = replyTo?.id.orEmpty(),
            replyToText = replyTo?.text?.ifBlank { if (replyTo.isVideo) "Video" else "Photo" }.orEmpty().take(300),
            replyToSender = replyTo?.senderName.orEmpty(),
            createdAt = ts,
            updatedAt = ts,
        )
        val preview = when {
            cleanMedia.isNotEmpty() && trimmed.isNotEmpty() -> if (isVideo) "🎥 $trimmed" else "📷 $trimmed"
            cleanMedia.isNotEmpty() -> if (isVideo) "🎥 Video" else "📷 Photo"
            else -> trimmed
        }
        messagesFlow.update { all ->
            all + (chatId to (all[chatId].orEmpty() + newMsg))
        }
        chatsFlow.update { list ->
            list.map { chat ->
                if (chat.id == chatId) {
                    chat.copy(
                        lastMessageText = preview,
                        lastMessageTime = ts,
                        lastSenderName = "You",
                        unreadCount = 0L,
                        updatedAt = ts,
                    )
                } else chat
            }
        }
        return Result.success(Unit)
    }

    override suspend fun editMessage(
        chatId: String,
        messageId: String,
        newText: String,
    ): Result<Unit> {
        val trimmed = newText.trim()
        if (trimmed.isEmpty()) return Result.failure(IllegalArgumentException("Message cannot be empty."))
        messagesFlow.update { all ->
            val updated = all[chatId].orEmpty().map { msg ->
                if (msg.id == messageId) msg.copy(text = trimmed, updatedAt = Timestamp(Date())) else msg
            }
            all + (chatId to updated)
        }
        return Result.success(Unit)
    }

    override suspend fun deleteMessage(chatId: String, messageId: String): Result<Unit> {
        messagesFlow.update { all ->
            all + (chatId to all[chatId].orEmpty().filterNot { it.id == messageId })
        }
        return Result.success(Unit)
    }

    override suspend fun setReaction(
        chatId: String,
        messageId: String,
        reaction: String,
    ): Result<Unit> {
        messagesFlow.update { all ->
            val updated = all[chatId].orEmpty().map { msg ->
                if (msg.id == messageId) {
                    val next = if (msg.reaction == reaction) "" else reaction
                    msg.copy(reaction = next, updatedAt = Timestamp(Date()))
                } else msg
            }
            all + (chatId to updated)
        }
        return Result.success(Unit)
    }

    override suspend fun createChat(
        title: String,
        subtitle: String,
        chatType: ChatType,
        avatarColorHex: Long,
        photoUrl: String,
        initialMessage: String,
        senderName: String,
    ): Result<String> {
        val safeTitle = title.trim()
        if (safeTitle.isEmpty()) return Result.failure(IllegalArgumentException("Please enter a chat name."))
        val id = "gc_${UUID.randomUUID().toString().take(8)}"
        val ts = Timestamp(Date())
        val preview = initialMessage.trim().ifBlank {
            when (chatType) {
                ChatType.GROUP -> "Group created"
                ChatType.CHANNEL -> "Channel created"
                ChatType.SAVED -> "Saved notes"
                ChatType.DIRECT -> "Started a conversation"
            }
        }
        val chat = ChatItem(
            id = id,
            userId = currentUserId,
            title = safeTitle,
            subtitle = subtitle.trim().ifBlank {
                when (chatType) {
                    ChatType.CHANNEL -> "public channel"
                    ChatType.GROUP -> "group chat"
                    else -> chatType.label.lowercase()
                }
            },
            chatType = chatType.name,
            avatarColorHex = avatarColorHex,
            avatarInitials = buildInitials(safeTitle),
            photoUrl = photoUrl.trim(),
            inviteLink = if (chatType == ChatType.CHANNEL || chatType == ChatType.GROUP) buildInviteSlug(safeTitle) else "",
            memberCount = if (chatType == ChatType.CHANNEL || chatType == ChatType.GROUP) 1L else 2L,
            adminCount = 1L,
            lastMessageText = preview,
            lastMessageTime = ts,
            lastSenderName = senderName.ifBlank { "You" },
            unreadCount = 0L,
            pinned = false,
            muted = false,
            verified = chatType == ChatType.CHANNEL,
            online = chatType == ChatType.DIRECT,
            createdAt = ts,
            updatedAt = ts,
        )
        chatsFlow.update { listOf(chat) + it }
        if (initialMessage.isNotBlank()) {
            messagesFlow.update { all ->
                all + (id to listOf(
                    ChatMessage(
                        id = "gm_${UUID.randomUUID().toString().take(8)}",
                        userId = currentUserId,
                        chatId = id,
                        senderName = senderName.ifBlank { "You" },
                        text = initialMessage.trim(),
                        outgoing = true,
                        read = true,
                        createdAt = ts,
                        updatedAt = ts,
                    )
                ))
            }
        }
        return Result.success(id)
    }

    override suspend fun updateChatDetails(
        chatId: String,
        title: String,
        subtitle: String,
        photoUrl: String,
        inviteLink: String,
        memberCount: Long,
        adminCount: Long,
    ): Result<Unit> {
        val safeTitle = title.trim()
        if (safeTitle.isEmpty()) return Result.failure(IllegalArgumentException("Chat name cannot be empty."))
        chatsFlow.update { list ->
            list.map { chat ->
                if (chat.id == chatId) {
                    chat.copy(
                        title = safeTitle,
                        subtitle = subtitle.trim(),
                        avatarInitials = buildInitials(safeTitle),
                        photoUrl = photoUrl.trim(),
                        inviteLink = inviteLink.trim(),
                        memberCount = memberCount.coerceIn(0L, 9_999_999L),
                        adminCount = adminCount.coerceIn(0L, 99_999L),
                        updatedAt = Timestamp(Date()),
                    )
                } else chat
            }
        }
        return Result.success(Unit)
    }

    override suspend fun togglePin(chatId: String, pinned: Boolean): Result<Unit> {
        chatsFlow.update { list -> list.map { if (it.id == chatId) it.copy(pinned = pinned) else it } }
        return Result.success(Unit)
    }

    override suspend fun toggleMute(chatId: String, muted: Boolean): Result<Unit> {
        chatsFlow.update { list -> list.map { if (it.id == chatId) it.copy(muted = muted) else it } }
        return Result.success(Unit)
    }

    override suspend fun markChatRead(chatId: String): Result<Unit> {
        chatsFlow.update { list -> list.map { if (it.id == chatId) it.copy(unreadCount = 0L) else it } }
        messagesFlow.update { all ->
            all + (chatId to all[chatId].orEmpty().map { it.copy(read = true) })
        }
        return Result.success(Unit)
    }

    override suspend fun deleteChat(chatId: String): Result<Unit> {
        chatsFlow.update { list -> list.filterNot { it.id == chatId } }
        messagesFlow.update { all -> all - chatId }
        return Result.success(Unit)
    }

    override suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        phone: String,
        birthday: String,
    ): Result<Unit> {
        val safeName = displayName.trim()
        if (safeName.isEmpty()) return Result.failure(IllegalArgumentException("Display name cannot be empty."))
        profileFlow.update {
            it.copy(
                displayName = safeName,
                username = username.trim().removePrefix("@"),
                bio = bio.trim(),
                phone = phone.trim(),
                birthday = birthday.trim(),
                updatedAt = Timestamp(Date()),
            )
        }
        return Result.success(Unit)
    }

    override suspend fun updateProfilePhoto(photoUrl: String): Result<Unit> {
        profileFlow.update {
            it.copy(photoUrl = photoUrl.trim(), updatedAt = Timestamp(Date()))
        }
        return Result.success(Unit)
    }

    override suspend fun updateCopyrightStrikes(strikes: Int): Result<Unit> {
        val clamped = strikes.coerceIn(0, 3).toLong()
        profileFlow.update {
            it.copy(copyrightStrikes = clamped, updatedAt = Timestamp(Date()))
        }
        return Result.success(Unit)
    }

    override suspend fun createPost(
        title: String,
        description: String,
        mediaUrl: String,
        mediaType: String,
        archived: Boolean,
    ): Result<String> {
        val safeTitle = title.trim()
        val safeMedia = mediaUrl.trim()
        if (safeTitle.isEmpty()) return Result.failure(IllegalArgumentException("Please enter a title."))
        if (safeMedia.isEmpty()) return Result.failure(IllegalArgumentException("Please pick a photo or video."))
        val id = "gp_${UUID.randomUUID().toString().take(8)}"
        val ts = Timestamp(Date())
        val post = ProfilePost(
            id = id,
            userId = currentUserId,
            title = safeTitle,
            description = description.trim(),
            mediaUrl = safeMedia,
            mediaType = mediaType.ifBlank { "IMAGE" }.uppercase(),
            archived = archived,
            createdAt = ts,
            updatedAt = ts,
        )
        postsFlow.update { listOf(post) + it }
        return Result.success(id)
    }

    override suspend fun togglePostArchived(postId: String, archived: Boolean): Result<Unit> {
        postsFlow.update { list ->
            list.map { if (it.id == postId) it.copy(archived = archived, updatedAt = Timestamp(Date())) else it }
        }
        return Result.success(Unit)
    }

    override suspend fun deletePost(postId: String): Result<Unit> {
        postsFlow.update { list -> list.filterNot { it.id == postId } }
        return Result.success(Unit)
    }

    override suspend fun updateThemePreference(darkModeEnabled: Boolean): Result<Unit> {
        profileFlow.update { it.copy(darkModeEnabled = darkModeEnabled) }
        return Result.success(Unit)
    }

    override suspend fun updateNotificationPreference(enabled: Boolean): Result<Unit> {
        profileFlow.update { it.copy(notificationsEnabled = enabled) }
        return Result.success(Unit)
    }
}
