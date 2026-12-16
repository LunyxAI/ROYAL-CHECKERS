package com.example.ui.vault

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioManager
import com.example.audio.SfxEvent
import com.example.data.catalog.AcquisitionSource
import com.example.data.catalog.RoyalCatalog
import com.example.data.catalog.SkinDefinition
import com.example.data.catalog.SkinRarity
import com.example.data.model.InventorySkin
import com.example.data.model.UserProfile
import com.example.ui.components.AssetImage
import com.example.ui.components.RoyalAssetButton
import com.example.ui.components.RoyalAssetFrameCard
import com.example.ui.components.RoyalLibraryBackground
import com.example.ui.theme.AmberGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    profile: UserProfile,
    inventory: List<InventorySkin>,
    isBusy: Boolean,
    feedbackMessage: String?,
    onClearFeedback: () -> Unit,
    onEquipSkin: (String) -> Unit,
    onOpenStore: () -> Unit,
    onOpenRoulette: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val unlockedIds = remember(inventory) {
        RoyalCatalog.starterSkinIds + inventory.map { it.skinId }.toSet()
    }

    var selectedRarity by remember { mutableStateOf<SkinRarity?>(null) }
    var onlyUnlocked by remember { mutableStateOf(false) }
    var previewSkinId by remember(profile.equippedSkinId) { mutableStateOf(profile.equippedSkinId) }

    val previewSkin = remember(previewSkinId) { RoyalCatalog.findSkin(previewSkinId) }
    val filteredSkins = remember(selectedRarity, onlyUnlocked, unlockedIds) {
        RoyalCatalog.skins.filter { skin ->
            (selectedRarity == null || skin.rarity == selectedRarity) &&
                (!onlyUnlocked || skin.id in unlockedIds)
        }
    }
    val skinRows = remember(filteredSkins) { filteredSkins.chunked(2) }

    RoyalLibraryBackground {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "COFRE DE SKINS",
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp,
                                color = Color(0xFFD4A373),
                            )
                            Text(
                                text = "${unlockedIds.size} / ${RoyalCatalog.skins.size} colecionadas",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF4E8D1).copy(alpha = 0.8f),
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                AudioManager.playSfx(SfxEvent.BUTTON_CLICK)
                                onBack()
                            },
                            modifier = Modifier.testTag("vault_back_button"),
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

                // Selected Skin Preview Card
                item {
                    val isUnlocked = previewSkin.id in unlockedIds
                    val isEquipped = previewSkin.id == profile.equippedSkinId

                    RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.size(116.dp, 88.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AssetImage(
                                        assetPath = previewSkin.rarity.frameAsset,
                                        contentDescription = null,
                                        modifier = Modifier.matchParentSize(),
                                        contentScale = ContentScale.FillBounds,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            AssetImage(
                                                assetPath = previewSkin.pedraAssetPath,
                                                contentDescription = "Pedra ${previewSkin.name}",
                                                modifier = Modifier.size(44.dp),
                                            )
                                            Text(
                                                text = "Pedra",
                                                fontSize = 9.sp,
                                                color = Color(0xFFF4E8D1),
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            AssetImage(
                                                assetPath = previewSkin.damaAssetPath,
                                                contentDescription = "Dama ${previewSkin.name}",
                                                modifier = Modifier.size(44.dp),
                                            )
                                            Text(
                                                text = "Dama",
                                                fontSize = 9.sp,
                                                color = AmberGold,
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = previewSkin.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFFF4E8D1),
                                    )
                                    Text(
                                        text = "${previewSkin.rarity.displayName} • ${previewSkin.acquisition.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AmberGold,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = previewSkin.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFF4E8D1).copy(alpha = 0.85f),
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = when {
                                            isEquipped -> "Status: Equipada no momento"
                                            isUnlocked -> "Status: Desbloqueada no Cofre"
                                            previewSkin.requiredLevel != null -> "Obtenção: Nível ${previewSkin.requiredLevel} ou Loja/Roleta"
                                            previewSkin.storePriceCoins != null -> "Obtenção: Loja (${previewSkin.storePriceCoins} moedas) ou Roleta"
                                            else -> "Obtenção: Exclusiva de ${previewSkin.acquisition.label}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUnlocked) Color(0xFF81C784) else Color(0xFFD4A373),
                                    )
                                }
                            }

                            Text(
                                text = "Item puramente cosmético: nenhuma skin concede vantagem nas partidas.",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD4A373).copy(alpha = 0.78f),
                            )

                            if (isUnlocked) {
                                RoyalAssetButton(
                                    text = if (isEquipped) "EQUIPADA" else "EQUIPAR SKIN",
                                    isPrimaryGold = !isEquipped,
                                    enabled = !isEquipped && !isBusy,
                                    testTag = "vault_equip_button",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    onClick = { onEquipSkin(previewSkin.id) },
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (previewSkin.storePriceCoins != null) {
                                        RoyalAssetButton(
                                            text = "VER NA LOJA",
                                            iconAsset = "ui/icons/ic_store.png",
                                            testTag = "vault_go_store_button",
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                            onClick = onOpenStore,
                                        )
                                    }
                                    if (previewSkin.acquisition == AcquisitionSource.ROULETTE || previewSkin.storePriceCoins == null) {
                                        RoyalAssetButton(
                                            text = "ABRIR ROLETA",
                                            iconAsset = "ui/icons/ic_roulette.png",
                                            testTag = "vault_go_roulette_button",
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                            onClick = onOpenRoulette,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Category & Unlock Filters
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RarityFilterChip(
                                label = "Todas (50)",
                                selected = selectedRarity == null,
                                onClick = { selectedRarity = null },
                            )
                            SkinRarity.entries.forEach { rarity ->
                                val count = RoyalCatalog.skins.count { it.rarity == rarity }
                                RarityFilterChip(
                                    label = "${rarity.displayName} ($count)",
                                    selected = selectedRarity == rarity,
                                    onClick = { selectedRarity = rarity },
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilterChip(
                                selected = onlyUnlocked,
                                onClick = { onlyUnlocked = !onlyUnlocked },
                                label = { Text("Somente desbloqueadas (${unlockedIds.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmberGold,
                                    selectedLabelColor = Color(0xFF1E140A),
                                    containerColor = Color(0xFF2C1D11),
                                    labelColor = Color(0xFFF4E8D1),
                                ),
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }

                if (skinRows.isEmpty()) {
                    item {
                        RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Nenhuma skin corresponde ao filtro selecionado.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFF4E8D1),
                            )
                        }
                    }
                } else {
                    items(skinRows, key = { row -> row.joinToString("-") { it.id } }) { rowSkins ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowSkins.forEach { skin ->
                                SkinGridCard(
                                    skin = skin,
                                    isUnlocked = skin.id in unlockedIds,
                                    isEquipped = skin.id == profile.equippedSkinId,
                                    isSelected = skin.id == previewSkinId,
                                    modifier = Modifier.weight(1f),
                                    onClick = { previewSkinId = skin.id },
                                )
                            }
                            if (rowSkins.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RarityFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = AmberGold,
            selectedLabelColor = Color(0xFF1E140A),
            containerColor = Color(0xFF2C1D11),
            labelColor = Color(0xFFD4A373),
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = AmberGold.copy(alpha = 0.4f),
        ),
        modifier = Modifier.heightIn(min = 48.dp),
    )
}

@Composable
private fun SkinGridCard(
    skin: SkinDefinition,
    isUnlocked: Boolean,
    isEquipped: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF24160C).copy(alpha = 0.94f),
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.dp,
            color = if (isSelected) AmberGold else AmberGold.copy(alpha = 0.35f),
        ),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("vault_skin_${skin.id}"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp),
                contentAlignment = Alignment.Center,
            ) {
                AssetImage(
                    assetPath = skin.rarity.frameAsset,
                    contentDescription = null,
                    modifier = Modifier.matchParentSize(),
                    contentScale = ContentScale.FillBounds,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AssetImage(
                        assetPath = skin.pedraAssetPath,
                        contentDescription = skin.name,
                        modifier = Modifier.size(34.dp),
                    )
                    AssetImage(
                        assetPath = skin.damaAssetPath,
                        contentDescription = null,
                        modifier = Modifier.size(34.dp),
                    )
                }

                if (isEquipped) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Equipada",
                        tint = Color(0xFF81C784),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(18.dp),
                    )
                } else if (!isUnlocked) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                            .padding(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Bloqueada",
                            tint = Color(0xFFD4A373),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = skin.name,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isUnlocked) Color(0xFFF4E8D1) else Color(0xFFD4A373).copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = skin.rarity.displayName,
                style = MaterialTheme.typography.labelSmall,
                color = AmberGold,
            )
        }
    }
}
