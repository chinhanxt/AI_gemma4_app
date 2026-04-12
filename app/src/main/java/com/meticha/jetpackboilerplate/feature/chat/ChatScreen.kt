package com.meticha.jetpackboilerplate.feature.chat

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.meticha.jetpackboilerplate.ai.ModelState
import com.meticha.jetpackboilerplate.ui.components.ImagePicker
import com.meticha.jetpackboilerplate.ui.components.MessageBubble
import com.meticha.jetpackboilerplate.ui.components.VoiceButton
import com.meticha.jetpackboilerplate.voice.SpeechState

@Composable
fun ChatScreen(
    conversationId: Long? = null,
    agentId: Long? = null,
    viewModel: ChatViewModel = hiltViewModel()
) {
    // Set conversation ID when navigating from history
    LaunchedEffect(conversationId) {
        conversationId?.let { viewModel.setConversationId(it) }
    }
    // agentId is loaded by ChatViewModel.init via SavedStateHandle — no additional call needed

    val uiState by viewModel.uiState.collectAsState()
    val messages by viewModel.messages.collectAsState()
    val modelState by viewModel.modelManager.modelState.collectAsState()
    val speechState by viewModel.speechRecognizer.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) viewModel.toggleVoiceMode() }

    LaunchedEffect(messages.size, uiState.streamingResponse) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let { snackbarHostState.showSnackbar(it); viewModel.dismissError() }
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).imePadding()
        ) {
            if (modelState !is ModelState.Ready) {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    when (modelState) {
                        is ModelState.Scanning -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Text(
                                    (modelState as ModelState.Scanning).message,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                        is ModelState.Downloading -> {
                            val dl = modelState as ModelState.Downloading
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (dl.progress > 0f) {
                                    LinearProgressIndicator(
                                        progress = { dl.progress },
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp)
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp)
                                    )
                                }
                                Text(
                                    "Downloading model: ${dl.downloadedMB}MB / ${dl.totalMB}MB",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                        is ModelState.Loading -> {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator()
                                Text("Loading AI model...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        is ModelState.Error -> Text(
                            (modelState as ModelState.Error).message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        else -> {}
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { message ->
                    MessageBubble(content = message.content, isUser = message.role == "USER", imageUri = message.imageUri)
                }
                if (uiState.isGenerating && uiState.streamingResponse.isNotEmpty()) {
                    item { MessageBubble(content = uiState.streamingResponse, isUser = false) }
                }
            }

            if (uiState.isVoiceMode && speechState is SpeechState.PartialResult) {
                Text(
                    text = (speechState as SpeechState.PartialResult).text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }

            if (uiState.attachedImageUri != null) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    AsyncImage(
                        model = uiState.attachedImageUri,
                        contentDescription = "Attached image",
                        modifier = Modifier.size(80.dp).clip(RoundedCornerShape(8.dp))
                    )
                    IconButton(
                        onClick = { viewModel.removeAttachedImage() },
                        modifier = Modifier.align(Alignment.TopEnd).size(24.dp)
                    ) { Icon(Icons.Default.Close, contentDescription = "Remove image", modifier = Modifier.size(16.dp)) }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ImagePicker(onImageSelected = { viewModel.attachImage(it) })
                OutlinedTextField(
                    value = inputText, onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask your tutor...") },
                    shape = RoundedCornerShape(24.dp), maxLines = 4,
                    enabled = modelState is ModelState.Ready && !uiState.isGenerating
                )
                VoiceButton(
                    isListening = uiState.isVoiceMode,
                    onClick = {
                        if (uiState.isVoiceMode) viewModel.toggleVoiceMode()
                        else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                )
                IconButton(
                    onClick = { if (inputText.isNotBlank()) { viewModel.sendMessage(inputText); inputText = "" } },
                    enabled = inputText.isNotBlank() && modelState is ModelState.Ready && !uiState.isGenerating
                ) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send") }
            }
        }
    }
}
