package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChatType
import com.example.data.MainTab
import com.example.data.UiState
import com.example.ui.components.TelegramAvatar
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.LocalTelegramColors
import com.example.ui.theme.TelegramBlue
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch

@Composable
fun TelegramApp(
    viewModel: MainViewModel,
    darkModeEnabled: Boolean,
    notificationsEnabled: Boolean,
    onGoogleAuthSuccess: () -> Unit,
    onSignOutOrExitGuest: () -> Unit,
) {
    val profile by viewModel.profileState.collectAsStateWithLifecycle()
    val allChatsState by viewModel.chatsState.collectAsStateWithLifecycle()
    val filteredChatsState by viewModel.filteredChatsState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val selectedFolder by viewModel.selectedFolder.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeChatId by viewModel.activeChatId.collectAsStateWithLifecycle()
    val messagesState by viewModel.activeMessagesState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.CHATS) }
    var newChatSheetType by remember { mutableStateOf<ChatType?>(null) }
    var showUploadMediaSheet by remember { mutableStateOf(false) }
    var showChatInfo by remember(activeChatId) { mutableStateOf(false) }
    var showAccountStatus by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val extras = LocalTelegramColors.current

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val allChats = (allChatsState as? UiState.Success)?.data.orEmpty()
    val activeChat = remember(allChats, activeChatId) {
        allChats.firstOrNull { it.id == activeChatId }
    }
    val activeMessages = (messagesState as? UiState.Success)?.data.orEmpty()
    val linkedChannel = remember(allChats) {
        allChats.firstOrNull { it.type == ChatType.CHANNEL }
    }
    val totalUnreadCount = remember(allChats) {
        allChats.count { it.unreadCount > 0L }
    }
    val isDiscontinued = profile?.accountDiscontinued == true

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp
        val isMediumOrExpanded = maxWidth >= 600.dp
        val showFloatingBottomBar = !isMediumOrExpanded && activeChat == null && !showAccountStatus

        Scaffold(
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = if (showFloatingBottomBar) Modifier.padding(bottom = 86.dp) else Modifier,
                )
            },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars),
                ) {
                    // Persistent top alert strip if account reached 3/3 Copyright Strikes
                    if (isDiscontinued && !showAccountStatus) {
                        Surface(
                            color = ErrorRed,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAccountStatus = true }
                                .testTag("global_discontinued_strip"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Block,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Telegram account discontinued (3/3 Copyright Strike) · Tap to view",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (isMediumOrExpanded && !showAccountStatus) {
                            NavigationRail(containerColor = extras.headerSurface) {
                                Spacer(modifier = Modifier.height(12.dp))
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = {
                                            currentTab = tab
                                            showChatInfo = false
                                            if (!isExpanded && tab != MainTab.CHATS) {
                                                viewModel.closeChat()
                                            }
                                        },
                                        icon = {
                                            when (tab) {
                                                MainTab.CHATS -> Icon(
                                                    imageVector = if (selected) Icons.AutoMirrored.Rounded.Chat else Icons.AutoMirrored.Outlined.Chat,
                                                    contentDescription = tab.label,
                                                )
                                                MainTab.CONTACTS -> Icon(
                                                    imageVector = if (selected) Icons.Rounded.Contacts else Icons.Outlined.Contacts,
                                                    contentDescription = tab.label,
                                                )
                                                MainTab.SETTINGS -> Icon(
                                                    imageVector = if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings,
                                                    contentDescription = tab.label,
                                                )
                                                MainTab.PROFILE -> TelegramAvatar(
                                                    title = profile?.displayName ?: "Profile",
                                                    colorHex = if (viewModel.isGuestMode) 0xFF5C6BC0 else 0xFF2AABEE,
                                                    size = 26.dp,
                                                    photoUrl = profile?.photoUrl.orEmpty(),
                                                )
                                            }
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                                    )
                                }
                            }
                            VerticalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        }

                        when {
                            showAccountStatus -> AccountStatusScreen(
                                profile = profile,
                                isGuestMode = viewModel.isGuestMode,
                                onBack = { showAccountStatus = false },
                                onSetStrikes = viewModel::setCopyrightStrikes,
                            )

                            isExpanded && currentTab == MainTab.CHATS -> {
                                Box(modifier = Modifier.width(380.dp).fillMaxHeight()) {
                                    ChatsScreen(
                                        chatsState = filteredChatsState,
                                        selectedFolder = selectedFolder,
                                        searchQuery = searchQuery,
                                        activeChatId = activeChatId,
                                        isGuestMode = viewModel.isGuestMode,
                                        onSelectFolder = viewModel::selectFolder,
                                        onSearchQueryChange = viewModel::updateSearchQuery,
                                        onOpenChat = {
                                            showChatInfo = false
                                            viewModel.openChat(it.id)
                                        },
                                        onTogglePin = viewModel::togglePin,
                                        onToggleMute = viewModel::toggleMute,
                                        onDeleteChat = { viewModel.deleteChat(it.id) },
                                        onNewChatClick = { newChatSheetType = ChatType.DIRECT },
                                        onOpenAccountSettings = { currentTab = MainTab.SETTINGS },
                                    )
                                }
                                VerticalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    if (activeChat != null && showChatInfo) {
                                        ChatInfoScreen(
                                            chat = activeChat,
                                            messages = activeMessages,
                                            onBack = { showChatInfo = false },
                                            onToggleMute = { viewModel.toggleMute(activeChat) },
                                            onTogglePin = { viewModel.togglePin(activeChat) },
                                            onAddStory = { showUploadMediaSheet = true },
                                            onUpdateDetails = { title, sub, photoUrl, invite, members, admins ->
                                                viewModel.updateChatDetails(activeChat.id, title, sub, photoUrl, invite, members, admins)
                                            },
                                            onDeleteChat = {
                                                showChatInfo = false
                                                viewModel.deleteChat(activeChat.id)
                                            },
                                            onNotify = viewModel::showToast,
                                        )
                                    } else if (activeChat != null) {
                                        ChatDetailScreen(
                                            chat = activeChat,
                                            messagesState = messagesState,
                                            showBackButton = false,
                                            onBack = viewModel::closeChat,
                                            onSendMessage = { text, reply, mediaUrl, mediaType ->
                                                viewModel.sendMessage(activeChat.id, text, reply, mediaUrl, mediaType)
                                            },
                                            onEditMessage = { id, newText -> viewModel.editMessage(activeChat.id, id, newText) },
                                            onDeleteMessage = { id -> viewModel.deleteMessage(activeChat.id, id) },
                                            onReactMessage = { id, emoji -> viewModel.toggleReaction(activeChat.id, id, emoji) },
                                            onTogglePin = { viewModel.togglePin(activeChat) },
                                            onToggleMute = { viewModel.toggleMute(activeChat) },
                                            onDeleteChat = { viewModel.deleteChat(activeChat.id) },
                                            onOpenChatInfo = { showChatInfo = true },
                                            onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                                        )
                                    } else {
                                        EmptyDetailPane()
                                    }
                                }
                            }

                            activeChat != null && showChatInfo -> ChatInfoScreen(
                                chat = activeChat,
                                messages = activeMessages,
                                onBack = { showChatInfo = false },
                                onToggleMute = { viewModel.toggleMute(activeChat) },
                                onTogglePin = { viewModel.togglePin(activeChat) },
                                onAddStory = { showUploadMediaSheet = true },
                                onUpdateDetails = { title, sub, photoUrl, invite, members, admins ->
                                    viewModel.updateChatDetails(activeChat.id, title, sub, photoUrl, invite, members, admins)
                                },
                                onDeleteChat = {
                                    showChatInfo = false
                                    viewModel.deleteChat(activeChat.id)
                                },
                                onNotify = viewModel::showToast,
                            )

                            activeChat != null -> ChatDetailScreen(
                                chat = activeChat,
                                messagesState = messagesState,
                                showBackButton = true,
                                onBack = {
                                    showChatInfo = false
                                    viewModel.closeChat()
                                },
                                onSendMessage = { text, reply, mediaUrl, mediaType ->
                                    viewModel.sendMessage(activeChat.id, text, reply, mediaUrl, mediaType)
                                },
                                onEditMessage = { id, newText -> viewModel.editMessage(activeChat.id, id, newText) },
                                onDeleteMessage = { id -> viewModel.deleteMessage(activeChat.id, id) },
                                onReactMessage = { id, emoji -> viewModel.toggleReaction(activeChat.id, id, emoji) },
                                onTogglePin = { viewModel.togglePin(activeChat) },
                                onToggleMute = { viewModel.toggleMute(activeChat) },
                                onDeleteChat = { viewModel.deleteChat(activeChat.id) },
                                onOpenChatInfo = { showChatInfo = true },
                                onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            )

                            else -> {
                                val bottomOverlayPad = if (!isMediumOrExpanded) 78.dp else 0.dp
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(bottom = if (currentTab == MainTab.PROFILE) 0.dp else bottomOverlayPad)
                                ) {
                                    when (currentTab) {
                                        MainTab.CHATS -> ChatsScreen(
                                            chatsState = filteredChatsState,
                                            selectedFolder = selectedFolder,
                                            searchQuery = searchQuery,
                                            activeChatId = activeChatId,
                                            isGuestMode = viewModel.isGuestMode,
                                            onSelectFolder = viewModel::selectFolder,
                                            onSearchQueryChange = viewModel::updateSearchQuery,
                                            onOpenChat = {
                                                showChatInfo = false
                                                viewModel.openChat(it.id)
                                            },
                                            onTogglePin = viewModel::togglePin,
                                            onToggleMute = viewModel::toggleMute,
                                            onDeleteChat = { viewModel.deleteChat(it.id) },
                                            onNewChatClick = { newChatSheetType = ChatType.DIRECT },
                                            onOpenAccountSettings = { currentTab = MainTab.SETTINGS },
                                        )

                                        MainTab.CONTACTS -> ContactsScreen(
                                            onContactClick = { contact ->
                                                viewModel.openOrCreateContactChat(
                                                    name = contact.name,
                                                    handle = contact.handle,
                                                    avatarColorHex = contact.avatarColorHex,
                                                )
                                                currentTab = MainTab.CHATS
                                            },
                                            onCreateGroupClick = { newChatSheetType = ChatType.GROUP },
                                            onCreateChannelClick = { newChatSheetType = ChatType.CHANNEL },
                                            onSavedMessagesClick = {
                                                viewModel.openSavedMessages()
                                                currentTab = MainTab.CHATS
                                            },
                                        )

                                        MainTab.SETTINGS -> SettingsScreen(
                                            profile = profile,
                                            isGuestMode = viewModel.isGuestMode,
                                            darkModeEnabled = darkModeEnabled,
                                            notificationsEnabled = notificationsEnabled,
                                            onToggleDarkMode = viewModel::setDarkMode,
                                            onToggleNotifications = viewModel::setNotifications,
                                            onUpdateProfile = viewModel::updateProfile,
                                            onOpenSavedMessages = {
                                                viewModel.openSavedMessages()
                                                currentTab = MainTab.CHATS
                                            },
                                            onOpenAccountStatus = { showAccountStatus = true },
                                            onGoogleAuthSuccess = onGoogleAuthSuccess,
                                            onGoogleAuthError = { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            },
                                            onSignOutOrExitGuest = onSignOutOrExitGuest,
                                        )

                                        MainTab.PROFILE -> ProfileScreen(
                                            profile = profile,
                                            linkedChannel = linkedChannel,
                                            postsState = postsState,
                                            isGuestMode = viewModel.isGuestMode,
                                            onUpdateProfilePhoto = viewModel::updateProfilePhoto,
                                            onUpdateProfile = viewModel::updateProfile,
                                            onOpenSettings = { currentTab = MainTab.SETTINGS },
                                            onOpenAccountStatus = { showAccountStatus = true },
                                            onOpenChannel = { ch ->
                                                showChatInfo = false
                                                viewModel.openChat(ch.id)
                                                currentTab = MainTab.CHATS
                                            },
                                            onCreateChannel = { newChatSheetType = ChatType.CHANNEL },
                                            onOpenUploadMedia = { showUploadMediaSheet = true },
                                            onTogglePostArchived = viewModel::togglePostArchived,
                                            onDeletePost = viewModel::deletePost,
                                            onNotify = viewModel::showToast,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Pill 4-Tab Bottom Navigation Bar
                if (showFloatingBottomBar) {
                    FloatingTelegramBottomBar(
                        currentTab = currentTab,
                        unreadChatsCount = totalUnreadCount,
                        profileName = profile?.displayName ?: if (viewModel.isGuestMode) "Guest" else "Profile",
                        profilePhotoUrl = profile?.photoUrl.orEmpty(),
                        isGuestMode = viewModel.isGuestMode,
                        onTabSelected = { currentTab = it },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        }
    }

    val sheetType = newChatSheetType
    if (sheetType != null) {
        NewChatSheet(
            initialType = sheetType,
            onDismiss = { newChatSheetType = null },
            onCreate = { title, subtitle, type, colorHex, photoUrl, firstMessage ->
                viewModel.createAndOpenChat(title, subtitle, type, colorHex, photoUrl, firstMessage)
                newChatSheetType = null
                currentTab = MainTab.CHATS
            },
            onError = viewModel::showToast,
        )
    }

    if (showUploadMediaSheet) {
        UploadMediaSheet(
            onDismiss = { showUploadMediaSheet = false },
            onUpload = { title, description, mediaUrl, mediaType, archived ->
                viewModel.uploadPost(title, description, mediaUrl, mediaType, archived) {
                    showUploadMediaSheet = false
                }
            },
            onError = viewModel::showToast,
        )
    }
}

@Composable
private fun FloatingTelegramBottomBar(
    currentTab: MainTab,
    unreadChatsCount: Int,
    profileName: String,
    profilePhotoUrl: String,
    isGuestMode: Boolean,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = LocalTelegramColors.current
    val pillBg = if (extras.isDark) Color(0xF01C2836) else Color(0xF5FFFFFF)
    val activePillBg = if (extras.isDark) Color(0xFF283A4E) else Color(0xFFE7EFF6)

    Surface(
        shape = CircleShape,
        color = pillBg,
        shadowElevation = 10.dp,
        tonalElevation = 4.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainTab.entries.forEach { tab ->
                val selected = currentTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (selected) activePillBg else Color.Transparent)
                        .clickable { onTabSelected(tab) }
                        .padding(vertical = 8.dp)
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(contentAlignment = Alignment.Center) {
                            when (tab) {
                                MainTab.CHATS -> Icon(
                                    imageVector = if (selected) Icons.AutoMirrored.Rounded.Chat else Icons.AutoMirrored.Outlined.Chat,
                                    contentDescription = tab.label,
                                    tint = if (selected) TelegramBlue else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(23.dp),
                                )
                                MainTab.CONTACTS -> Icon(
                                    imageVector = if (selected) Icons.Rounded.Contacts else Icons.Outlined.Contacts,
                                    contentDescription = tab.label,
                                    tint = if (selected) TelegramBlue else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(23.dp),
                                )
                                MainTab.SETTINGS -> Icon(
                                    imageVector = if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings,
                                    contentDescription = tab.label,
                                    tint = if (selected) TelegramBlue else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(23.dp),
                                )
                                MainTab.PROFILE -> TelegramAvatar(
                                    title = profileName,
                                    colorHex = if (isGuestMode) 0xFF5C6BC0 else 0xFF2AABEE,
                                    size = 24.dp,
                                    photoUrl = profilePhotoUrl,
                                )
                            }

                            if (tab == MainTab.CHATS && unreadChatsCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 8.dp, y = (-5).dp)
                                        .clip(CircleShape)
                                        .background(TelegramBlue)
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (unreadChatsCount > 99) "99+" else unreadChatsCount.toString(),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp,
                            ),
                            color = if (selected) TelegramBlue else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyDetailPane() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Chat,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp),
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Select a chat to start messaging",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
