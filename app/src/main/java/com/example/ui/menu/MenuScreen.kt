package com.example.ui.menu

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioManager
import com.example.audio.SfxEvent
import com.example.data.catalog.RoyalCatalog
import com.example.data.model.UserProfile
import com.example.ui.components.AssetImage
import com.example.ui.components.RoyalAssetButton
import com.example.ui.theme.AmberGold

sealed class Screen {
    data object Menu : Screen()
    data object PlayOnline : Screen()
    data object Championship : Screen()
    data object Training : Screen()
    data class ComingSoon(val featureTitle: String, val returnTo: Screen = Screen.Menu) : Screen()
    data object Settings : Screen()
    data object DeleteAccount : Screen()
    data object Profile : Screen()
    data object Vault : Screen()
    data object Friends : Screen()
    data object Store : Screen()
    data object Roulette : Screen()
}

@Composable
fun MenuScreen(
    userProfile: UserProfile?,
    pendingFriendRequestsCount: Int = 0,
    isSigningIn: Boolean,
    authErrorMessage: String?,
    onDismissAuthError: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onNavigate: (Screen) -> Unit,
) {
    var showGuestInfoDialog by remember { mutableStateOf(false) }
    var showSignInRequiredDialog by remember { mutableStateOf<String?>(null) }

    val navigateHubFeature: (Screen, String) -> Unit = { target, featureName ->
        if (userProfile != null) {
            onNavigate(target)
        } else {
            showSignInRequiredDialog = featureName
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AssetImage(
            assetPath = "backgrounds/bg_lobby_classic_wood.jpg",
            contentDescription = "Fundo do Menu Royal Checkers",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.60f),
                            Color.Black.copy(alpha = 0.22f),
                            Color.Black.copy(alpha = 0.82f),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Title + Clickable Player Profile Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (userProfile != null) {
                    TopPlayerProfileBadge(
                        profile = userProfile,
                        onClick = { onNavigate(Screen.Profile) },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Text(
                    text = "ROYAL CHECKERS",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFF4E8D1),
                    letterSpacing = 3.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "EDIÇÃO CLÁSSICA",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberGold,
                    letterSpacing = 2.sp,
                )
            }

            // Middle / Main Vertical Menu Stack
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (authErrorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF5A1E14).copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, Color(0xFFFF8A80).copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 2.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = authErrorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFDAD6),
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onDismissAuthError,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("OK", color = Color(0xFFF4E8D1))
                            }
                        }
                    }
                }

                if (userProfile == null) {
                    RoyalAssetButton(
                        text = if (isSigningIn) "CONECTANDO..." else "ENTRAR COM GOOGLE",
                        iconAsset = "ui/icons/ic_google.png",
                        enabled = !isSigningIn,
                        testTag = "btn_google_sign_in",
                        modifier = Modifier
                            .widthIn(min = 260.dp, max = 315.dp)
                            .fillMaxWidth(0.86f)
                            .height(50.dp),
                        onClick = onGoogleSignInClick,
                    )
                    RoyalAssetButton(
                        text = "JOGAR COMO CONVIDADO",
                        iconAsset = "ui/icons/ic_guest.png",
                        enabled = !isSigningIn,
                        testTag = "btn_play_guest",
                        modifier = Modifier
                            .widthIn(min = 260.dp, max = 315.dp)
                            .fillMaxWidth(0.86f)
                            .height(50.dp),
                        onClick = { showGuestInfoDialog = true },
                    )
                }

                // Highlighted JOGAR above JOGAR CAMPEONATO
                RoyalAssetButton(
                    text = "JOGAR",
                    iconAsset = "ui/icons/ic_checker_gold.png",
                    isPrimaryGold = true,
                    enabled = !isSigningIn,
                    testTag = "btn_play_main",
                    modifier = Modifier
                        .widthIn(min = 280.dp, max = 335.dp)
                        .fillMaxWidth(0.92f)
                        .height(64.dp),
                    onClick = { onNavigate(Screen.PlayOnline) },
                )

                RoyalAssetButton(
                    text = "JOGAR CAMPEONATO",
                    iconAsset = "ui/icons/ic_trophy.png",
                    enabled = !isSigningIn,
                    testTag = "btn_championship",
                    modifier = Modifier
                        .widthIn(min = 260.dp, max = 315.dp)
                        .fillMaxWidth(0.86f)
                        .height(50.dp),
                    onClick = { onNavigate(Screen.Championship) },
                )

                RoyalAssetButton(
                    text = "TREINAR",
                    iconAsset = "ui/icons/ic_train.png",
                    enabled = !isSigningIn,
                    testTag = "btn_training",
                    modifier = Modifier
                        .widthIn(min = 260.dp, max = 315.dp)
                        .fillMaxWidth(0.86f)
                        .height(50.dp),
                    onClick = { onNavigate(Screen.Training) },
                )

                RoyalAssetButton(
                    text = "CONFIGURAÇÕES",
                    iconAsset = "ui/icons/ic_settings.png",
                    enabled = !isSigningIn,
                    testTag = "btn_settings",
                    modifier = Modifier
                        .widthIn(min = 260.dp, max = 315.dp)
                        .fillMaxWidth(0.86f)
                        .height(50.dp),
                    onClick = { onNavigate(Screen.Settings) },
                )
            }

            // Discreet Secondary Bottom Navigation Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SecondaryLobbyTab(
                    label = "Cofre",
                    iconAsset = "ui/icons/ic_vault.png",
                    testTag = "nav_tab_vault",
                    modifier = Modifier.weight(1f),
                    onClick = { navigateHubFeature(Screen.Vault, "Cofre de Skins") },
                )
                SecondaryLobbyTab(
                    label = "Amigos",
                    iconAsset = "ui/icons/ic_friends.png",
                    badgeCount = pendingFriendRequestsCount,
                    testTag = "nav_tab_friends",
                    modifier = Modifier.weight(1f),
                    onClick = { navigateHubFeature(Screen.Friends, "Amigos") },
                )
                SecondaryLobbyTab(
                    label = "Loja",
                    iconAsset = "ui/icons/ic_store.png",
                    testTag = "nav_tab_store",
                    modifier = Modifier.weight(1f),
                    onClick = { navigateHubFeature(Screen.Store, "Loja Real") },
                )
                SecondaryLobbyTab(
                    label = "Roleta",
                    iconAsset = "ui/icons/ic_roulette.png",
                    testTag = "nav_tab_roulette",
                    modifier = Modifier.weight(1f),
                    onClick = { navigateHubFeature(Screen.Roulette, "Roleta Real") },
                )
            }
        }
    }

    if (showGuestInfoDialog) {
        AlertDialog(
            onDismissRequest = { showGuestInfoDialog = false },
            containerColor = Color(0xFF2C1D11),
            titleContentColor = Color(0xFFF4E8D1),
            textContentColor = Color(0xFFD4A373),
            title = {
                Text(
                    text = "MODO CONVIDADO",
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                )
            },
            text = {
                Text(
                    text = "O acesso com Firebase Authentication Anonymous depende da ativação manual do provedor \"Anônimo\" no Console do Firebase (Authentication > Sign-in method).\n\nEnquanto isso, você já pode entrar com sua conta Google para criar seu nickname, ID público único e acessar Cofre, Loja e Roleta."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGuestInfoDialog = false
                        onGoogleSignInClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD4A373),
                        contentColor = Color(0xFF1E140A),
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("ENTRAR COM GOOGLE", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showGuestInfoDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("FECHAR", color = Color(0xFFF4E8D1))
                }
            },
        )
    }

    if (showSignInRequiredDialog != null) {
        AlertDialog(
            onDismissRequest = { showSignInRequiredDialog = null },
            containerColor = Color(0xFF2C1D11),
            titleContentColor = Color(0xFFF4E8D1),
            textContentColor = Color(0xFFD4A373),
            title = {
                Text(
                    text = showSignInRequiredDialog?.uppercase() ?: "CONTA NECESSÁRIA",
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
            },
            text = {
                Text(
                    text = "Entre com sua conta Google para salvar seu progresso, abrir o Cofre de skins, adicionar amigos, comprar na Loja e girar a Roleta Real."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignInRequiredDialog = null
                        onGoogleSignInClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD4A373),
                        contentColor = Color(0xFF1E140A),
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("ENTRAR COM GOOGLE", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showSignInRequiredDialog = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("FECHAR", color = Color(0xFFF4E8D1))
                }
            },
        )
    }
}

@Composable
private fun TopPlayerProfileBadge(
    profile: UserProfile,
    onClick: () -> Unit,
) {
    val xpNeeded = RoyalCatalog.xpForNextLevel(profile.level).coerceAtLeast(1L)
    val xpProgress = (profile.xp.toFloat() / xpNeeded.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp)
            .heightIn(min = 56.dp)
            .clickable(onClick = {
                AudioManager.playSfx(SfxEvent.BUTTON_CLICK)
                onClick()
            })
            .testTag("menu_player_badge"),
    ) {
        AssetImage(
            assetPath = "ui/frames/frame_card_mahogany.png",
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.FillBounds,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier.size(40.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AssetImage(
                        assetPath = profile.avatarPath.ifBlank { RoyalCatalog.defaultAvatars.first() },
                        contentDescription = "Avatar do jogador",
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop,
                    )
                    AssetImage(
                        assetPath = "ui/frames/frame_avatar_gold.png",
                        contentDescription = null,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Fit,
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = profile.nickname,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF4E8D1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Nv.${profile.level}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = AmberGold,
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { xpProgress },
                        color = AmberGold,
                        trackColor = Color(0xFF140C06),
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(start = 8.dp),
            ) {
                AssetImage(
                    assetPath = "ui/icons/ic_coin_royal.png",
                    contentDescription = "Moedas",
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = profile.coins.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFF4E8D1),
                )
            }
        }
    }
}

@Composable
private fun SecondaryLobbyTab(
    label: String,
    iconAsset: String,
    badgeCount: Int = 0,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "secondary_tab_scale",
    )

    Box(
        modifier = modifier
            .heightIn(min = 56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    AudioManager.playSfx(SfxEvent.BUTTON_CLICK)
                    onClick()
                },
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        AssetImage(
            assetPath = "ui/buttons/btn_nav_tab_wood.png",
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.FillBounds,
        )
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box {
                AssetImage(
                    assetPath = iconAsset,
                    contentDescription = label,
                    modifier = Modifier.size(22.dp),
                )
                if (badgeCount > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 6.dp, y = (-4).dp)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFC62828)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFD4A373),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
