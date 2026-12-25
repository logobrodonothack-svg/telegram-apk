package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatDataSource
import com.example.data.ChatFolder
import com.example.data.ChatItem
import com.example.data.ChatMessage
import com.example.data.ChatType
import com.example.data.ProfilePost
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: ChatDataSource,
    private val defaultDisplayName: String,
    private val defaultEmail: String,
    private val defaultPhotoUrl: String,
    private val initialDarkMode: Boolean,
    private val onPersistDarkMode: suspend (Boolean) -> Unit,
    private val onPersistNotifications: suspend (Boolean) -> Unit,
) : ViewModel() {

    val isGuestMode: Boolean get() = repository.isGuestMode

    private val _selectedFolder = MutableStateFlow(ChatFolder.ALL)
    val selectedFolder: StateFlow<ChatFolder> = _selectedFolder.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeChatId = MutableStateFlow<String?>(null)
    val activeChatId: StateFlow<String?> = _activeChatId.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val profileState: StateFlow<UserProfile?> = repository.observeProfile()
        .catch { error ->
            unwrapOrThrowCancellation(error, "Error observing profile")
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null,
        )

    val chatsState: StateFlow<UiState<List<ChatItem>>> = repository.observeChats()
        .map<List<ChatItem>, UiState<List<ChatItem>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapOrThrowCancellation(error, "Error observing chats")
            emit(UiState.Error(root.message ?: "Unable to load chats."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val postsState: StateFlow<UiState<List<ProfilePost>>> = repository.observePosts()
        .map<List<ProfilePost>, UiState<List<ProfilePost>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapOrThrowCancellation(error, "Error observing posts")
            emit(UiState.Error(root.message ?: "Unable to load posts."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val filteredChatsState: StateFlow<UiState<List<ChatItem>>> = combine(
        chatsState,
        _selectedFolder,
        _searchQuery,
    ) { state, folder, query ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val q = query.trim().lowercase()
                val filtered = state.data.filter { chat ->
                    val folderMatch = when (folder) {
                        ChatFolder.ALL -> true
                        ChatFolder.PERSONAL -> chat.type == ChatType.DIRECT || chat.type == ChatType.SAVED
                        ChatFolder.GROUPS -> chat.type == ChatType.GROUP
                        ChatFolder.CHANNELS -> chat.type == ChatType.CHANNEL
                    }
                    val queryMatch = q.isEmpty() ||
                        chat.title.lowercase().contains(q) ||
                        chat.lastMessageText.lowercase().contains(q) ||
                        chat.subtitle.lowercase().contains(q)
                    folderMatch && queryMatch
                }
                UiState.Success(filtered)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = UiState.Loading,
    )

    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> = _activeChatId
        .flatMapLatest { chatId ->
            if (chatId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(chatId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val root = unwrapOrThrowCancellation(error, "Error observing messages")
                        emit(UiState.Error(root.message ?: "Unable to load messages."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Success(emptyList()),
        )

    init {
        viewModelScope.launch {
            val result = repository.ensureStarterData(
                defaultDisplayName = defaultDisplayName,
                defaultEmail = defaultEmail,
                defaultPhotoUrl = defaultPhotoUrl,
                defaultDarkMode = initialDarkMode,
            )
            result.onFailure {
                _snackbarEvents.tryEmit(it.localizedMessage ?: "Could not initialize account data.")
            }
        }
    }

    fun showToast(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    fun selectFolder(folder: ChatFolder) {
        _selectedFolder.value = folder
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openChat(chatId: String) {
        _activeChatId.value = chatId
        viewModelScope.launch {
            repository.markChatRead(chatId)
        }
    }

    fun closeChat() {
        _activeChatId.value = null
    }

    fun sendMessage(
        chatId: String,
        text: String,
        replyTo: ChatMessage? = null,
        mediaUrl: String = "",
        mediaType: String = "",
    ) {
        val sender = profileState.value?.displayName ?: defaultDisplayName.ifBlank { "You" }
        viewModelScope.launch {
            repository.sendMessage(chatId, text, sender, replyTo, mediaUrl, mediaType)
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to send message.") }
        }
    }

    fun editMessage(chatId: String, messageId: String, newText: String) {
        viewModelScope.launch {
            repository.editMessage(chatId, messageId, newText)
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to edit message.") }
        }
    }

    fun deleteMessage(chatId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteMessage(chatId, messageId)
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to delete message.") }
        }
    }

    fun toggleReaction(chatId: String, messageId: String, reaction: String) {
        viewModelScope.launch {
            repository.setReaction(chatId, messageId, reaction)
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Failed to react.") }
        }
    }

    fun createAndOpenChat(
        title: String,
        subtitle: String,
        chatType: ChatType,
        avatarColorHex: Long,
        photoUrl: String = "",
        initialMessage: String = "",
    ) {
        val sender = profileState.value?.displayName ?: defaultDisplayName.ifBlank { "You" }
        viewModelScope.launch {
            repository.createChat(title, subtitle, chatType, avatarColorHex, photoUrl, initialMessage, sender)
                .onSuccess { newId -> _activeChatId.value = newId }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Could not create chat.") }
        }
    }

    fun updateChatDetails(
        chatId: String,
        title: String,
        subtitle: String,
        photoUrl: String,
        inviteLink: String,
        memberCount: Long,
        adminCount: Long,
    ) {
        viewModelScope.launch {
            repository.updateChatDetails(chatId, title, subtitle, photoUrl, inviteLink, memberCount, adminCount)
                .onSuccess { _snackbarEvents.tryEmit("Updated successfully") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Could not update chat info.") }
        }
    }

    fun openOrCreateContactChat(
        name: String,
        handle: String,
        avatarColorHex: Long,
    ) {
        val existing = (chatsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.title.equals(name, ignoreCase = true) }
        if (existing != null) {
            openChat(existing.id)
        } else {
            createAndOpenChat(
                title = name,
                subtitle = handle,
                chatType = ChatType.DIRECT,
                avatarColorHex = avatarColorHex,
            )
        }
    }

    fun openSavedMessages() {
        val existing = (chatsState.value as? UiState.Success)?.data
            ?.firstOrNull { it.type == ChatType.SAVED }
        if (existing != null) {
            openChat(existing.id)
        } else {
            createAndOpenChat(
                title = "Saved Messages",
                subtitle = "Private cloud notes",
                chatType = ChatType.SAVED,
                avatarColorHex = 0xFF2AABEE,
            )
        }
    }

    fun togglePin(chat: ChatItem) {
        viewModelScope.launch {
            repository.togglePin(chat.id, !chat.pinned)
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Could not update pin.") }
        }
    }

    fun toggleMute(chat: ChatItem) {
        viewModelScope.launch {
            repository.toggleMute(chat.id, !chat.muted)
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Could not update mute.") }
        }
    }

    fun deleteChat(chatId: String) {
        viewModelScope.launch {
            repository.deleteChat(chatId)
                .onSuccess {
                    if (_activeChatId.value == chatId) _activeChatId.value = null
                    _snackbarEvents.tryEmit("Chat deleted")
                }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Could not delete chat.") }
        }
    }

    fun updateProfile(
        displayName: String,
        username: String,
        bio: String,
        phone: String = "",
        birthday: String = "",
    ) {
        viewModelScope.launch {
            repository.updateProfile(displayName, username, bio, phone, birthday)
                .onSuccess { _snackbarEvents.tryEmit("Profile updated") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Could not save profile.") }
        }
    }

    fun updateProfilePhoto(photoUrl: String) {
        viewModelScope.launch {
            repository.updateProfilePhoto(photoUrl)
                .onSuccess { _snackbarEvents.tryEmit("Profile photo updated") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Could not update photo.") }
        }
    }

    fun setCopyrightStrikes(strikes: Int) {
        val clamped = strikes.coerceIn(0, 3)
        viewModelScope.launch {
            repository.updateCopyrightStrikes(clamped)
                .onSuccess {
                    val msg = when (clamped) {
                        0 -> "0/3 Copyright Strike · No Copyright Strike"
                        1 -> "1/3 Copyright Strike recorded"
                        2 -> "2/3 Copyright Strike · Final warning"
                        else -> "3/3 Copyright Strike · Telegram account discontinued"
                    }
                    _snackbarEvents.tryEmit(msg)
                }
                .onFailure {
                    _snackbarEvents.tryEmit(it.localizedMessage ?: "Could not update account status.")
                }
        }
    }

    fun uploadPost(
        title: String,
        description: String,
        mediaUrl: String,
        mediaType: String = "IMAGE",
        archived: Boolean = false,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.createPost(title, description, mediaUrl, mediaType, archived)
                .onSuccess {
                    _snackbarEvents.tryEmit(if (archived) "Saved to Archived Posts" else "Post uploaded!")
                    onDone()
                }
                .onFailure {
                    _snackbarEvents.tryEmit(it.localizedMessage ?: "Could not upload media.")
                }
        }
    }

    fun togglePostArchived(post: ProfilePost) {
        viewModelScope.launch {
            repository.togglePostArchived(post.id, !post.archived)
                .onSuccess {
                    _snackbarEvents.tryEmit(if (!post.archived) "Moved to Archived Posts" else "Restored to Posts")
                }
                .onFailure {
                    _snackbarEvents.tryEmit(it.localizedMessage ?: "Could not update post.")
                }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            repository.deletePost(postId)
                .onSuccess { _snackbarEvents.tryEmit("Post deleted") }
                .onFailure { _snackbarEvents.tryEmit(it.localizedMessage ?: "Could not delete post.") }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            onPersistDarkMode(enabled)
            if (!isGuestMode) {
                repository.updateThemePreference(enabled)
            }
        }
    }

    fun setNotifications(enabled: Boolean) {
        viewModelScope.launch {
            onPersistNotifications(enabled)
            if (!isGuestMode) {
                repository.updateNotificationPreference(enabled)
            }
        }
    }

    private fun unwrapOrThrowCancellation(error: Throwable, logMessage: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, logMessage, rootError)
        return rootError
    }

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
