package com.example.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AuraTopBar
import com.example.ui.components.ChatBubble
import com.example.ui.components.ChatInputBar
import com.example.ui.components.MemorySheet
import com.example.ui.components.PrivacyDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.components.VideoLinkDialog
import com.example.ui.theme.AuraPrimary
import com.example.ui.viewmodel.AuraUiState
import com.example.ui.viewmodel.AuraViewModel

@Composable
fun AuraScreen(
    viewModel: AuraViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val approvedInsights by viewModel.approvedInsights.collectAsStateWithLifecycle()
    val pendingCandidates by viewModel.pendingCandidates.collectAsStateWithLifecycle()
    val paymentVerifications by viewModel.paymentVerifications.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val inputText by viewModel.inputText.collectAsStateWithLifecycle()
    val selectedBitmap by viewModel.selectedImageBitmap.collectAsStateWithLifecycle()
    val selectedVideoLink by viewModel.selectedVideoLink.collectAsStateWithLifecycle()
    val isPaymentMode by viewModel.isPaymentMode.collectAsStateWithLifecycle()
    val isMemoryEnabled by viewModel.isMemoryEnabled.collectAsStateWithLifecycle()

    val showMemorySheet by viewModel.showMemorySheet.collectAsStateWithLifecycle()
    val showVideoDialog by viewModel.showVideoDialog.collectAsStateWithLifecycle()
    val showPrivacyDialog by viewModel.showPrivacyDialog.collectAsStateWithLifecycle()
    val showSettingsDialog by viewModel.showSettingsDialog.collectAsStateWithLifecycle()

    val listState = rememberLazyListState()

    // Auto-scroll to the latest message whenever messages update
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            AuraTopBar(
                onOpenMemorySheet = { viewModel.toggleMemorySheet(true) },
                onOpenPrivacyDialog = { viewModel.togglePrivacyDialog(true) },
                onOpenSettingsDialog = { viewModel.toggleSettingsDialog(true) }
            )
        },
        bottomBar = {
            ChatInputBar(
                inputText = inputText,
                onInputTextChanged = viewModel::onInputTextChanged,
                onSendMessage = viewModel::sendCurrentMessage,
                onQuickPrompt = viewModel::sendQuickPrompt,
                isAnalyzing = uiState is AuraUiState.Sending,
                selectedBitmap = selectedBitmap,
                selectedVideoLink = selectedVideoLink,
                isPaymentMode = isPaymentMode,
                onClearMedia = viewModel::clearSelectedMedia,
                onImageSelected = viewModel::handleImageUriSelected,
                onOpenVideoDialog = { viewModel.toggleVideoDialog(true) },
                onTogglePaymentMode = viewModel::togglePaymentMode
            )
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("aura_screen")
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Error banner if any
                AnimatedVisibility(
                    visible = uiState is AuraUiState.Error,
                    enter = slideInVertically(),
                    exit = slideOutVertically()
                ) {
                    val errorMessage = (uiState as? AuraUiState.Error)?.message ?: ""
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.errorContainer)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorMessage,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = viewModel::dismissError,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Dismiss",
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                // Chat Messages LazyColumn
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .testTag("chat_messages_list")
                ) {
                    items(
                        items = messages,
                        key = { it.id }
                    ) { message ->
                        ChatBubble(
                            message = message,
                            onRetry = { msgId -> viewModel.retryFailedMessage(msgId) }
                        )
                    }

                    // Loading indicator if Aura is reflecting
                    if (uiState is AuraUiState.Sending) {
                        item(key = "aura_reflecting_indicator") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = AuraPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Aura is listening and reflecting...",
                                    fontSize = 12.5.sp,
                                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                                    color = AuraPrimary
                                )
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }

    // Memory Sheet
    if (showMemorySheet) {
        MemorySheet(
            approvedInsights = approvedInsights,
            pendingCandidates = pendingCandidates,
            payments = paymentVerifications,
            onApproveMemory = viewModel::approveMemory,
            onDeleteMemory = viewModel::deleteMemory,
            onDismiss = { viewModel.toggleMemorySheet(false) }
        )
    }

    // Video Link Discussion Dialog
    if (showVideoDialog) {
        VideoLinkDialog(
            onDismiss = { viewModel.toggleVideoDialog(false) },
            onSubmitLink = viewModel::setVideoLink
        )
    }

    // Privacy Dialog
    if (showPrivacyDialog) {
        PrivacyDialog(
            onDismiss = { viewModel.togglePrivacyDialog(false) }
        )
    }

    // Settings & Data Dialog
    if (showSettingsDialog) {
        SettingsDialog(
            isMemoryEnabled = isMemoryEnabled,
            onToggleMemoryEnabled = viewModel::setMemorySystemEnabled,
            onClearHistory = viewModel::clearAllHistory,
            onClearMemories = viewModel::clearAllMemories,
            onResetAllData = viewModel::resetAllData,
            onDismiss = { viewModel.toggleSettingsDialog(false) }
        )
    }
}
