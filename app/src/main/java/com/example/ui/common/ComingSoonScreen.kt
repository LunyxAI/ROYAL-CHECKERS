package com.example.ui.common

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.AudioManager
import com.example.audio.SfxEvent

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComingSoonScreen(
    featureTitle: String = "EM BREVE",
    description: String = "Esta área está sendo cuidadosamente preparada para oferecer a melhor experiência clássica no Royal Checkers.",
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
                            text = "EM BREVE",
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
                            modifier = Modifier.testTag("coming_soon_back_button")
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
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF2C1D11).copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, Color(0xFFD4A373).copy(alpha = 0.45f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 440.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF3E2723),
                            modifier = Modifier.size(72.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.HourglassTop,
                                    contentDescription = "Em breve",
                                    tint = Color(0xFFD4A373),
                                    modifier = Modifier.size(36.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "EM BREVE",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFD4A373),
                            letterSpacing = 2.sp,
                            textAlign = TextAlign.Center,
                        )
                        if (featureTitle != "EM BREVE") {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = featureTitle.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFF4E8D1),
                                letterSpacing = 1.2.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFF4E8D1).copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(26.dp))
                        Button(
                            onClick = {
                                AudioManager.playSfx(SfxEvent.BUTTON_CLICK)
                                onBack()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFD4A373),
                                contentColor = Color(0xFF1E140A),
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("coming_soon_return_button"),
                        ) {
                            Text(
                                text = "VOLTAR",
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}
