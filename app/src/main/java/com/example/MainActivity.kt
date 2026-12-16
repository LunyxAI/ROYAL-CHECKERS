package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.AudioManager
import com.example.audio.AudioPreferencesStore
import com.example.audio.LocalAudioPreferences
import com.example.audio.MusicTrack
import com.example.audio.SfxEvent
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.onGoogleSignInClicked
import com.example.data.auth.signOutFromGoogle
import com.example.data.model.AccountType
import com.example.data.model.UserProfile
import com.example.data.remote.ServerAuthorityClient
import com.example.data.repository.AccountRepository
import com.example.data.repository.SocialRepository
import com.example.ui.account.AccountViewModel
import com.example.ui.account.GameHubViewModel
import com.example.ui.account.ProfileUiState
import com.example.ui.auth.NicknameSetupScreen
import com.example.ui.common.ComingSoonScreen
import com.example.ui.friends.FriendsScreen
import com.example.ui.menu.MenuScreen
import com.example.ui.menu.Screen
import com.example.ui.modes.ChampionshipScreen
import com.example.ui.modes.PlayOnlineScreen
import com.example.ui.modes.TrainingScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.roulette.RouletteScreen
import com.example.ui.settings.DeleteAccountScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.store.StoreScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.vault.VaultScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AudioManager.init(this)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                RoyalCheckersApp()
            }
        }
    }
}

@Composable
fun RoyalCheckersApp(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val audioPrefsStore = remember(context) { AudioPreferencesStore(context) }
    val localPrefs by audioPrefsStore.preferencesFlow.collectAsStateWithLifecycle(
        initialValue = LocalAudioPreferences()
    )

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Menu) }

    var isSigningIn by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }

    // Background / foreground lifecycle handling for background music
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> AudioManager.onAppForeground()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> AudioManager.onAppBackground()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Menu transition SFX and non-overlapping Lobby music loop
    var hasNavigatedOnce by remember { mutableStateOf(false) }
    LaunchedEffect(currentScreen) {
        if (hasNavigatedOnce) {
            AudioManager.playSfx(SfxEvent.MENU_TRANSITION)
        } else {
            hasNavigatedOnce = true
        }
        AudioManager.playMusic(MusicTrack.LOBBY_LOOP, fadeIn = true)
    }

    // Attempt silent Google Auto-Sign-In once on cold launch if unauthenticated
    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { },
                onUnauthenticated = { },
                scope = scope,
            )
        }
    }

    val startGoogleSignIn: () -> Unit = {
        isSigningIn = true
        authErrorMessage = null
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isSigningIn = false
                authErrorMessage = null
            },
            onAuthError = { msg ->
                isSigningIn = false
                authErrorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isSigningIn = false
            },
        )
    }

    val user = currentUser
    if (user == null) {
        LaunchedEffect(
            localPrefs.sfxEnabled,
            localPrefs.musicEnabled,
            localPrefs.sfxVolume,
            localPrefs.musicVolume,
        ) {
            AudioManager.applySettings(
                sfxEnabled = localPrefs.sfxEnabled,
                musicEnabled = localPrefs.musicEnabled,
                sfxVolume = localPrefs.sfxVolume,
                musicVolume = localPrefs.musicVolume,
            )
        }

        // Unauthenticated session: No Firestore queries or AccountViewModel instantiated
        RenderNavigationScreens(
            currentScreen = currentScreen,
            userProfile = null,
            hubViewModel = null,
            soundEnabled = localPrefs.sfxEnabled,
            musicEnabled = localPrefs.musicEnabled,
            sfxVolume = localPrefs.sfxVolume,
            musicVolume = localPrefs.musicVolume,
            vibrationEnabled = localPrefs.vibrationEnabled,
            notificationsEnabled = localPrefs.notificationsEnabled,
            isSigningIn = isSigningIn,
            authErrorMessage = authErrorMessage,
            onDismissAuthError = { authErrorMessage = null },
            onGoogleSignInClick = startGoogleSignIn,
            onSettingsChanged = { sound, music, sfxVol, musicVol, vibration, notifications ->
                AudioManager.applySettings(sound, music, sfxVol, musicVol)
                scope.launch {
                    audioPrefsStore.saveSettings(
                        sfxEnabled = sound,
                        musicEnabled = music,
                        sfxVolume = sfxVol,
                        musicVolume = musicVol,
                        vibrationEnabled = vibration,
                        notificationsEnabled = notifications,
                    )
                }
            },
            onLiveAudioPreview = { sound, music, sfxVol, musicVol ->
                AudioManager.applySettings(sound, music, sfxVol, musicVol)
            },
            onSignOut = { },
            onDeleteAccount = { Result.failure(IllegalStateException("Não autenticado")) },
            onAccountDeleted = { currentScreen = Screen.Menu },
            onNavigate = { currentScreen = it },
        )
    } else {
        val uid = user.uid
        key(uid) {
            val accountViewModel: AccountViewModel = viewModel(
                key = "acc_$uid",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        AccountViewModel(AccountRepository(db, auth), uid)
                    }
                },
            )

            val hubViewModel: GameHubViewModel = viewModel(
                key = "hub_$uid",
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        GameHubViewModel(
                            accountRepository = AccountRepository(db, auth),
                            socialRepository = SocialRepository(db, auth),
                            serverClient = ServerAuthorityClient(auth),
                            currentUserId = uid,
                        )
                    }
                },
            )

            val profileState by accountViewModel.profileState.collectAsStateWithLifecycle()
            val isSavingProfile by accountViewModel.isSavingProfile.collectAsStateWithLifecycle()
            val actionError by accountViewModel.actionError.collectAsStateWithLifecycle()

            when (val state = profileState) {
                is ProfileUiState.Loading -> {
                    RoyalLoadingScreen()
                }
                is ProfileUiState.NeedsOnboarding -> {
                    NicknameSetupScreen(
                        isSaving = isSavingProfile,
                        serverError = actionError,
                        onConfirmNickname = { nickname ->
                            val accountType = if (user.isAnonymous) AccountType.GUEST else AccountType.GOOGLE
                            accountViewModel.submitNickname(nickname, accountType)
                        },
                        onSignOutCancel = {
                            signOutFromGoogle(credentialManager, scope) {
                                currentScreen = Screen.Menu
                            }
                        },
                    )
                }
                is ProfileUiState.Error -> {
                    RoyalProfileErrorScreen(
                        message = state.message,
                        onSignOut = {
                            signOutFromGoogle(credentialManager, scope) {
                                currentScreen = Screen.Menu
                            }
                        },
                    )
                }
                is ProfileUiState.Ready -> {
                    val profile = state.profile
                    LaunchedEffect(
                        profile.soundEnabled,
                        profile.musicEnabled,
                        profile.sfxVolume,
                        profile.musicVolume,
                    ) {
                        val sfxVol = profile.sfxVolume.toFloat().coerceIn(0f, 1f)
                        val musicVol = profile.musicVolume.toFloat().coerceIn(0f, 1f)
                        AudioManager.applySettings(
                            sfxEnabled = profile.soundEnabled,
                            musicEnabled = profile.musicEnabled,
                            sfxVolume = sfxVol,
                            musicVolume = musicVol,
                        )
                        audioPrefsStore.saveSettings(
                            sfxEnabled = profile.soundEnabled,
                            musicEnabled = profile.musicEnabled,
                            sfxVolume = sfxVol,
                            musicVolume = musicVol,
                            vibrationEnabled = profile.vibrationEnabled,
                            notificationsEnabled = profile.notificationsEnabled,
                        )
                    }

                    RenderNavigationScreens(
                        currentScreen = currentScreen,
                        userProfile = profile,
                        hubViewModel = hubViewModel,
                        soundEnabled = profile.soundEnabled,
                        musicEnabled = profile.musicEnabled,
                        sfxVolume = profile.sfxVolume.toFloat().coerceIn(0f, 1f),
                        musicVolume = profile.musicVolume.toFloat().coerceIn(0f, 1f),
                        vibrationEnabled = profile.vibrationEnabled,
                        notificationsEnabled = profile.notificationsEnabled,
                        isSigningIn = false,
                        authErrorMessage = actionError,
                        onDismissAuthError = { accountViewModel.clearActionError() },
                        onGoogleSignInClick = { },
                        onSettingsChanged = { sound, music, sfxVol, musicVol, vibration, notifications ->
                            AudioManager.applySettings(sound, music, sfxVol, musicVol)
                            accountViewModel.updateSettings(
                                soundEnabled = sound,
                                musicEnabled = music,
                                sfxVolume = sfxVol,
                                musicVolume = musicVol,
                                vibrationEnabled = vibration,
                                notificationsEnabled = notifications,
                            )
                            scope.launch {
                                audioPrefsStore.saveSettings(
                                    sfxEnabled = sound,
                                    musicEnabled = music,
                                    sfxVolume = sfxVol,
                                    musicVolume = musicVol,
                                    vibrationEnabled = vibration,
                                    notificationsEnabled = notifications,
                                )
                            }
                        },
                        onLiveAudioPreview = { sound, music, sfxVol, musicVol ->
                            AudioManager.applySettings(sound, music, sfxVol, musicVol)
                        },
                        onSignOut = {
                            signOutFromGoogle(credentialManager, scope) {
                                currentScreen = Screen.Menu
                            }
                        },
                        onDeleteAccount = { knownPublicId ->
                            accountViewModel.deleteAccountPermanently(knownPublicId)
                        },
                        onAccountDeleted = {
                            currentScreen = Screen.Menu
                        },
                        onNavigate = { currentScreen = it },
                    )
                }
            }
        }
    }
}

@Composable
private fun RenderNavigationScreens(
    currentScreen: Screen,
    userProfile: UserProfile?,
    hubViewModel: GameHubViewModel?,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    sfxVolume: Float,
    musicVolume: Float,
    vibrationEnabled: Boolean,
    notificationsEnabled: Boolean,
    isSigningIn: Boolean,
    authErrorMessage: String?,
    onDismissAuthError: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onSettingsChanged: (Boolean, Boolean, Float, Float, Boolean, Boolean) -> Unit,
    onLiveAudioPreview: (Boolean, Boolean, Float, Float) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: suspend (String?) -> Result<Unit>,
    onAccountDeleted: () -> Unit,
    onNavigate: (Screen) -> Unit,
) {
    val inventory by (hubViewModel?.inventory?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList()) })
    val rouletteLogs by (hubViewModel?.rouletteLogs?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList()) })
    val achievements by (hubViewModel?.achievements?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList()) })
    val friends by (hubViewModel?.friends?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList()) })
    val incomingRequests by (hubViewModel?.incomingRequests?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList()) })
    val outgoingRequests by (hubViewModel?.outgoingRequests?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList()) })
    val recentOpponents by (hubViewModel?.recentOpponents?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList()) })
    val searchResults by (hubViewModel?.searchResults?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(emptyList()) })
    val inspectedPlayer by (hubViewModel?.inspectedPlayer?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) })
    val isSearching by (hubViewModel?.isSearching?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) })
    val isBusy by (hubViewModel?.isBusy?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(false) })
    val hubFeedback by (hubViewModel?.feedbackMessage?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) })
    val lastRouletteResult by (hubViewModel?.lastRouletteResult?.collectAsStateWithLifecycle() ?: remember { mutableStateOf(null) })

    when (currentScreen) {
        is Screen.Menu -> MenuScreen(
            userProfile = userProfile,
            pendingFriendRequestsCount = incomingRequests.size,
            isSigningIn = isSigningIn,
            authErrorMessage = authErrorMessage,
            onDismissAuthError = onDismissAuthError,
            onGoogleSignInClick = onGoogleSignInClick,
            onNavigate = onNavigate,
        )
        is Screen.PlayOnline -> PlayOnlineScreen(
            onSelectQuickMatch = { onNavigate(Screen.ComingSoon("Partida Rápida", Screen.PlayOnline)) },
            onSelectPlayWithFriend = { onNavigate(Screen.ComingSoon("Jogar com Amigo", Screen.PlayOnline)) },
            onBack = { onNavigate(Screen.Menu) },
        )
        is Screen.Championship -> ChampionshipScreen(
            onOpenComingSoon = { title -> onNavigate(Screen.ComingSoon(title, Screen.Championship)) },
            onBack = { onNavigate(Screen.Menu) },
        )
        is Screen.Training -> TrainingScreen(
            onOpenComingSoon = { title -> onNavigate(Screen.ComingSoon(title, Screen.Training)) },
            onBack = { onNavigate(Screen.Menu) },
        )
        is Screen.ComingSoon -> ComingSoonScreen(
            featureTitle = currentScreen.featureTitle,
            onBack = { onNavigate(currentScreen.returnTo) },
        )
        is Screen.Settings -> SettingsScreen(
            userProfile = userProfile,
            soundEnabled = soundEnabled,
            musicEnabled = musicEnabled,
            sfxVolume = sfxVolume,
            musicVolume = musicVolume,
            vibrationEnabled = vibrationEnabled,
            notificationsEnabled = notificationsEnabled,
            onSettingsChanged = onSettingsChanged,
            onLiveAudioPreview = onLiveAudioPreview,
            onSignOut = onSignOut,
            onRequestDeleteAccount = { onNavigate(Screen.DeleteAccount) },
            onBack = { onNavigate(Screen.Menu) },
        )
        is Screen.DeleteAccount -> {
            if (userProfile != null) {
                DeleteAccountScreen(
                    nickname = userProfile.nickname,
                    publicId = userProfile.publicId,
                    onDeleteAccount = onDeleteAccount,
                    onAccountDeleted = onAccountDeleted,
                    onBack = { onNavigate(Screen.Settings) },
                )
            } else {
                MenuScreen(
                    userProfile = null,
                    isSigningIn = isSigningIn,
                    authErrorMessage = authErrorMessage,
                    onDismissAuthError = onDismissAuthError,
                    onGoogleSignInClick = onGoogleSignInClick,
                    onNavigate = onNavigate,
                )
            }
        }
        is Screen.Profile -> {
            if (userProfile != null && hubViewModel != null) {
                ProfileScreen(
                    profile = userProfile,
                    inventory = inventory,
                    achievements = achievements,
                    isBusy = isBusy,
                    feedbackMessage = hubFeedback,
                    onClearFeedback = { hubViewModel.clearFeedback() },
                    onSelectDefaultAvatar = { path -> hubViewModel.selectDefaultAvatar(path) },
                    onOpenVault = { onNavigate(Screen.Vault) },
                    onBack = { onNavigate(Screen.Menu) },
                )
            } else {
                onNavigate(Screen.Menu)
            }
        }
        is Screen.Vault -> {
            if (userProfile != null && hubViewModel != null) {
                VaultScreen(
                    profile = userProfile,
                    inventory = inventory,
                    isBusy = isBusy,
                    feedbackMessage = hubFeedback,
                    onClearFeedback = { hubViewModel.clearFeedback() },
                    onEquipSkin = { skinId -> hubViewModel.equipSkin(skinId) },
                    onOpenStore = { onNavigate(Screen.Store) },
                    onOpenRoulette = { onNavigate(Screen.Roulette) },
                    onBack = { onNavigate(Screen.Menu) },
                )
            } else {
                onNavigate(Screen.Menu)
            }
        }
        is Screen.Friends -> {
            if (userProfile != null && hubViewModel != null) {
                FriendsScreen(
                    myProfile = userProfile,
                    friends = friends,
                    incomingRequests = incomingRequests,
                    outgoingRequests = outgoingRequests,
                    recentOpponents = recentOpponents,
                    searchResults = searchResults,
                    inspectedPlayer = inspectedPlayer,
                    isSearching = isSearching,
                    isBusy = isBusy,
                    feedbackMessage = hubFeedback,
                    onClearFeedback = { hubViewModel.clearFeedback() },
                    onSearchPlayers = { q -> hubViewModel.searchPlayers(q) },
                    onSendRequest = { target -> hubViewModel.sendFriendRequest(userProfile, target) },
                    onAcceptRequest = { req -> hubViewModel.acceptFriendRequest(req, userProfile) },
                    onDeclineRequest = { reqId -> hubViewModel.declineFriendRequest(reqId) },
                    onRemoveFriend = { fUid, fNick -> hubViewModel.removeFriend(fUid, fNick) },
                    onInspectPlayer = { targetUid -> hubViewModel.inspectPublicPlayer(targetUid) },
                    onDismissInspect = { hubViewModel.clearInspectedPlayer() },
                    onInviteComingSoon = { onNavigate(Screen.ComingSoon("Convite de Partida", Screen.Friends)) },
                    onBack = { onNavigate(Screen.Menu) },
                )
            } else {
                onNavigate(Screen.Menu)
            }
        }
        is Screen.Store -> {
            if (userProfile != null && hubViewModel != null) {
                StoreScreen(
                    profile = userProfile,
                    inventory = inventory,
                    isBusy = isBusy,
                    feedbackMessage = hubFeedback,
                    onClearFeedback = { hubViewModel.clearFeedback() },
                    onPurchaseOffer = { offerId -> hubViewModel.purchaseStoreOffer(offerId) },
                    onOpenVault = { onNavigate(Screen.Vault) },
                    onBack = { onNavigate(Screen.Menu) },
                )
            } else {
                onNavigate(Screen.Menu)
            }
        }
        is Screen.Roulette -> {
            if (userProfile != null && hubViewModel != null) {
                RouletteScreen(
                    profile = userProfile,
                    spinLogs = rouletteLogs,
                    lastResult = lastRouletteResult,
                    isBusy = isBusy,
                    feedbackMessage = hubFeedback,
                    onClearFeedback = { hubViewModel.clearFeedback() },
                    onClearLastResult = { hubViewModel.clearLastRouletteResult() },
                    onSpinRoulette = { hubViewModel.spinRoulette() },
                    onBack = { onNavigate(Screen.Menu) },
                )
            } else {
                onNavigate(Screen.Menu)
            }
        }
    }
}

@Composable
private fun RoyalLoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1E140A), Color(0xFF2C1D11), Color(0xFF3E2723))
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Color(0xFFD4A373))
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Carregando perfil Royal Checkers...",
                color = Color(0xFFF4E8D1),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun RoyalProfileErrorScreen(
    message: String,
    onSignOut: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF1E140A), Color(0xFF2C1D11), Color(0xFF3E2723))
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF2C1D11),
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "Erro ao carregar conta",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF4E8D1),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD4A373),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD4A373),
                        contentColor = Color(0xFF1E140A),
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("SAIR DA CONTA", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
