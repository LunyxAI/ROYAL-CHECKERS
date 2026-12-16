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
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.onGoogleSignInClicked
import com.example.data.auth.signOutFromGoogle
import com.example.data.model.AccountType
import com.example.data.model.UserProfile
import com.example.data.repository.AccountRepository
import com.example.ui.account.AccountViewModel
import com.example.ui.account.ProfileUiState
import com.example.ui.auth.NicknameSetupScreen
import com.example.ui.common.ComingSoonScreen
import com.example.ui.menu.MenuScreen
import com.example.ui.menu.Screen
import com.example.ui.modes.ChampionshipScreen
import com.example.ui.modes.PlayOnlineScreen
import com.example.ui.modes.TrainingScreen
import com.example.ui.settings.DeleteAccountScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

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
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Menu) }

    // Unauthenticated local fallback preferences
    var localSound by remember { mutableStateOf(true) }
    var localVibration by remember { mutableStateOf(true) }
    var localNotifications by remember { mutableStateOf(false) }

    var isSigningIn by remember { mutableStateOf(false) }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }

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
        // Unauthenticated session: No Firestore queries or AccountViewModel instantiated
        RenderNavigationScreens(
            currentScreen = currentScreen,
            userProfile = null,
            soundEnabled = localSound,
            vibrationEnabled = localVibration,
            notificationsEnabled = localNotifications,
            isSigningIn = isSigningIn,
            authErrorMessage = authErrorMessage,
            onDismissAuthError = { authErrorMessage = null },
            onGoogleSignInClick = startGoogleSignIn,
            onSettingsChanged = { sound, vibration, notifications ->
                localSound = sound
                localVibration = vibration
                localNotifications = notifications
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
                key = uid,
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
                    RenderNavigationScreens(
                        currentScreen = currentScreen,
                        userProfile = profile,
                        soundEnabled = profile.soundEnabled,
                        vibrationEnabled = profile.vibrationEnabled,
                        notificationsEnabled = profile.notificationsEnabled,
                        isSigningIn = false,
                        authErrorMessage = actionError,
                        onDismissAuthError = { accountViewModel.clearActionError() },
                        onGoogleSignInClick = { },
                        onSettingsChanged = { sound, vibration, notifications ->
                            accountViewModel.updateSettings(sound, vibration, notifications)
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
    soundEnabled: Boolean,
    vibrationEnabled: Boolean,
    notificationsEnabled: Boolean,
    isSigningIn: Boolean,
    authErrorMessage: String?,
    onDismissAuthError: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onSettingsChanged: (Boolean, Boolean, Boolean) -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: suspend (String?) -> Result<Unit>,
    onAccountDeleted: () -> Unit,
    onNavigate: (Screen) -> Unit,
) {
    when (currentScreen) {
        is Screen.Menu -> MenuScreen(
            userProfile = userProfile,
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
            vibrationEnabled = vibrationEnabled,
            notificationsEnabled = notificationsEnabled,
            onSettingsChanged = onSettingsChanged,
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
