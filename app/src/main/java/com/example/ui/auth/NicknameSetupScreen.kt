package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.validation.NicknameValidationResult
import com.example.data.validation.NicknameValidator

@Composable
fun NicknameSetupScreen(
    isSaving: Boolean,
    serverError: String?,
    onConfirmNickname: (String) -> Unit,
    onSignOutCancel: () -> Unit,
) {
    var nicknameInput by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val displayedError = localError ?: serverError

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
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF2C1D11).copy(alpha = 0.96f),
            border = BorderStroke(1.dp, Color(0xFFD4A373).copy(alpha = 0.55f)),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF3E2723),
                    modifier = Modifier.size(68.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Badge,
                            contentDescription = "Perfil de jogador",
                            tint = Color(0xFFD4A373),
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "ESCOLHA SEU NICKNAME",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFF4E8D1),
                    letterSpacing = 1.4.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Seu nickname e ID público único identificarão você nas partidas. Seu e-mail Google nunca será exibido.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD4A373).copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = nicknameInput,
                    onValueChange = { updated ->
                        if (updated.length <= NicknameValidator.MAX_LENGTH) {
                            nicknameInput = updated
                            localError = null
                        }
                    },
                    label = { Text("Nickname (máx. 12 caracteres)") },
                    supportingText = {
                        Text(
                            text = "${nicknameInput.length}/${NicknameValidator.MAX_LENGTH} • Letras, números e _",
                            color = Color(0xFFD4A373).copy(alpha = 0.8f),
                        )
                    },
                    singleLine = true,
                    enabled = !isSaving,
                    isError = displayedError != null,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color(0xFFF4E8D1),
                        unfocusedTextColor = Color(0xFFF4E8D1),
                        focusedBorderColor = Color(0xFFD4A373),
                        unfocusedBorderColor = Color(0xFFD4A373).copy(alpha = 0.5f),
                        focusedLabelColor = Color(0xFFD4A373),
                        unfocusedLabelColor = Color(0xFFD4A373).copy(alpha = 0.7f),
                        cursorColor = Color(0xFFD4A373),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nickname_input"),
                )

                if (displayedError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = displayedError,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFFF8A80),
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        when (val result = NicknameValidator.validate(nicknameInput)) {
                            is NicknameValidationResult.Invalid -> {
                                localError = result.message
                            }
                            NicknameValidationResult.Valid -> {
                                localError = null
                                onConfirmNickname(nicknameInput.trim())
                            }
                        }
                    },
                    enabled = !isSaving && nicknameInput.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD4A373),
                        contentColor = Color(0xFF1E140A),
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_nickname_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color(0xFF1E140A),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = "CRIAR PERFIL",
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                TextButton(
                    onClick = onSignOutCancel,
                    enabled = !isSaving,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cancel_onboarding_sign_out"),
                ) {
                    Text(
                        text = "Sair e usar outra conta",
                        color = Color(0xFFD4A373),
                    )
                }
            }
        }
    }
}
