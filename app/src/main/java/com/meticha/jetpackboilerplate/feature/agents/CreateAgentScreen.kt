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
    "socratic" to "Socratic",
    "direct" to "Direct",
    "stepbystep" to "Step-by-step"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateAgentScreen(
    onNavigateBack: () -> Unit,
    onAgentCreated: (agentId: Long) -> Unit,
    viewModel: CreateAgentViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    // Navigate away after successful save
    LaunchedEffect(uiState.savedAgentId) {
        uiState.savedAgentId?.let { id -> onAgentCreated(id) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Agent") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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

            // --- Name ---
            OutlinedTextField(
                value = uiState.name,
                onValueChange = viewModel::setName,
                label = { Text("Agent name") },
                placeholder = { Text("e.g., Biology Tutor") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // --- Style selector ---
            Text("Response style", style = MaterialTheme.typography.labelLarge)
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

            // --- Simple / Advanced toggle ---
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Advanced mode", style = MaterialTheme.typography.labelLarge)
                Switch(
                    checked = uiState.isAdvancedMode,
                    onCheckedChange = viewModel::setAdvancedMode
                )
            }

            if (!uiState.isAdvancedMode) {
                // Simple mode
                OutlinedTextField(
                    value = uiState.expertise,
                    onValueChange = viewModel::setExpertise,
                    label = { Text("Expertise") },
                    placeholder = { Text("e.g., Organic Chemistry") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.language,
                    onValueChange = viewModel::setLanguage,
                    label = { Text("Language") },
                    placeholder = { Text("e.g., English") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = uiState.extraInstructions,
                    onValueChange = viewModel::setExtraInstructions,
                    label = { Text("Extra instructions (optional)") },
                    placeholder = { Text("e.g., Always use real-world examples.") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                if (uiState.generatedSystemPrompt.isNotBlank()) {
                    Text(
                        text = "Preview: ${uiState.generatedSystemPrompt}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // Advanced mode
                OutlinedTextField(
                    value = uiState.systemPrompt,
                    onValueChange = viewModel::setSystemPrompt,
                    label = { Text("System prompt") },
                    placeholder = { Text("You are an expert tutor in...") },
                    minLines = 5,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // --- Greeting ---
            OutlinedTextField(
                value = uiState.greeting,
                onValueChange = viewModel::setGreeting,
                label = { Text("Greeting (optional)") },
                placeholder = { Text("Hi! I'm your tutor. What would you like to learn?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            // --- Create button ---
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
                Text(if (uiState.isSaving) "Creating..." else "Create Agent")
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
