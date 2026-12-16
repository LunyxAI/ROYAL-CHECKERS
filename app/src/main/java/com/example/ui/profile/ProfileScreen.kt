package com.example.ui.profile

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioManager
import com.example.audio.SfxEvent
import com.example.data.catalog.RoyalCatalog
import com.example.data.model.AchievementProgress
import com.example.data.model.InventorySkin
import com.example.data.model.UserProfile
import com.example.ui.components.AssetImage
import com.example.ui.components.RoyalAssetButton
import com.example.ui.components.RoyalAssetFrameCard
import com.example.ui.components.RoyalLibraryBackground
import com.example.ui.theme.AmberGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: UserProfile,
    inventory: List<InventorySkin>,
    achievements: List<AchievementProgress>,
    isBusy: Boolean,
    feedbackMessage: String?,
    onClearFeedback: () -> Unit,
    onSelectDefaultAvatar: (String) -> Unit,
    onOpenVault: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    var showAvatarSheet by remember { mutableStateOf(false) }
    var showStorageInfoDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            if (uri != null) {
                // Zero-permission Photo Picker verified; Firebase Storage requires manual Console setup.
                showStorageInfoDialog = true
            }
        }
    )

    val equippedSkin = remember(profile.equippedSkinId) {
        RoyalCatalog.findSkin(profile.equippedSkinId)
    }
    val unlockedCount = remember(inventory) {
        (RoyalCatalog.starterSkinIds + inventory.map { it.skinId }).size
    }
    val xpNeeded = RoyalCatalog.xpForNextLevel(profile.level).coerceAtLeast(1L)
    val xpProgress = (profile.xp.toFloat() / xpNeeded.toFloat()).coerceIn(0f, 1f)

    RoyalLibraryBackground {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "PERFIL DO JOGADOR",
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
                            modifier = Modifier.testTag("profile_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar",
                                tint = Color(0xFFD4A373),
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (feedbackMessage != null) {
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

                // Identity + Level + XP + Coins Card
                RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clickable(enabled = !isBusy) { showAvatarSheet = true }
                                    .testTag("profile_avatar_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                AssetImage(
                                    assetPath = profile.avatarPath.ifBlank { RoyalCatalog.defaultAvatars.first() },
                                    contentDescription = "Alterar avatar",
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop,
                                )
                                AssetImage(
                                    assetPath = "ui/frames/frame_avatar_gold.png",
                                    contentDescription = null,
                                    modifier = Modifier.matchParentSize(),
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.nickname,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFF4E8D1),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "ID: ${profile.publicId}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AmberGold,
                                    letterSpacing = 1.2.sp,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    AssetImage(
                                        assetPath = "ui/icons/ic_coin_royal.png",
                                        contentDescription = "Moedas Reais",
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Text(
                                        text = "${profile.coins} Moedas Reais",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFF4E8D1),
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "NÍVEL ${profile.level}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = AmberGold,
                                )
                                Text(
                                    text = "${profile.xp} / $xpNeeded XP",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFF4E8D1).copy(alpha = 0.85f),
                                )
                            }
                            LinearProgressIndicator(
                                progress = { xpProgress },
                                color = AmberGold,
                                trackColor = Color(0xFF140C06),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { showAvatarSheet = true },
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_choose_default_avatar"),
                            ) {
                                Text("AVATAR PADRÃO", color = Color(0xFFF4E8D1), fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_pick_gallery_avatar"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoLibrary,
                                    contentDescription = null,
                                    tint = AmberGold,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("FOTO GALERIA", color = Color(0xFFF4E8D1), fontSize = 12.sp)
                            }
                        }
                    }
                }

                // Statistics Card
                RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "ESTATÍSTICAS",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = AmberGold,
                            letterSpacing = 1.4.sp,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            StatPill("Partidas", profile.gamesPlayed.toString(), Modifier.weight(1f))
                            StatPill("Vitórias", profile.wins.toString(), Modifier.weight(1f))
                            StatPill("Derrotas", profile.losses.toString(), Modifier.weight(1f))
                            StatPill("Taxa", "${profile.winRatePercent()}%", Modifier.weight(1f))
                        }
                    }
                }

                // Equipped Skin Card
                RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "SKIN EQUIPADA",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = AmberGold,
                            letterSpacing = 1.4.sp,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier = Modifier.size(86.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                AssetImage(
                                    assetPath = equippedSkin.rarity.frameAsset,
                                    contentDescription = null,
                                    modifier = Modifier.matchParentSize(),
                                    contentScale = ContentScale.FillBounds,
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(8.dp),
                                ) {
                                    AssetImage(
                                        assetPath = equippedSkin.pedraAssetPath,
                                        contentDescription = "${equippedSkin.name} Pedra",
                                        modifier = Modifier.size(32.dp),
                                    )
                                    AssetImage(
                                        assetPath = equippedSkin.damaAssetPath,
                                        contentDescription = "${equippedSkin.name} Dama",
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = equippedSkin.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF4E8D1),
                                )
                                Text(
                                    text = "Raridade: ${equippedSkin.rarity.displayName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberGold,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = equippedSkin.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFF4E8D1).copy(alpha = 0.8f),
                                )
                            }
                        }

                        RoyalAssetButton(
                            text = "TROCAR NO COFRE",
                            iconAsset = "ui/icons/ic_vault.png",
                            testTag = "profile_open_vault_button",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            onClick = onOpenVault,
                        )
                    }
                }

                // Medals & Achievements Card
                RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "MEDALHAS E CONQUISTAS",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = AmberGold,
                            letterSpacing = 1.4.sp,
                        )

                        RoyalCatalog.medals.forEach { medal ->
                            val remote = achievements.firstOrNull { it.achievementId == medal.id }
                            val currentVal = remote?.progress ?: when (medal.id) {
                                "medal_first_win", "medal_strategist" -> profile.wins
                                "medal_veteran" -> profile.gamesPlayed
                                "medal_collector" -> unlockedCount.toLong()
                                "medal_legend" -> profile.level
                                else -> 0L
                            }
                            val unlocked = remote?.unlocked ?: (currentVal >= medal.targetCount)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = Color(0xFF140C06).copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                AssetImage(
                                    assetPath = medal.iconAsset,
                                    contentDescription = medal.title,
                                    modifier = Modifier.size(44.dp),
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = medal.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (unlocked) AmberGold else Color(0xFFF4E8D1),
                                    )
                                    Text(
                                        text = medal.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFD4A373).copy(alpha = 0.85f),
                                    )
                                }
                                Text(
                                    text = if (unlocked) "DESBLOQ." else "${currentVal.coerceAtMost(medal.targetCount)}/${medal.targetCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (unlocked) Color(0xFF81C784) else Color(0xFFD4A373),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAvatarSheet) {
        AlertDialog(
            onDismissRequest = { showAvatarSheet = false },
            containerColor = Color(0xFF2C1D11),
            titleContentColor = Color(0xFFF4E8D1),
            textContentColor = Color(0xFFD4A373),
            title = {
                Text("ESCOLHA SEU AVATAR", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Selecione um retrato clássico da coleção Royal Checkers:",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        RoyalCatalog.defaultAvatars.forEachIndexed { idx, avatarPath ->
                            val selected = profile.avatarPath == avatarPath
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clickable {
                                        showAvatarSheet = false
                                        onSelectDefaultAvatar(avatarPath)
                                    }
                                    .testTag("avatar_option_$idx"),
                                contentAlignment = Alignment.Center,
                            ) {
                                AssetImage(
                                    assetPath = avatarPath,
                                    contentDescription = "Avatar ${idx + 1}",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop,
                                )
                                if (selected) {
                                    AssetImage(
                                        assetPath = "ui/frames/frame_avatar_gold.png",
                                        contentDescription = "Selecionado",
                                        modifier = Modifier.matchParentSize(),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showAvatarSheet = false },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("FECHAR", color = AmberGold)
                }
            },
        )
    }

    if (showStorageInfoDialog) {
        AlertDialog(
            onDismissRequest = { showStorageInfoDialog = false },
            containerColor = Color(0xFF2C1D11),
            titleContentColor = Color(0xFFF4E8D1),
            textContentColor = Color(0xFFD4A373),
            title = { Text("FIREBASE STORAGE", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Foto selecionada com segurança pelo Photo Picker do Android.\n\nPara salvar fotos personalizadas na nuvem, ative o Firebase Storage no Console do Firebase e publique as regras de /firebase_backend/storage.rules. Enquanto isso, utilize os avatares clássicos integrados."
                )
            },
            confirmButton = {
                Button(
                    onClick = { showStorageInfoDialog = false },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberGold,
                        contentColor = Color(0xFF1E140A),
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("ENTENDI", fontWeight = FontWeight.Bold)
                }
            },
        )
    }
}

@Composable
private fun StatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFFF4E8D1),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFD4A373),
        )
    }
}
