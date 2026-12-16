package com.example.ui.rules

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesScreen(
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Regras do Jogo", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ParchmentDark,
                    titleContentColor = WoodDark,
                    navigationIconContentColor = WoodDark
                )
            )
        },
        containerColor = ParchmentCream
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                RuleCard(
                    title = "1. Tabuleiro e Peças",
                    description = "O jogo é disputado em um tabuleiro de 8x8 casas, com 12 pedras para cada jogador. As peças movem-se apenas nas casas escuras, sempre em diagonal para a frente."
                )
            }
            item {
                RuleCard(
                    title = "2. Captura (Comer Peças)",
                    description = "Se uma peça adversária estiver em uma casa adjacente e houver uma casa vazia logo atrás dela, você pode saltar sobre ela para capturá-la. A captura é obrigatória nas regras clássicas."
                )
            }
            item {
                RuleCard(
                    title = "3. A Dama (Dama Coroada)",
                    description = "Quando uma pedra alcança a última linha do tabuleiro do adversário, ela é coroada Dama. A Dama pode mover-se e capturar em qualquer número de casas livres na diagonal, tanto para frente quanto para trás."
                )
            }
            item {
                RuleCard(
                    title = "4. Condição de Vitória",
                    description = "Vence o jogador que capturar todas as peças do adversário ou deixar o oponente sem movimentos possíveis (bloqueio)."
                )
            }
        }
    }
}

@Composable
fun RuleCard(title: String, description: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ParchmentDark,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = WoodBrown,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = WoodDark
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}
