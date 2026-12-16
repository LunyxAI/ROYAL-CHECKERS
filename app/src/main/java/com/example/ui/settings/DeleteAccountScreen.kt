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
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.example.data.auth.reauthenticateWithGoogle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeleteAccountScreen(
    nickname: String,
    publicId: String,
    onDeleteAccount: suspend (String?) -> Result<Unit>,
    onAccountDeleted: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(enabled = true) { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var confirmationInput by remember { mutableStateOf("") }
    var isDeleting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val canConfirm = confirmationInput == "EXCLUIR" && !isDeleting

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
                            text = "EXCLUIR CONTA",
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp,
                            color = Color(0xFFD4A373),
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = { if (!isDeleting) onBack() },
                            modifier = Modifier.testTag("delete_account_back_button"),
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
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFF2C1D11).copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, Color(0xFFB7410E).copy(alpha = 0.75f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF5A1E14),
                            modifier = Modifier.size(64.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = "Aviso de exclusão permanente",
                                    tint = Color(0xFFFFB4A9),
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "AÇÃO PERMANENTE E IRREVERSÍVEL",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFFFB4A9),
                            letterSpacing = 1.sp,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "Você está prestes a excluir permanentemente a conta de $nickname ($publicId).",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFF4E8D1),
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Todos os seus dados serão apagados definitivamente do servidor e do Firebase Authentication, incluindo seu perfil, nickname, ID público, preferências e progresso.\n\nEsta operação não pode ser desfeita. Caso entre novamente com o mesmo e-mail Google no futuro, uma nova conta será criada do zero.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD4A373).copy(alpha = 0.9f),
                            textAlign = TextAlign.Center,
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        OutlinedTextField(
                            value = confirmationInput,
                            onValueChange = {
                                confirmationInput = it
                                errorMessage = null
                            },
                            label = { Text("Digite exatamente EXCLUIR") },
                            placeholder = { Text("EXCLUIR") },
                            singleLine = true,
                            enabled = !isDeleting,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color(0xFFF4E8D1),
                                unfocusedTextColor = Color(0xFFF4E8D1),
                                focusedBorderColor = Color(0xFFFF8A80),
                                unfocusedBorderColor = Color(0xFFD4A373).copy(alpha = 0.5f),
                                focusedLabelColor = Color(0xFFFFB4A9),
                                unfocusedLabelColor = Color(0xFFD4A373).copy(alpha = 0.7f),
                                cursorColor = Color(0xFFFFB4A9),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_confirmation_input"),
                        )

                        if (errorMessage != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF5A1E14).copy(alpha = 0.9f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = errorMessage!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFFDAD6),
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Button(
                            onClick = {
                                if (!canConfirm) return@Button
                                isDeleting = true
                                errorMessage = null
                                scope.launch {
                                    try {
                                        val reauthResult = reauthenticateWithGoogle(context, credentialManager)
                                        if (reauthResult.isFailure) {
                                            isDeleting = false
                                            errorMessage = reauthResult.exceptionOrNull()?.localizedMessage
                                                ?: "Não foi possível verificar sua identidade Google."
                                            return@launch
                                        }

                                        val deleteResult = onDeleteAccount(publicId)
                                        if (deleteResult.isFailure) {
                                            isDeleting = false
                                            errorMessage = deleteResult.exceptionOrNull()?.localizedMessage
                                                ?: "Falha ao excluir a conta no servidor. Tente novamente."
                                            return@launch
                                        }

                                        withContext(NonCancellable) {
                                            try {
                                                credentialManager.clearCredentialState(ClearCredentialStateRequest())
                                            } catch (_: Exception) {
                                            }
                                        }
                                        isDeleting = false
                                        onAccountDeleted()
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        isDeleting = false
                                        errorMessage = e.localizedMessage
                                            ?: "Erro inesperado ao excluir a conta."
                                    }
                                }
                            },
                            enabled = canConfirm,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFB7410E),
                                contentColor = Color(0xFFF4E8D1),
                                disabledContainerColor = Color(0xFF4A3525),
                                disabledContentColor = Color(0xFFD4A373).copy(alpha = 0.45f),
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("confirm_permanent_delete_button"),
                        ) {
                            if (isDeleting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = Color(0xFFF4E8D1),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text(
                                    text = "CONFIRMAR EXCLUSÃO PERMANENTE",
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = onBack,
                            enabled = !isDeleting,
                            border = BorderStroke(1.dp, Color(0xFFD4A373).copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("cancel_delete_account_button"),
                        ) {
                            Text(
                                text = "CANCELAR",
                                color = Color(0xFFF4E8D1),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}
