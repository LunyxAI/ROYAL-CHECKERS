package com.example.ui.store

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioManager
import com.example.audio.SfxEvent
import com.example.data.catalog.RoyalCatalog
import com.example.data.catalog.StoreOffer
import com.example.data.model.InventorySkin
import com.example.data.model.UserProfile
import com.example.ui.components.AssetImage
import com.example.ui.components.RoyalAssetButton
import com.example.ui.components.RoyalAssetFrameCard
import com.example.ui.components.RoyalLibraryBackground
import com.example.ui.theme.AmberGold

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoreScreen(
    profile: UserProfile,
    inventory: List<InventorySkin>,
    isBusy: Boolean,
    feedbackMessage: String?,
    onClearFeedback: () -> Unit,
    onPurchaseOffer: (String) -> Unit,
    onOpenVault: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val unlockedIds = remember(inventory) {
        RoyalCatalog.starterSkinIds + inventory.map { it.skinId }.toSet()
    }
    var pendingOffer by remember { mutableStateOf<StoreOffer?>(null) }

    RoyalLibraryBackground {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "LOJA REAL",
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
                            modifier = Modifier.testTag("store_back_button"),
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

                item {
                    RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "COLEÇÃO COM MOEDAS VIRTUAIS",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = AmberGold,
                            )
                            Text(
                                text = "Adquira skins cosméticas usando moedas conquistadas em partidas e na Roleta Real. Todas as compras são validadas pelo servidor, sem uso de dinheiro real.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFF4E8D1).copy(alpha = 0.85f),
                            )
                        }
                    }
                }

                items(RoyalCatalog.featuredStoreOffers, key = { it.offerId }) { offer ->
                    val skin = RoyalCatalog.findSkin(offer.skinId)
                    val isOwned = offer.skinId in unlockedIds
                    val canAfford = profile.coins >= offer.priceCoins

                    RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier.size(96.dp, 72.dp),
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
                                            modifier = Modifier.size(36.dp),
                                        )
                                        AssetImage(
                                            assetPath = skin.damaAssetPath,
                                            contentDescription = null,
                                            modifier = Modifier.size(36.dp),
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = offer.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFF4E8D1),
                                        )
                                        if (offer.badge != null) {
                                            Surface(
                                                color = AmberGold.copy(alpha = 0.22f),
                                                shape = RoundedCornerShape(6.dp),
                                            ) {
                                                Text(
                                                    text = offer.badge,
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = AmberGold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "Raridade: ${skin.rarity.displayName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberGold,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = offer.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFF4E8D1).copy(alpha = 0.8f),
                                    )
                                }
                            }

                            if (isOwned) {
                                RoyalAssetButton(
                                    text = "DESBLOQUEADA • VER NO COFRE",
                                    iconAsset = "ui/icons/ic_vault.png",
                                    testTag = "store_owned_${offer.offerId}",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    onClick = onOpenVault,
                                )
                            } else {
                                RoyalAssetButton(
                                    text = if (canAfford) "COMPRAR POR ${offer.priceCoins} MOEDAS" else "SALDO INSUFICIENTE (${offer.priceCoins})",
                                    iconAsset = "ui/icons/ic_coin_royal.png",
                                    isPrimaryGold = canAfford,
                                    enabled = canAfford && !isBusy,
                                    testTag = "store_buy_${offer.offerId}",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    onClick = { pendingOffer = offer },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (pendingOffer != null) {
        val offer = pendingOffer!!
        AlertDialog(
            onDismissRequest = { pendingOffer = null },
            containerColor = Color(0xFF2C1D11),
            titleContentColor = Color(0xFFF4E8D1),
            textContentColor = Color(0xFFD4A373),
            title = { Text("CONFIRMAR COMPRA", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Deseja adquirir a skin cosmética \"${offer.title}\" por ${offer.priceCoins} Moedas Reais?\n\nA transação será validada pelo servidor."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingOffer = null
                        onPurchaseOffer(offer.offerId)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberGold,
                        contentColor = Color(0xFF1E140A),
                    ),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("CONFIRMAR", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingOffer = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("CANCELAR", color = Color(0xFFF4E8D1))
                }
            },
        )
    }
}
