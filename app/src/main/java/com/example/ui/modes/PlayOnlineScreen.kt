package com.example.ui.modes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioManager
import com.example.audio.SfxEvent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayOnlineScreen(
    onSelectQuickMatch: () -> Unit,
    onSelectPlayWithFriend: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1E140A),
                        Color(0xFF2C1D11),
                        Color(0xFF3E2723),
                    )
                )
            )
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "JOGAR ONLINE",
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            color = Color(0xFFD4A373),
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                AudioManager.playSfx(SfxEvent.BUTTON_CLICK)
                                onBack()
                            },
                            modifier = Modifier.testTag("play_online_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar",
                                tint = Color(0xFFD4A373),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF1E140A),
                        titleContentColor = Color(0xFFD4A373),
                    )
                )
            },
            containerColor = Color.Transparent,
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "ESCOLHA O MODO DE PARTIDA",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFF4E8D1),
                    letterSpacing = 1.4.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Selecione como deseja enfrentar outros jogadores no Royal Checkers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD4A373).copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(28.dp))

                OnlineModeCard(
                    title = "PARTIDA RÁPIDA",
                    subtitle = "Entre em uma disputa clássica contra um adversário disponível.",
                    icon = Icons.Default.Bolt,
                    isHighlighted = true,
                    testTag = "btn_quick_match",
                    onClick = onSelectQuickMatch,
                )

                Spacer(modifier = Modifier.height(16.dp))

                OnlineModeCard(
                    title = "JOGAR COM AMIGO",
                    subtitle = "Convide um amigo com código de sala para uma partida privada.",
                    icon = Icons.Default.People,
                    isHighlighted = false,
                    testTag = "btn_play_with_friend",
                    onClick = onSelectPlayWithFriend,
                )
            }
        }
    }
}

@Composable
private fun OnlineModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isHighlighted: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "online_card_scale",
    )

    Surface(
        onClick = {
            AudioManager.playSfx(SfxEvent.BUTTON_CLICK)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF2C1D11).copy(alpha = 0.95f),
        border = BorderStroke(
            width = if (isHighlighted) 1.5.dp else 1.dp,
            color = Color(0xFFD4A373).copy(alpha = if (isHighlighted) 0.8f else 0.4f),
        ),
        shadowElevation = if (isHighlighted) 10.dp else 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 440.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isHighlighted) Color(0xFFD4A373) else Color(0xFF3E2723),
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = if (isHighlighted) Color(0xFF1E140A) else Color(0xFFD4A373),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFF4E8D1),
                    letterSpacing = 1.2.sp,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD4A373).copy(alpha = 0.85f),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color(0xFFD4A373),
            )
        }
    }
}
