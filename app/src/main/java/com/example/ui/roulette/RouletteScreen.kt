package com.example.ui.roulette

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioManager
import com.example.audio.SfxEvent
import com.example.data.catalog.RoyalCatalog
import com.example.data.model.RouletteSpinLog
import com.example.data.model.UserProfile
import com.example.data.remote.RouletteSpinResult
import com.example.ui.components.AssetImage
import com.example.ui.components.RoyalAssetButton
import com.example.ui.components.RoyalAssetFrameCard
import com.example.ui.components.RoyalLibraryBackground
import com.example.ui.theme.AmberGold
import kotlinx.coroutines.launch

private const val ROULETTE_SPIN_COST = 250L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouletteScreen(
    profile: UserProfile,
    spinLogs: List<RouletteSpinLog>,
    lastResult: RouletteSpinResult?,
    isBusy: Boolean,
    feedbackMessage: String?,
    onClearFeedback: () -> Unit,
    onClearLastResult: () -> Unit,
    onSpinRoulette: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val wheelRotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(lastResult?.requestId) {
        if (lastResult != null) {
            val target = wheelRotation.value + 1440f + 75f
            wheelRotation.animateTo(
                targetValue = target,
                animationSpec = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            )
        }
    }

    RoyalLibraryBackground {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "ROLETA REAL",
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
                            modifier = Modifier.testTag("roulette_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar",
                                tint = Color(0xFFD4A373),
                            )
                        }
                    },
                    actions = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(end = 14.dp),
                        ) {
                            AssetImage(
                                assetPath = "ui/icons/ic_coin_royal.png",
                                contentDescription = "Saldo",
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = profile.coins.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFF4E8D1),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color(0xFF1E140A).copy(alpha = 0.92f),
                        titleContentColor = Color(0xFFD4A373),
                    )
                )
            },
            containerColor = Color.Transparent,
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
            ) {
                if (feedbackMessage != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF2C1D11),
                            border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = feedbackMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFF4E8D1),
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    onClick = onClearFeedback,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("OK", color = AmberGold)
                                }
                            }
                        }
                    }
                }

                // Wheel Hero Card
                item {
                    val canSpin = profile.coins >= ROULETTE_SPIN_COST && !isBusy
                    RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier.size(210.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                AssetImage(
                                    assetPath = "ui/icons/img_roulette_wheel.png",
                                    contentDescription = "Roleta Real",
                                    modifier = Modifier
                                        .size(200.dp)
                                        .graphicsLayer { rotationZ = wheelRotation.value },
                                )
                            }

                            Text(
                                text = "Sorteio 100% processado no servidor com registro auditável.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF4E8D1).copy(alpha = 0.85f),
                                textAlign = TextAlign.Center,
                            )

                            RoyalAssetButton(
                                text = if (isBusy) "SORTENDO NO SERVIDOR..." else "GIRAR ROLETA • $ROULETTE_SPIN_COST MOEDAS",
                                iconAsset = "ui/icons/ic_roulette.png",
                                isPrimaryGold = canSpin,
                                enabled = canSpin,
                                testTag = "roulette_spin_button",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp),
                                onClick = {
                                    scope.launch {
                                        wheelRotation.animateTo(
                                            targetValue = wheelRotation.value + 360f,
                                            animationSpec = tween(durationMillis = 450),
                                        )
                                    }
                                    onSpinRoulette()
                                },
                            )
                        }
                    }
                }

                // Transparent Probabilities Table BEFORE spinning
                item {
                    RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "TABELA DE PROBABILIDADES (TRANSPARENTE)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = AmberGold,
                                letterSpacing = 1.sp,
                            )
                            Text(
                                text = "Chance exata de cada categoria por giro (soma 100,0%). Skins já possuídas são convertidas automaticamente em Moedas Reais.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF4E8D1).copy(alpha = 0.8f),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            RoyalCatalog.rouletteTiers.forEach { tier ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF140C06).copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tier.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFF4E8D1),
                                        )
                                        Text(
                                            text = tier.description,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFD4A373).copy(alpha = 0.82f),
                                        )
                                    }
                                    Text(
                                        text = tier.probabilityPercent,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = AmberGold,
                                    )
                                }
                            }
                        }
                    }
                }

                // Immutable Spin History
                item {
                    Text(
                        text = "HISTÓRICO DE GIROS",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AmberGold,
                        letterSpacing = 1.2.sp,
                    )
                }

                if (spinLogs.isEmpty()) {
                    item {
                        RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Nenhum giro registrado ainda. Seus prêmios auditados aparecerão aqui.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD4A373),
                            )
                        }
                    }
                } else {
                    items(spinLogs, key = { it.requestId }) { log ->
                        RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (log.skinId.isNotBlank()) {
                                    val skin = RoyalCatalog.findSkin(log.skinId)
                                    AssetImage(
                                        assetPath = skin.pedraAssetPath,
                                        contentDescription = skin.name,
                                        modifier = Modifier.size(36.dp),
                                    )
                                } else {
                                    AssetImage(
                                        assetPath = "ui/icons/ic_coin_royal.png",
                                        contentDescription = "Moedas",
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = log.rewardLabel.ifBlank { log.rewardType },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFF4E8D1),
                                    )
                                    if (log.convertedDuplicate) {
                                        Text(
                                            text = "Skin repetida convertida em +${log.coinsGranted} moedas",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberGold,
                                        )
                                    } else if (log.coinsGranted > 0L) {
                                        Text(
                                            text = "+${log.coinsGranted} Moedas Reais",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberGold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (lastResult != null) {
        val wonSkin = lastResult.skinId.takeIf { it.isNotBlank() }?.let { RoyalCatalog.findSkin(it) }
        AlertDialog(
            onDismissRequest = onClearLastResult,
            containerColor = Color(0xFF2C1D11),
            titleContentColor = Color(0xFFF4E8D1),
            textContentColor = Color(0xFFD4A373),
            title = { Text("PRÊMIO DA ROLETA", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (wonSkin != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AssetImage(wonSkin.pedraAssetPath, contentDescription = wonSkin.name, modifier = Modifier.size(56.dp))
                            AssetImage(wonSkin.damaAssetPath, contentDescription = null, modifier = Modifier.size(56.dp))
                        }
                    } else {
                        AssetImage("ui/icons/ic_coin_royal.png", contentDescription = "Moedas", modifier = Modifier.size(56.dp))
                    }
                    Text(
                        text = lastResult.rewardLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AmberGold,
                        textAlign = TextAlign.Center,
                    )
                    if (lastResult.convertedDuplicate) {
                        Text(
                            text = "Você já possuía esta skin! Convertida automaticamente em +${lastResult.coinsGranted} Moedas Reais.",
                            textAlign = TextAlign.Center,
                        )
                    } else if (lastResult.coinsGranted > 0L) {
                        Text(
                            text = "+${lastResult.coinsGranted} Moedas Reais creditadas na sua conta.",
                            textAlign = TextAlign.Center,
                        )
                    } else {
                        Text(
                            text = "Skin desbloqueada no seu Cofre!",
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onClearLastResult,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberGold,
                        contentColor = Color(0xFF1E140A),
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("RECEBER", fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}
