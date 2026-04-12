package com.meticha.jetpackboilerplate.feature.agents

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel

private val STYLE_OPTIONS = listOf(
    "socratic" to "Socratic (Hỏi gợi ý)",
    "direct" to "Trả lời thẳng",
    "stepbystep" to "Từng bước"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAgentScreen(
    onNavigateBack: () -> Unit,
    onAgentCreated: (agentId: Long) -> Unit,
    agentId: Long? = null,
    viewModel: CreateAgentViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // Load existing agent if editing
    LaunchedEffect(agentId) {
        agentId?.let { viewModel.loadAgent(it) }
    }

    // Navigate away after successful save
    LaunchedEffect(uiState.savedAgentId) {
        uiState.savedAgentId?.let { id -> onAgentCreated(id) }
    }

    val isEditMode = agentId != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditMode) "Chỉnh sửa gia sư" else "Tạo gia sư") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(Modifier.height(4.dp))

            // --- Tên gia sư ---
            OutlinedTextField(
                value = uiState.name,
                onValueChange = viewModel::setName,
                label = { Text("Tên gia sư") },
                placeholder = { Text("VD: Gia sư Sinh học") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // --- Phong cách ---
            Text("Phong cách", style = MaterialTheme.typography.labelLarge)
            Column(modifier = Modifier.selectableGroup()) {
                STYLE_OPTIONS.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = uiState.style == value,
                                onClick = { viewModel.setStyle(value) },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = uiState.style == value,
                            onClick = null
                        )
                        Text(
                            text = label,
                            modifier = Modifier.padding(start = 8.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // --- Chế độ nâng cao ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Chế độ nâng cao", style = MaterialTheme.typography.labelLarge)
                Switch(
                    checked = uiState.isAdvancedMode,
                    onCheckedChange = viewModel::setAdvancedMode
                )
            }

            if (!uiState.isAdvancedMode) {
                // Chế độ đơn giản
                OutlinedTextField(
                    value = uiState.expertise,
                    onValueChange = viewModel::setExpertise,
                    label = { Text("Chuyên môn") },
                    placeholder = { Text("VD: Hóa học hữu cơ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.language,
                    onValueChange = viewModel::setLanguage,
                    label = { Text("Ngôn ngữ") },
                    placeholder = { Text("VD: Tiếng Việt") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.extraInstructions,
                    onValueChange = viewModel::setExtraInstructions,
                    label = { Text("Hướng dẫn thêm (tùy chọn)") },
                    placeholder = { Text("VD: Luôn dùng ví dụ thực tế.") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                if (uiState.generatedSystemPrompt.isNotBlank()) {
                    Text(
                        text = "Xem trước: ${uiState.generatedSystemPrompt}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // Chế độ nâng cao
                OutlinedTextField(
                    value = uiState.systemPrompt,
                    onValueChange = viewModel::setSystemPrompt,
                    label = { Text("Prompt hệ thống") },
                    placeholder = { Text("Bạn là gia sư chuyên về...") },
                    minLines = 5,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // --- Lời chào ---
            OutlinedTextField(
                value = uiState.greeting,
                onValueChange = viewModel::setGreeting,
                label = { Text("Lời chào (tùy chọn)") },
                placeholder = { Text("Xin chào! Tôi là gia sư của bạn. Bạn muốn học gì?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            // --- Nút tạo/lưu ---
            Button(
                onClick = viewModel::createAgent,
                enabled = uiState.canCreate && !uiState.isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.padding(end = 8.dp),
                        strokeWidth = 2.dp
                    )
                }
                Text(
                    when {
                        uiState.isSaving && isEditMode -> "Đang lưu..."
                        uiState.isSaving -> "Đang tạo..."
                        isEditMode -> "Lưu"
                        else -> "Tạo"
                    }
                )
            }

            uiState.error?.let { error ->
                Text(
                    text = error,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
