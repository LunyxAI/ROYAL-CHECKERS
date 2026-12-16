package com.example.ui.friends

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioManager
import com.example.audio.SfxEvent
import com.example.data.catalog.RoyalCatalog
import com.example.data.model.FriendEntry
import com.example.data.model.FriendRequest
import com.example.data.model.PublicPlayerProfile
import com.example.data.model.RecentOpponent
import com.example.data.model.UserProfile
import com.example.ui.components.AssetImage
import com.example.ui.components.RoyalAssetButton
import com.example.ui.components.RoyalAssetFrameCard
import com.example.ui.components.RoyalLibraryBackground
import com.example.ui.theme.AmberGold

private enum class FriendsTab(val label: String) {
    FRIENDS("Amigos"),
    REQUESTS("Solicitações"),
    RECENT("Recentes"),
    ADD("Adicionar"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FriendsScreen(
    myProfile: UserProfile,
    friends: List<FriendEntry>,
    incomingRequests: List<FriendRequest>,
    outgoingRequests: List<FriendRequest>,
    recentOpponents: List<RecentOpponent>,
    searchResults: List<PublicPlayerProfile>,
    inspectedPlayer: PublicPlayerProfile?,
    isSearching: Boolean,
    isBusy: Boolean,
    feedbackMessage: String?,
    onClearFeedback: () -> Unit,
    onSearchPlayers: (String) -> Unit,
    onSendRequest: (PublicPlayerProfile) -> Unit,
    onAcceptRequest: (FriendRequest) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onRemoveFriend: (String, String) -> Unit,
    onInspectPlayer: (String) -> Unit,
    onDismissInspect: () -> Unit,
    onInviteComingSoon: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    var activeTab by remember { mutableStateOf(FriendsTab.FRIENDS) }
    var searchQuery by remember { mutableStateOf("") }
    var friendToRemove by remember { mutableStateOf<FriendEntry?>(null) }

    RoyalLibraryBackground {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "AMIGOS",
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp,
                                color = Color(0xFFD4A373),
                            )
                            Text(
                                text = "Seu ID: ${myProfile.publicId}",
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
                            modifier = Modifier.testTag("friends_back_button"),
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
                    .padding(horizontal = 16.dp),
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                // 4-tab bar
                TabRow(
                    selectedTabIndex = activeTab.ordinal,
                    containerColor = Color(0xFF1E140A).copy(alpha = 0.92f),
                    contentColor = AmberGold,
                ) {
                    FriendsTab.entries.forEach { tab ->
                        val title = if (tab == FriendsTab.REQUESTS && incomingRequests.isNotEmpty()) {
                            "${tab.label} (${incomingRequests.size})"
                        } else {
                            tab.label
                        }
                        Tab(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("friends_tab_${tab.name.lowercase()}"),
                            text = {
                                Text(
                                    text = title,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (feedbackMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF2C1D11),
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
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

                when (activeTab) {
                    FriendsTab.FRIENDS -> {
                        if (friends.isEmpty()) {
                            EmptySocialCard(
                                title = "Lista de amigos vazia",
                                subtitle = "Use a aba Adicionar para procurar jogadores pelo Nickname ou ID público (ex: RC8K2M4P).",
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 24.dp),
                            ) {
                                items(friends, key = { it.friendUid }) { friend ->
                                    RoyalAssetFrameCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onInspectPlayer(friend.friendUid) },
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            PlayerAvatarFrame(avatarPath = friend.avatarPath, sizeDp = 50)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = friend.nickname,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFF4E8D1),
                                                )
                                                Text(
                                                    text = "${friend.publicId} • Nv.${friend.level} • ${friend.onlineStatus}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AmberGold,
                                                )
                                            }
                                            TextButton(
                                                onClick = onInviteComingSoon,
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) {
                                                Text("CONVIDAR", color = AmberGold, fontSize = 11.sp)
                                            }
                                            IconButton(
                                                onClick = { friendToRemove = friend },
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Remover amigo",
                                                    tint = Color(0xFFFF8A80),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    FriendsTab.REQUESTS -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 24.dp),
                        ) {
                            item {
                                Text(
                                    text = "SOLICITAÇÕES RECEBIDAS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberGold,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (incomingRequests.isEmpty()) {
                                item {
                                    EmptySocialCard(
                                        title = "Nenhuma solicitação pendente",
                                        subtitle = "Quando outro jogador convidar você, o pedido aparecerá aqui.",
                                    )
                                }
                            } else {
                                items(incomingRequests, key = { it.id }) { req ->
                                    RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = req.fromNickname,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFF4E8D1),
                                                )
                                                Text(
                                                    text = "${req.fromPublicId} • Nv.${req.fromLevel}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AmberGold,
                                                )
                                            }
                                            IconButton(
                                                onClick = { onAcceptRequest(req) },
                                                enabled = !isBusy,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Aceitar",
                                                    tint = Color(0xFF81C784),
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeclineRequest(req.id) },
                                                enabled = !isBusy,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = "Recusar",
                                                    tint = Color(0xFFFF8A80),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "ENVIADAS POR VOCÊ",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberGold,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (outgoingRequests.isEmpty()) {
                                item {
                                    Text(
                                        text = "Nenhuma solicitação enviada aguardando resposta.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFD4A373).copy(alpha = 0.8f),
                                    )
                                }
                            } else {
                                items(outgoingRequests, key = { it.id }) { req ->
                                    RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = req.toNickname,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFF4E8D1),
                                                )
                                                Text(
                                                    text = "${req.toPublicId} • Aguardando resposta",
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

                    FriendsTab.RECENT -> {
                        if (recentOpponents.isEmpty()) {
                            EmptySocialCard(
                                title = "Sem adversários recentes",
                                subtitle = "Após concluir partidas online, seus últimos oponentes aparecerão aqui para adicionar como amigos.",
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 24.dp),
                            ) {
                                items(recentOpponents, key = { it.opponentUid }) { opponent ->
                                    RoyalAssetFrameCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onInspectPlayer(opponent.opponentUid) },
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = opponent.nickname,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFF4E8D1),
                                                )
                                                Text(
                                                    text = "${opponent.publicId} • Nv.${opponent.level} • ${opponent.result}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AmberGold,
                                                )
                                            }
                                            TextButton(
                                                onClick = { onInspectPlayer(opponent.opponentUid) },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                            ) {
                                                Text("VER PERFIL", color = AmberGold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    FriendsTab.ADD -> {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "BUSCAR JOGADOR",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = AmberGold,
                                    )
                                    OutlinedTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        label = { Text("Nickname ou ID (ex: RC8K2M4P)") },
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = AmberGold,
                                            unfocusedBorderColor = AmberGold.copy(alpha = 0.5f),
                                            focusedTextColor = Color(0xFFF4E8D1),
                                            unfocusedTextColor = Color(0xFFF4E8D1),
                                            focusedLabelColor = AmberGold,
                                            unfocusedLabelColor = Color(0xFFD4A373),
                                        ),
                                        trailingIcon = {
                                            Icon(
                                                imageVector = Icons.Default.Search,
                                                contentDescription = null,
                                                tint = AmberGold,
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("friends_search_input"),
                                    )
                                    RoyalAssetButton(
                                        text = if (isSearching) "BUSCANDO..." else "BUSCAR",
                                        isPrimaryGold = true,
                                        enabled = !isSearching && searchQuery.trim().length >= 2,
                                        testTag = "friends_search_button",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        onClick = { onSearchPlayers(searchQuery) },
                                    )
                                }
                            }

                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 24.dp),
                            ) {
                                items(searchResults, key = { it.userId }) { player ->
                                    val alreadyFriend = friends.any { it.friendUid == player.userId }
                                    val alreadyRequested = outgoingRequests.any { it.toUid == player.userId }
                                    RoyalAssetFrameCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onInspectPlayer(player.userId) },
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            PlayerAvatarFrame(avatarPath = player.avatarPath, sizeDp = 48)
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = player.nickname,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFF4E8D1),
                                                )
                                                Text(
                                                    text = "${player.publicId} • Nv.${player.level}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AmberGold,
                                                )
                                            }
                                            if (alreadyFriend) {
                                                Text("Amigo", color = Color(0xFF81C784), fontSize = 12.sp)
                                            } else if (alreadyRequested) {
                                                Text("Enviado", color = AmberGold, fontSize = 12.sp)
                                            } else {
                                                IconButton(
                                                    onClick = { onSendRequest(player) },
                                                    enabled = !isBusy,
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PersonAdd,
                                                        contentDescription = "Enviar solicitação",
                                                        tint = AmberGold,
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
            }
        }
    }

    if (inspectedPlayer != null) {
        val skin = RoyalCatalog.findSkin(inspectedPlayer.equippedSkinId)
        val alreadyFriend = friends.any { it.friendUid == inspectedPlayer.userId }
        AlertDialog(
            onDismissRequest = onDismissInspect,
            containerColor = Color(0xFF2C1D11),
            titleContentColor = Color(0xFFF4E8D1),
            textContentColor = Color(0xFFD4A373),
            title = { Text(inspectedPlayer.nickname, fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PlayerAvatarFrame(avatarPath = inspectedPlayer.avatarPath, sizeDp = 56)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("ID: ${inspectedPlayer.publicId}", color = AmberGold, fontWeight = FontWeight.Bold)
                            Text("Nível ${inspectedPlayer.level} • ${inspectedPlayer.onlineStatus}")
                            Text("Partidas: ${inspectedPlayer.gamesPlayed} | Vitórias: ${inspectedPlayer.wins}")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AssetImage(skin.pedraAssetPath, contentDescription = skin.name, modifier = Modifier.size(30.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        AssetImage(skin.damaAssetPath, contentDescription = null, modifier = Modifier.size(30.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Skin: ${skin.name}", color = Color(0xFFF4E8D1))
                    }
                }
            },
            confirmButton = {
                if (!alreadyFriend && inspectedPlayer.userId != myProfile.userId) {
                    Button(
                        onClick = {
                            onDismissInspect()
                            onSendRequest(inspectedPlayer)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberGold,
                            contentColor = Color(0xFF1E140A),
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("ADICIONAR AMIGO", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissInspect,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("FECHAR", color = Color(0xFFF4E8D1))
                }
            },
        )
    }

    if (friendToRemove != null) {
        val target = friendToRemove!!
        AlertDialog(
            onDismissRequest = { friendToRemove = null },
            containerColor = Color(0xFF2C1D11),
            titleContentColor = Color(0xFFF4E8D1),
            textContentColor = Color(0xFFD4A373),
            title = { Text("Remover Amigo", fontWeight = FontWeight.Bold) },
            text = { Text("Deseja remover ${target.nickname} (${target.publicId}) da sua lista de amigos?") },
            confirmButton = {
                Button(
                    onClick = {
                        friendToRemove = null
                        onRemoveFriend(target.friendUid, target.nickname)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB71C1C)),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("REMOVER", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { friendToRemove = null },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("CANCELAR", color = Color(0xFFF4E8D1))
                }
            },
        )
    }
}

@Composable
private fun PlayerAvatarFrame(avatarPath: String, sizeDp: Int) {
    Box(
        modifier = Modifier.size(sizeDp.dp),
        contentAlignment = Alignment.Center,
    ) {
        AssetImage(
            assetPath = avatarPath.ifBlank { RoyalCatalog.defaultAvatars.first() },
            contentDescription = null,
            modifier = Modifier
                .size((sizeDp - 8).dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
        AssetImage(
            assetPath = "ui/frames/frame_avatar_gold.png",
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
        )
    }
}

@Composable
private fun EmptySocialCard(title: String, subtitle: String) {
    RoyalAssetFrameCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Transparent),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF4E8D1),
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFD4A373),
            )
        }
    }
}
