package com.example

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOutFromGoogle
import com.example.data.FirestoreChatRepository
import com.example.data.GuestChatRepository
import com.example.data.PreferencesManager
import com.example.data.SessionMode
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.TelegramApp
import com.example.ui.theme.TelegramTheme
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TelegramRoot()
        }
    }
}

@Composable
private fun TelegramRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember(context) { PreferencesManager(context.applicationContext) }
    val credentialManager = remember(context) {
        try {
            CredentialManager.create(context)
        } catch (e: Exception) {
            Log.w("MainActivity", "CredentialManager unavailable: ${e.message}")
            null
        }
    }
    val firebaseAuth = remember {
        try {
            Firebase.auth
        } catch (e: Exception) {
            Log.w("MainActivity", "FirebaseAuth unavailable: ${e.message}")
            null
        }
    }

    val darkModeEnabled by prefs.darkModeFlow.collectAsStateWithLifecycle(initialValue = false)
    val notificationsEnabled by prefs.notificationsFlow.collectAsStateWithLifecycle(initialValue = true)
    val guestModePersisted by prefs.guestModeFlow.collectAsStateWithLifecycle(initialValue = false)

    var firebaseUser by remember { mutableStateOf(firebaseAuth?.currentUser) }
    var guestModeActive by remember { mutableStateOf(false) }

    LaunchedEffect(guestModePersisted) {
        if (guestModePersisted && firebaseUser == null) {
            guestModeActive = true
        }
    }

    DisposableEffect(firebaseAuth) {
        if (firebaseAuth == null) return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { auth ->
            firebaseUser = auth.currentUser
            if (auth.currentUser != null) {
                guestModeActive = false
            }
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose { firebaseAuth.removeAuthStateListener(listener) }
    }

    // Attempt silent Google sign-in once on cold start when neither signed in nor in Guest Mode
    LaunchedEffect(firebaseAuth) {
        if (firebaseAuth != null && firebaseAuth.currentUser == null && !guestModePersisted) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { firebaseUser = firebaseAuth.currentUser },
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    val sessionMode: SessionMode = when {
        firebaseUser != null -> SessionMode.SignedIn(firebaseUser!!.uid)
        guestModeActive -> SessionMode.Guest
        else -> SessionMode.SignedOut
    }

    TelegramTheme(darkTheme = darkModeEnabled) {
        Surface(modifier = Modifier.fillMaxSize()) {
            when (sessionMode) {
                SessionMode.SignedOut -> AuthScreen(
                    onGoogleAuthSuccess = {
                        scope.launch { prefs.setGuestMode(false) }
                        guestModeActive = false
                        firebaseUser = firebaseAuth?.currentUser
                    },
                    onContinueAsGuest = {
                        guestModeActive = true
                        scope.launch { prefs.setGuestMode(true) }
                    },
                )

                SessionMode.Guest -> key("guest_session") {
                    val guestViewModel: MainViewModel = viewModel(
                        key = "guest_session",
                        factory = viewModelFactory {
                            initializer {
                                MainViewModel(
                                    repository = GuestChatRepository(),
                                    defaultDisplayName = "Guest User",
                                    defaultEmail = "",
                                    defaultPhotoUrl = "",
                                    initialDarkMode = darkModeEnabled,
                                    onPersistDarkMode = { prefs.setDarkMode(it) },
                                    onPersistNotifications = { prefs.setNotifications(it) },
                                )
                            }
                        }
                    )
                    TelegramApp(
                        viewModel = guestViewModel,
                        darkModeEnabled = darkModeEnabled,
                        notificationsEnabled = notificationsEnabled,
                        onGoogleAuthSuccess = {
                            scope.launch { prefs.setGuestMode(false) }
                            guestModeActive = false
                            firebaseUser = firebaseAuth?.currentUser
                        },
                        onSignOutOrExitGuest = {
                            guestModeActive = false
                            scope.launch { prefs.setGuestMode(false) }
                        },
                    )
                }

                is SessionMode.SignedIn -> {
                    val uid = sessionMode.uid
                    val user = firebaseUser
                    key(uid) {
                        val cloudViewModel: MainViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY]) {
                                        "APPLICATION_KEY missing from CreationExtras"
                                    }
                                    val databaseId = app.getString(R.string.firestore_database_id)
                                    val db = FirebaseFirestore.getInstance(databaseId)
                                    MainViewModel(
                                        repository = FirestoreChatRepository(db = db, currentUserId = uid),
                                        defaultDisplayName = user?.displayName.orEmpty().ifBlank { "Telegram User" },
                                        defaultEmail = user?.email.orEmpty(),
                                        defaultPhotoUrl = user?.photoUrl?.toString().orEmpty(),
                                        initialDarkMode = darkModeEnabled,
                                        onPersistDarkMode = { prefs.setDarkMode(it) },
                                        onPersistNotifications = { prefs.setNotifications(it) },
                                    )
                                }
                            }
                        )
                        TelegramApp(
                            viewModel = cloudViewModel,
                            darkModeEnabled = darkModeEnabled,
                            notificationsEnabled = notificationsEnabled,
                            onGoogleAuthSuccess = {},
                            onSignOutOrExitGuest = {
                                signOutFromGoogle(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onComplete = {
                                        guestModeActive = false
                                        firebaseUser = null
                                        scope.launch { prefs.setGuestMode(false) }
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}
