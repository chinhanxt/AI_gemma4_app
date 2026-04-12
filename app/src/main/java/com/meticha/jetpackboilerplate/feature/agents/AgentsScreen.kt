package com.meticha.jetpackboilerplate.feature.agents

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.meticha.jetpackboilerplate.data.local.entity.AgentEntity

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AgentsScreen(
    onNavigateToChat: (agentId: Long) -> Unit,
    onNavigateToCreateAgent: () -> Unit,
    onNavigateToEditAgent: (agentId: Long) -> Unit,
    viewModel: AgentsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var agentToDelete by remember { mutableStateOf<AgentEntity?>(null) }
    var agentForOptions by remember { mutableStateOf<AgentEntity?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Gia sư AI") }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onNavigateToCreateAgent) {
                Icon(Icons.Default.Add, contentDescription = "Tạo gia sư")
            }
        }
    ) { padding ->
        if (uiState.presetAgents.isEmpty() && uiState.myAgents.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.School,
                        contentDescription = null,
                        modifier = Modifier.padding(bottom = 16.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Chưa có gia sư nào",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Nhấn + để tạo gia sư AI đầu tiên",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(padding)
            ) {
                if (uiState.presetAgents.isNotEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        SectionHeader("GIA SƯ CÓ SẴN")
                    }
                    items(uiState.presetAgents, key = { it.id }) { agent ->
                        AgentCard(
                            agent = agent,
                            onClick = { onNavigateToChat(agent.id) },
                            onLongClick = { agentForOptions = agent }
                        )
                    }
                }

                if (uiState.myAgents.isNotEmpty()) {
                    item(span = { GridItemSpan(2) }) {
                        SectionHeader("GIA SƯ CỦA TÔI")
                    }
                    items(uiState.myAgents, key = { it.id }) { agent ->
                        AgentCard(
                            agent = agent,
                            onClick = { onNavigateToChat(agent.id) },
                            onLongClick = { agentForOptions = agent }
                        )
                    }
                }
            }
        }
    }

    // Options dialog (Edit / Delete)
    agentForOptions?.let { agent ->
        AlertDialog(
            onDismissRequest = { agentForOptions = null },
            title = { Text(agent.name) },
            text = { Text("Bạn muốn làm gì với gia sư này?") },
            confirmButton = {
                TextButton(onClick = {
                    agentForOptions = null
                    onNavigateToEditAgent(agent.id)
                }) { Text("Chỉnh sửa") }
            },
            dismissButton = {
                TextButton(onClick = {
                    agentForOptions = null
                    agentToDelete = agent
                }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
            }
        )
    }

    // Delete confirmation dialog
    agentToDelete?.let { agent ->
        AlertDialog(
            onDismissRequest = { agentToDelete = null },
            title = { Text("Xóa gia sư") },
            text = { Text("Xóa \"${agent.name}\"? Không thể hoàn tác.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAgent(agent.id)
                    agentToDelete = null
                }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { agentToDelete = null }) { Text("Hủy") }
            }
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AgentCard(
    agent: AgentEntity,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?
) {
    val containerColor = agent.color?.let { Color(it) }
        ?: MaterialTheme.colorScheme.surfaceVariant

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.School,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = agent.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}
