package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreChatRepository(
    private val db: FirebaseFirestore,
    override val currentUserId: String,
    private val auth: FirebaseAuth = Firebase.auth,
) : ChatDataSource {

    override val isGuestMode: Boolean = false

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == currentUserId) { "Signed-in user changed; refusing cross-user access." }
        return uid
    }

    private fun userDocRef(uid: String) = db.collection("users").document(uid)
    private fun chatsCol(uid: String) = userDocRef(uid).collection("chats")
    private fun postsCol(uid: String) = userDocRef(uid).collection("posts")
    private fun messagesCol(uid: String, chatId: String) =
        chatsCol(uid).document(chatId).collection("messages")

    override fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDocRef(uid).snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    override fun observeChats(): Flow<List<ChatItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/chats"
        emitAll(
            chatsCol(uid).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<ChatItem> { it.pinned }
                                .thenByDescending { it.lastMessageTime?.seconds ?: it.createdAt?.seconds ?: 0L }
                        )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    override fun observeMessages(chatId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/chats/$chatId/messages"
        emitAll(
            messagesCol(uid, chatId)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    override fun observePosts(): Flow<List<ProfilePost>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/posts"
        emitAll(
            postsCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ProfilePost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    override suspend fun ensureStarterData(
        defaultDisplayName: String,
        defaultEmail: String,
        defaultPhotoUrl: String,
        defaultDarkMode: Boolean,
    ): Result<Unit> {
        val path = "users/$currentUserId"
        return try {
            val uid = requireUserId()
            val profileRef = userDocRef(uid)
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                val safeName = defaultDisplayName.trim().ifBlank { "Telegram User" }.take(60)
                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "username" to "",
                    "bio" to "Synced with Google Cloud",
                    "phone" to "",
                    "birthday" to "",
                    "email" to defaultEmail.take(120),
                    "photoUrl" to defaultPhotoUrl.take(500),
                    "copyrightStrikes" to 0L,
                    "darkModeEnabled" to defaultDarkMode,
                    "notificationsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                profileRef.set(profilePayload).await()
            }

            val existingChats = chatsCol(uid).limit(1).get().await()
            if (existingChats.isEmpty) {
                val savedRef = chatsCol(uid).document("saved_messages")
                savedRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to "Saved Messages",
                        "subtitle" to "Private cloud notes",
                        "chatType" to ChatType.SAVED.name,
                        "avatarColorHex" to 0xFF2AABEE,
                        "avatarInitials" to "SM",
                        "photoUrl" to "",
                        "inviteLink" to "",
                        "memberCount" to 1L,
                        "adminCount" to 1L,
                        "lastMessageText" to "Your Google-synced cloud notebook is ready.",
                        "lastMessageTime" to FieldValue.serverTimestamp(),
                        "lastSenderName" to "Saved Messages",
                        "unreadCount" to 0L,
                        "pinned" to true,
                        "muted" to false,
                        "verified" to false,
                        "online" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

                savedRef.collection("messages").document("welcome_saved").set(
                    mapOf(
                        "userId" to uid,
                        "chatId" to "saved_messages",
                        "senderName" to "Telegram",
                        "text" to "Welcome to Saved Messages! Send text, photos, or videos here anytime.",
                        "outgoing" to false,
                        "read" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

                val tipsRef = chatsCol(uid).document("telegram_official")
                tipsRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to "Telegram",
                        "subtitle" to "public channel",
                        "chatType" to ChatType.CHANNEL.name,
                        "avatarColorHex" to 0xFF229ED9,
                        "avatarInitials" to "TG",
                        "photoUrl" to "",
                        "inviteLink" to "t.me/telegram",
                        "memberCount" to 3L,
                        "adminCount" to 1L,
                        "lastMessageText" to "You are signed in with Google. Share photos, videos, and check Account Status!",
                        "lastMessageTime" to FieldValue.serverTimestamp(),
                        "lastSenderName" to "Telegram",
                        "unreadCount" to 1L,
                        "pinned" to true,
                        "muted" to false,
                        "verified" to true,
                        "online" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

                tipsRef.collection("messages").document("welcome_tips").set(
                    mapOf(
                        "userId" to uid,
                        "chatId" to "telegram_official",
                        "senderName" to "Telegram",
                        "text" to "Tap the header to View Channel info, Media, Files, and Links (https://t.me/telegram). Send captioned photos or videos anytime!",
                        "outgoing" to false,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun sendMessage(
        chatId: String,
        text: String,
        senderName: String,
        replyTo: ChatMessage?,
        mediaUrl: String,
        mediaType: String,
    ): Result<Unit> {
        val trimmed = text.trim().take(4000)
        val cleanMediaUrl = mediaUrl.trim().take(500)
        val cleanMediaType = mediaType.ifBlank { "IMAGE" }.uppercase().take(24)
        if (trimmed.isEmpty() && cleanMediaUrl.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a message or attach media."))
        }
        var docPath = "users/$currentUserId/chats/$chatId/messages"
        return try {
            val uid = requireUserId()
            val safeSender = senderName.trim().ifBlank { "You" }.take(60)
            val msgRef = messagesCol(uid, chatId).document()
            docPath = msgRef.path

            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "chatId" to chatId,
                "senderName" to safeSender,
                "text" to trimmed,
                "outgoing" to true,
                "read" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (cleanMediaUrl.isNotEmpty()) {
                payload["mediaUrl"] = cleanMediaUrl
                payload["mediaType"] = cleanMediaType
            }
            if (replyTo != null && replyTo.id.isNotBlank()) {
                payload["replyToMessageId"] = replyTo.id.take(128)
                val fallback = if (replyTo.isVideo) "Video" else "Photo"
                payload["replyToText"] = replyTo.text.ifBlank { fallback }.take(300)
                payload["replyToSender"] = replyTo.senderName.ifBlank { "Message" }.take(60)
            }
            @Suppress("UNCHECKED_CAST")
            val cleanPayload = payload.filterValues { it != null } as Map<String, Any>

            val isVideo = cleanMediaType == "VIDEO"
            val chatPreview = when {
                cleanMediaUrl.isNotEmpty() && trimmed.isNotEmpty() -> if (isVideo) "🎥 $trimmed" else "📷 $trimmed"
                cleanMediaUrl.isNotEmpty() -> if (isVideo) "🎥 Video" else "📷 Photo"
                else -> trimmed
            }.take(500)

            val batch = db.batch()
            batch.set(msgRef, cleanPayload)
            batch.update(
                chatsCol(uid).document(chatId),
                mapOf(
                    "lastMessageText" to chatPreview,
                    "lastMessageTime" to FieldValue.serverTimestamp(),
                    "lastSenderName" to safeSender,
                    "unreadCount" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun editMessage(
        chatId: String,
        messageId: String,
        newText: String,
    ): Result<Unit> {
        val trimmed = newText.trim().take(4000)
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Caption or message cannot be empty."))
        }
        val path = "users/$currentUserId/chats/$chatId/messages/$messageId"
        return try {
            val uid = requireUserId()
            messagesCol(uid, chatId).document(messageId).update(
                mapOf("text" to trimmed, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteMessage(chatId: String, messageId: String): Result<Unit> {
        val path = "users/$currentUserId/chats/$chatId/messages/$messageId"
        return try {
            val uid = requireUserId()
            messagesCol(uid, chatId).document(messageId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun setReaction(
        chatId: String,
        messageId: String,
        reaction: String,
    ): Result<Unit> {
        val path = "users/$currentUserId/chats/$chatId/messages/$messageId"
        return try {
            val uid = requireUserId()
            messagesCol(uid, chatId).document(messageId).update(
                mapOf("reaction" to reaction.take(16), "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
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
        val safeTitle = title.trim().take(80)
        if (safeTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter a chat name."))
        }
        var docPath = "users/$currentUserId/chats"
        return try {
            val uid = requireUserId()
            val chatRef = chatsCol(uid).document()
            docPath = chatRef.path
            val preview = initialMessage.trim().take(500).ifBlank {
                when (chatType) {
                    ChatType.GROUP -> "Group created"
                    ChatType.CHANNEL -> "Channel created"
                    ChatType.SAVED -> "Saved notes"
                    ChatType.DIRECT -> "Started a conversation"
                }
            }
            val safeSender = senderName.trim().ifBlank { "You" }.take(60)
            val defaultSub = subtitle.trim().ifBlank {
                when (chatType) {
                    ChatType.CHANNEL -> "public channel"
                    ChatType.GROUP -> "group chat"
                    ChatType.SAVED -> "private cloud notes"
                    ChatType.DIRECT -> "online"
                }
            }.take(120)
            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "title" to safeTitle,
                "subtitle" to defaultSub,
                "chatType" to chatType.name,
                "avatarColorHex" to avatarColorHex,
                "avatarInitials" to buildInitials(safeTitle),
                "photoUrl" to photoUrl.trim().take(500),
                "inviteLink" to if (chatType == ChatType.CHANNEL || chatType == ChatType.GROUP) buildInviteSlug(safeTitle) else "",
                "memberCount" to if (chatType == ChatType.CHANNEL || chatType == ChatType.GROUP) 1L else 2L,
                "adminCount" to 1L,
                "lastMessageText" to preview,
                "lastMessageTime" to FieldValue.serverTimestamp(),
                "lastSenderName" to safeSender,
                "unreadCount" to 0L,
                "pinned" to false,
                "muted" to false,
                "verified" to (chatType == ChatType.CHANNEL),
                "online" to (chatType == ChatType.DIRECT),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            @Suppress("UNCHECKED_CAST")
            val cleanPayload = payload.filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(chatRef, cleanPayload)
            if (initialMessage.isNotBlank()) {
                val msgRef = chatRef.collection("messages").document()
                batch.set(
                    msgRef,
                    mapOf(
                        "userId" to uid,
                        "chatId" to chatRef.id,
                        "senderName" to safeSender,
                        "text" to initialMessage.trim().take(4000),
                        "outgoing" to true,
                        "read" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(chatRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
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
        val safeTitle = title.trim().take(80)
        if (safeTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Chat name cannot be empty."))
        }
        val path = "users/$currentUserId/chats/$chatId"
        return try {
            val uid = requireUserId()
            chatsCol(uid).document(chatId).update(
                mapOf(
                    "title" to safeTitle,
                    "subtitle" to subtitle.trim().take(120),
                    "avatarInitials" to buildInitials(safeTitle),
                    "photoUrl" to photoUrl.trim().take(500),
                    "inviteLink" to inviteLink.trim().take(120),
                    "memberCount" to memberCount.coerceIn(0L, 9_999_999L),
                    "adminCount" to adminCount.coerceIn(0L, 99_999L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun togglePin(chatId: String, pinned: Boolean): Result<Unit> {
        val path = "users/$currentUserId/chats/$chatId"
        return try {
            val uid = requireUserId()
            chatsCol(uid).document(chatId).update(
                mapOf("pinned" to pinned, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleMute(chatId: String, muted: Boolean): Result<Unit> {
        val path = "users/$currentUserId/chats/$chatId"
        return try {
            val uid = requireUserId()
            chatsCol(uid).document(chatId).update(
                mapOf("muted" to muted, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun markChatRead(chatId: String): Result<Unit> {
        val path = "users/$currentUserId/chats/$chatId"
        return try {
            val uid = requireUserId()
            chatsCol(uid).document(chatId).update(
                mapOf("unreadCount" to 0L, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteChat(chatId: String): Result<Unit> {
        val path = "users/$currentUserId/chats/$chatId"
        return try {
            val uid = requireUserId()
            val msgs = messagesCol(uid, chatId).get().await()
            val batch = db.batch()
            for (doc in msgs.documents) {
                batch.delete(doc.reference)
            }
            batch.delete(chatsCol(uid).document(chatId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        phone: String,
        birthday: String,
    ): Result<Unit> {
        val safeName = displayName.trim().take(60)
        if (safeName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Display name cannot be empty."))
        }
        val path = "users/$currentUserId"
        return try {
            val uid = requireUserId()
            userDocRef(uid).update(
                mapOf(
                    "displayName" to safeName,
                    "username" to username.trim().removePrefix("@").take(32),
                    "bio" to bio.trim().take(160),
                    "phone" to phone.trim().take(32),
                    "birthday" to birthday.trim().take(60),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateProfilePhoto(photoUrl: String): Result<Unit> {
        val path = "users/$currentUserId"
        return try {
            val uid = requireUserId()
            userDocRef(uid).update(
                mapOf(
                    "photoUrl" to photoUrl.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateCopyrightStrikes(strikes: Int): Result<Unit> {
        val path = "users/$currentUserId"
        val clamped = strikes.coerceIn(0, 3).toLong()
        return try {
            val uid = requireUserId()
            userDocRef(uid).update(
                mapOf(
                    "copyrightStrikes" to clamped,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun createPost(
        title: String,
        description: String,
        mediaUrl: String,
        mediaType: String,
        archived: Boolean,
    ): Result<String> {
        val safeTitle = title.trim().take(100)
        val safeMedia = mediaUrl.trim().take(500)
        val safeType = mediaType.ifBlank { "IMAGE" }.uppercase().take(24)
        if (safeTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter a title."))
        }
        if (safeMedia.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please pick a photo or video to upload."))
        }
        var docPath = "users/$currentUserId/posts"
        return try {
            val uid = requireUserId()
            val postRef = postsCol(uid).document()
            docPath = postRef.path
            postRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "description" to description.trim().take(600),
                    "mediaUrl" to safeMedia,
                    "mediaType" to safeType,
                    "archived" to archived,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(postRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun togglePostArchived(postId: String, archived: Boolean): Result<Unit> {
        val path = "users/$currentUserId/posts/$postId"
        return try {
            val uid = requireUserId()
            postsCol(uid).document(postId).update(
                mapOf(
                    "archived" to archived,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deletePost(postId: String): Result<Unit> {
        val path = "users/$currentUserId/posts/$postId"
        return try {
            val uid = requireUserId()
            postsCol(uid).document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateThemePreference(darkModeEnabled: Boolean): Result<Unit> {
        val path = "users/$currentUserId"
        return try {
            val uid = requireUserId()
            userDocRef(uid).update(
                mapOf(
                    "darkModeEnabled" to darkModeEnabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateNotificationPreference(enabled: Boolean): Result<Unit> {
        val path = "users/$currentUserId"
        return try {
            val uid = requireUserId()
            userDocRef(uid).update(
                mapOf(
                    "notificationsEnabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
