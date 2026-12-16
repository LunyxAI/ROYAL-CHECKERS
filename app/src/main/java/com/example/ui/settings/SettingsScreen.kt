package com.example.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioManager
import com.example.audio.SfxEvent
import com.example.data.model.AccountType
import com.example.data.model.UserProfile
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    userProfile: UserProfile?,
    soundEnabled: Boolean,
    musicEnabled: Boolean,
    sfxVolume: Float,
    musicVolume: Float,
    vibrationEnabled: Boolean,
    notificationsEnabled: Boolean,
    onSettingsChanged: (
        sound: Boolean,
        music: Boolean,
        sfxVolume: Float,
        musicVolume: Float,
        vibration: Boolean,
        notifications: Boolean,
    ) -> Unit,
    onLiveAudioPreview: (
        sound: Boolean,
        music: Boolean,
        sfxVolume: Float,
        musicVolume: Float,
    ) -> Unit = { _, _, _, _ -> },
    onSignOut: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    var draftSfxVol by remember(sfxVolume) { mutableFloatStateOf(sfxVolume.coerceIn(0f, 1f)) }
    var draftMusicVol by remember(musicVolume) { mutableFloatStateOf(musicVolume.coerceIn(0f, 1f)) }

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
                            text = "CONFIGURAÇÕES",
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
                            modifier = Modifier.testTag("settings_back_button"),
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
                        navigationIconContentColor = Color(0xFFD4A373),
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
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                // Account Section ("MINHA CONTA")
                AccountSectionCard(
                    userProfile = userProfile,
                    onSignOut = {
                        AudioManager.playSfx(SfxEvent.BUTTON_CLICK)
                        onSignOut()
                    },
                    onRequestDeleteAccount = {
                        AudioManager.playSfx(SfxEvent.BUTTON_CLICK)
                        onRequestDeleteAccount()
                    },
                )

                Text(
                    text = "PREFERÊNCIAS DO JOGO",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFD4A373),
                    letterSpacing = 1.4.sp,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                )

                AudioSettingCard(
                    title = "EFEITOS SONOROS",
                    subtitle = "Sons de movimento e captura de peças",
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    checked = soundEnabled,
                    volume = draftSfxVol,
                    switchTestTag = "settings_sfx_switch",
                    sliderTestTag = "settings_sfx_slider",
                    onCheckedChange = { newVal ->
                        AudioManager.playSfx(SfxEvent.BUTTON_CLICK)
                        onSettingsChanged(
                            newVal,
                            musicEnabled,
                            draftSfxVol,
                            draftMusicVol,
                            vibrationEnabled,
                            notificationsEnabled,
                        )
                    },
                    onVolumeChange = { newVol ->
                        draftSfxVol = newVol
                        onLiveAudioPreview(soundEnabled, musicEnabled, newVol, draftMusicVol)
                    },
                    onVolumeChangeFinished = {
                        onSettingsChanged(
                            soundEnabled,
                            musicEnabled,
                            draftSfxVol,
                            draftMusicVol,
                            vibrationEnabled,
                            notificationsEnabled,
                        )
                    },
                )

                AudioSettingCard(
                    title = "MÚSICA",
                    subtitle = "Trilha sonora clássica do salão e das partidas",
                    icon = Icons.Default.MusicNote,
                    checked = musicEnabled,
                    volume = draftMusicVol,
                    switchTestTag = "settings_music_switch",
                    sliderTestTag = "settings_music_slider",
                    onCheckedChange = { newVal ->
                        AudioManager.playSfx(SfxEvent.BUTTON_CLICK)
                        onSettingsChanged(
                            soundEnabled,
                            newVal,
                            draftSfxVol,
                            draftMusicVol,
                            vibrationEnabled,
                            notificationsEnabled,
                        )
                    },
                    onVolumeChange = { newVol ->
                        draftMusicVol = newVol
                        onLiveAudioPreview(soundEnabled, musicEnabled, draftSfxVol, newVol)
                    },
                    onVolumeChangeFinished = {
                        onSettingsChanged(
                            soundEnabled,
                            musicEnabled,
                            draftSfxVol,
                            draftMusicVol,
                            vibrationEnabled,
                            notificationsEnabled,
                        )
                    },
                )

                SettingCard(
                    title = "VIBRAÇÃO",
                    subtitle = "Vibrar ao mover ou capturar",
                    icon = Icons.Default.Vibration,
                    checked = vibrationEnabled,
                    onCheckedChange = { newVal ->
                        AudioManager.playSfx(SfxEvent.BUTTON_CLICK)
                        onSettingsChanged(
                            soundEnabled,
                            musicEnabled,
                            draftSfxVol,
                            draftMusicVol,
                            newVal,
                            notificationsEnabled,
                        )
                    },
                )

                SettingCard(
                    title = "NOTIFICAÇÕES DE TURNO",
                    subtitle = "Avisar quando for sua vez no jogo online",
                    icon = Icons.Default.Notifications,
                    checked = notificationsEnabled,
                    onCheckedChange = { newVal ->
                        AudioManager.playSfx(SfxEvent.BUTTON_CLICK)
                        onSettingsChanged(
                            soundEnabled,
                            musicEnabled,
                            draftSfxVol,
                            draftMusicVol,
                            vibrationEnabled,
                            newVal,
                        )
                    },
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun AccountSectionCard(
    userProfile: UserProfile?,
    onSignOut: () -> Unit,
    onRequestDeleteAccount: () -> Unit,
) {
    Text(
        text = "MINHA CONTA",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = Color(0xFFD4A373),
        letterSpacing = 1.4.sp,
        modifier = Modifier.padding(start = 4.dp),
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF2C1D11).copy(alpha = 0.92f),
        border = BorderStroke(1.dp, Color(0xFFD4A373).copy(alpha = 0.35f)),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (userProfile == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF3E2723),
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Conta",
                            tint = Color(0xFFD4A373),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "NENHUMA CONTA CONECTADA",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF4E8D1),
                        letterSpacing = 0.8.sp,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Volte ao menu principal para entrar com sua conta Google e salvar seu perfil.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD4A373).copy(alpha = 0.85f),
                    )
                }
            }
        } else {
            val isGoogleAccount = userProfile.resolvedAccountType() == AccountType.GOOGLE
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF3E2723),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Conta conectada",
                                tint = Color(0xFFD4A373),
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userProfile.nickname,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF4E8D1),
                            letterSpacing = 0.8.sp,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isGoogleAccount) "Conta Google conectada" else "Conta Convidado",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD4A373).copy(alpha = 0.85f),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E140A).copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "ID DO JOGADOR",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFD4A373).copy(alpha = 0.85f),
                            letterSpacing = 1.sp,
                        )
                        Text(
                            text = userProfile.publicId,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFF4E8D1),
                            letterSpacing = 1.4.sp,
                            modifier = Modifier.testTag("settings_player_public_id"),
                        )
                    }
                }

                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, Color(0xFFD4A373).copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = Color(0xFFD4A373),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SAIR DA CONTA",
                        color = Color(0xFFF4E8D1),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                    )
                }

                if (isGoogleAccount) {
                    OutlinedButton(
                        onClick = onRequestDeleteAccount,
                        border = BorderStroke(1.dp, Color(0xFFB7410E).copy(alpha = 0.8f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("delete_account_entry_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteForever,
                            contentDescription = null,
                            tint = Color(0xFFFF8A80),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "EXCLUIR CONTA PERMANENTEMENTE",
                            color = Color(0xFFFFB4A9),
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioSettingCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    volume: Float,
    switchTestTag: String,
    sliderTestTag: String,
    onCheckedChange: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onVolumeChangeFinished: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF2C1D11).copy(alpha = 0.9f),
        border = BorderStroke(1.dp, Color(0xFFD4A373).copy(alpha = 0.25f)),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF3E2723),
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = Color(0xFFD4A373),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF4E8D1),
                            letterSpacing = 1.sp,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD4A373).copy(alpha = 0.8f),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = checked,
                    onCheckedChange = onCheckedChange,
                    modifier = Modifier.testTag(switchTestTag),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF1E140A),
                        checkedTrackColor = Color(0xFFD4A373),
                        uncheckedThumbColor = Color(0xFF6B584C),
                        uncheckedTrackColor = Color(0xFF3E2723),
                    ),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Volume",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFD4A373).copy(alpha = if (checked) 0.9f else 0.45f),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Slider(
                    value = volume,
                    onValueChange = onVolumeChange,
                    onValueChangeFinished = onVolumeChangeFinished,
                    enabled = checked,
                    valueRange = 0f..1f,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(sliderTestTag),
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFD4A373),
                        activeTrackColor = Color(0xFFD4A373),
                        inactiveTrackColor = Color(0xFF3E2723),
                        disabledThumbColor = Color(0xFF6B584C),
                        disabledActiveTrackColor = Color(0xFF5A4535),
                        disabledInactiveTrackColor = Color(0xFF28190E),
                    ),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${(volume * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (checked) Color(0xFFF4E8D1) else Color(0xFF6B584C),
                    modifier = Modifier.widthIn(min = 38.dp),
                )
            }
        }
    }
}

@Composable
fun SettingCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF2C1D11).copy(alpha = 0.9f),
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF3E2723),
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color(0xFFD4A373),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF4E8D1),
                        letterSpacing = 1.sp,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD4A373).copy(alpha = 0.8f),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF1E140A),
                    checkedTrackColor = Color(0xFFD4A373),
                    uncheckedThumbColor = Color(0xFF6B584C),
                    uncheckedTrackColor = Color(0xFF3E2723),
                ),
            )
        }
    }
}
