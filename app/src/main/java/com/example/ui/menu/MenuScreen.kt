package com.example.ui.menu

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.UserProfile
import com.example.ui.theme.AmberGold

sealed class Screen {
    data object Menu : Screen()
    data object PlayOnline : Screen()
    data object Championship : Screen()
    data object Training : Screen()
    data class ComingSoon(val featureTitle: String, val returnTo: Screen = Screen.Menu) : Screen()
    data object Settings : Screen()
    data object DeleteAccount : Screen()
}

@Composable
fun MenuScreen(
    userProfile: UserProfile?,
    isSigningIn: Boolean,
    authErrorMessage: String?,
    onDismissAuthError: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onNavigate: (Screen) -> Unit,
) {
    var showGuestInfoDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_royal_checkers_menu_1797453229220),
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
                            Color.Black.copy(alpha = 0.55f),
                            Color.Black.copy(alpha = 0.25f),
                            Color.Black.copy(alpha = 0.78f),
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Title + Active Player Badge (if signed in)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 12.dp),
            ) {
                Text(
                    text = "ROYAL CHECKERS",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFF4E8D1),
                    letterSpacing = 3.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "EDIÇÃO CLÁSSICA",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberGold,
                    letterSpacing = 2.sp,
                )

                if (userProfile != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1E140A).copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.5f)),
                        shadowElevation = 6.dp,
                        modifier = Modifier.testTag("menu_player_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = userProfile.nickname,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFF4E8D1),
                            )
                            Text(
                                text = "•",
                                color = AmberGold,
                            )
                            Text(
                                text = userProfile.publicId,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = AmberGold,
                                letterSpacing = 1.sp,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Menu Options
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                if (authErrorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF5A1E14).copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, Color(0xFFFF8A80).copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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

                // Auth entry options when disconnected
                if (userProfile == null) {
                    ReferenceMenuItem(
                        text = if (isSigningIn) "CONECTANDO..." else "ENTRAR COM GOOGLE",
                        icon = Icons.AutoMirrored.Filled.Login,
                        enabled = !isSigningIn,
                        testTag = "btn_google_sign_in",
                        onClick = onGoogleSignInClick,
                    )
                    ReferenceMenuItem(
                        text = "JOGAR COMO CONVIDADO",
                        icon = Icons.Default.PersonOutline,
                        enabled = !isSigningIn,
                        testTag = "btn_play_guest",
                        onClick = { showGuestInfoDialog = true },
                    )
                }

                // Primary Play button above JOGAR CAMPEONATO
                PrimaryPlayButton(
                    enabled = !isSigningIn,
                    onClick = { onNavigate(Screen.PlayOnline) },
                )

                ReferenceMenuItem(
                    text = "JOGAR CAMPEONATO",
                    icon = Icons.Default.EmojiEvents,
                    enabled = !isSigningIn,
                    testTag = "btn_championship",
                    onClick = { onNavigate(Screen.Championship) },
                )
                ReferenceMenuItem(
                    text = "TREINAR",
                    icon = Icons.Default.School,
                    enabled = !isSigningIn,
                    testTag = "btn_training",
                    onClick = { onNavigate(Screen.Training) },
                )
                ReferenceMenuItem(
                    text = "CONFIGURAÇÕES",
                    icon = Icons.Default.Settings,
                    enabled = !isSigningIn,
                    testTag = "btn_settings",
                    onClick = { onNavigate(Screen.Settings) },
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
                    text = "O acesso com Firebase Authentication Anonymous depende da ativação manual do provedor \"Anônimo\" no Console do Firebase (Authentication > Sign-in method).\n\nEnquanto isso, você já pode entrar com sua conta Google para criar seu nickname e ID público único."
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
}

@Composable
private fun PrimaryPlayButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "primary_play_button_scale",
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFD4A373),
        border = BorderStroke(1.5.dp, Color(0xFFF4E8D1).copy(alpha = 0.7f)),
        shadowElevation = 10.dp,
        modifier = Modifier
            .widthIn(min = 280.dp, max = 330.dp)
            .fillMaxWidth(0.9f)
            .height(64.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag("btn_play_main"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFC5905C),
                            Color(0xFFD8A979),
                            Color(0xFFE6BE91),
                        )
                    )
                )
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CheckerPieceEmblem(modifier = Modifier.size(30.dp))
                Text(
                    text = "JOGAR",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1E140A),
                    letterSpacing = 2.2.sp,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

@Composable
private fun CheckerPieceEmblem(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Outer dark mahogany checker piece body
        drawCircle(
            color = Color(0xFF2C1D11),
            radius = radius,
            center = center,
        )
        // Outer metallic rim
        drawCircle(
            color = Color(0xFF1E140A),
            radius = radius - 1.dp.toPx(),
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
        // Inner carved concentric rings typical of classic checker pieces
        drawCircle(
            color = Color(0xFFD4A373),
            radius = radius * 0.68f,
            center = center,
            style = Stroke(width = 1.6.dp.toPx()),
        )
        drawCircle(
            color = Color(0xFFD4A373).copy(alpha = 0.75f),
            radius = radius * 0.42f,
            center = center,
            style = Stroke(width = 1.4.dp.toPx()),
        )
        drawCircle(
            color = Color(0xFFD4A373),
            radius = radius * 0.16f,
            center = center,
        )
    }
}

@Composable
fun ReferenceMenuItem(
    text: String,
    icon: ImageVector,
    enabled: Boolean = true,
    testTag: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "menu_item_scale",
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF1E140A).copy(alpha = 0.88f),
        border = BorderStroke(1.dp, Color(0xFFD4A373).copy(alpha = 0.35f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .widthIn(min = 260.dp, max = 310.dp)
            .fillMaxWidth(0.84f)
            .height(50.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color(0xFFD4A373),
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFD4A373),
                letterSpacing = 1.2.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
