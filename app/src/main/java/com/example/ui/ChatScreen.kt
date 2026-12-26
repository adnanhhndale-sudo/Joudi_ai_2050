package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.AiMode
import com.example.data.MessageRole
import com.example.ui.components.ChatComposer
import com.example.ui.components.ConversationDrawerContent
import com.example.ui.components.EmptyStateHero
import com.example.ui.components.MessageItem
import com.example.ui.components.SettingsBottomSheet
import com.example.ui.theme.CyberGreen
import com.example.ui.theme.CyberGreenContainer
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.OfflineAmber
import com.example.ui.theme.OfflineAmberContainer
import com.example.ui.theme.SpaceGrotesk
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import kotlinx.coroutines.launch

@Composable
fun ChatScreen(viewModel: ChatViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val copiedMsg = stringResource(R.string.copied_snackbar)

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.startVoiceInput()
        } else {
            viewModel.reportMicPermissionDenied()
        }
    }

    val modelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.linkLocalModelFile(uri)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is UiEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    val handleStartVoice = {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.startVoiceInput()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val handleCopy: (String) -> Unit = { text ->
        clipboard.setText(AnnotatedString(text))
        viewModel.emitNotice(copiedMsg)
    }

    val handleShare: (String) -> Unit = { text ->
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(shareIntent, "JOUD AI 2050"))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 840.dp

        val drawerContent: @Composable () -> Unit = {
            ConversationDrawerContent(
                conversations = state.filteredConversations,
                activeConversationId = state.activeConversationId,
                searchQuery = state.searchQuery,
                selectedMode = state.selectedMode,
                isNetworkOnline = state.isNetworkOnline,
                onSearchChanged = viewModel::onSearchQueryChanged,
                onNewChat = {
                    viewModel.startNewChat()
                    if (!isWideScreen) scope.launch { drawerState.close() }
                },
                onSelectConversation = { id ->
                    viewModel.selectConversation(id)
                    if (!isWideScreen) scope.launch { drawerState.close() }
                },
                onRenameConversation = viewModel::requestRename,
                onTogglePin = viewModel::togglePin,
                onDeleteConversation = viewModel::requestDelete,
                onOpenSettings = {
                    if (!isWideScreen) scope.launch { drawerState.close() }
                    viewModel.openSettings()
                }
            )
        }

        val chatBody: @Composable () -> Unit = {
            Scaffold(
                containerColor = ObsidianVoid,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    JoudTopBar(
                        conversationTitle = state.activeConversationTitle,
                        selectedMode = state.selectedMode,
                        isNetworkOnline = state.isNetworkOnline,
                        showMenuButton = !isWideScreen,
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onToggleMode = viewModel::toggleMode,
                        onNewChat = viewModel::startNewChat,
                        onOpenSettings = viewModel::openSettings
                    )
                },
                bottomBar = {
                    ChatComposer(
                        inputText = state.inputText,
                        selectedMode = state.selectedMode,
                        isGenerating = state.isGenerating,
                        voiceState = state.voiceState,
                        onInputChanged = viewModel::onInputChanged,
                        onSend = viewModel::sendMessage,
                        onStopGeneration = viewModel::stopGeneration,
                        onStartVoice = handleStartVoice,
                        onStopVoice = viewModel::stopVoiceInput
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    // Offline warning banner when user is in Online Gemini mode without internet
                    AnimatedVisibility(
                        visible = state.selectedMode == AiMode.ONLINE && !state.isNetworkOnline,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        OfflineWarningBanner(
                            onSwitchToOffline = { viewModel.selectMode(AiMode.OFFLINE) }
                        )
                    }

                    if (state.messages.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            EmptyStateHero(
                                selectedMode = state.selectedMode,
                                isNetworkOnline = state.isNetworkOnline,
                                onQuickPromptClick = viewModel::sendQuickPrompt
                            )
                        }
                    } else {
                        val listState = rememberLazyListState()
                        val lastAssistantId = state.messages
                            .lastOrNull { it.role == MessageRole.ASSISTANT }
                            ?.id

                        LaunchedEffect(state.messages.size, state.streamingBuffer.length) {
                            if (state.messages.isNotEmpty()) {
                                listState.animateScrollToItem(state.messages.lastIndex)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 760.dp),
                                contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp)
                            ) {
                                itemsIndexed(
                                    items = state.messages,
                                    key = { _, msg -> msg.id }
                                ) { _, msg ->
                                    MessageItem(
                                        message = msg,
                                        isLastAssistantMessage = msg.id == lastAssistantId,
                                        isSpeaking = state.voiceState.speakingMessageId == msg.id,
                                        isGenerating = state.isGenerating,
                                        onCopy = handleCopy,
                                        onShare = handleShare,
                                        onRegenerate = viewModel::regenerateLastResponse,
                                        onReadAloud = viewModel::toggleReadAloud,
                                        onSwitchToOffline = { viewModel.selectMode(AiMode.OFFLINE) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isWideScreen) {
            PermanentNavigationDrawer(
                drawerContent = {
                    PermanentDrawerSheet(
                        drawerContainerColor = ObsidianBase,
                        drawerContentColor = TextPrimary
                    ) {
                        drawerContent()
                    }
                },
                content = chatBody
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = ObsidianBase,
                        drawerContentColor = TextPrimary
                    ) {
                        drawerContent()
                    }
                },
                content = chatBody
            )
        }
    }

    // Settings & Offline Model Sheet
    if (state.isSettingsOpen) {
        SettingsBottomSheet(
            selectedMode = state.selectedMode,
            isNetworkOnline = state.isNetworkOnline,
            voiceLanguage = state.voiceLanguage,
            deviceReadiness = state.deviceReadiness,
            onSelectMode = viewModel::selectMode,
            onSelectVoiceLanguage = viewModel::selectVoiceLanguage,
            onImportLocalModel = { modelPickerLauncher.launch(arrayOf("*/*")) },
            onClearLocalModel = viewModel::clearLocalModelRef,
            onRequestClearAll = viewModel::requestClearAll,
            onDismiss = viewModel::closeSettings
        )
    }

    // Rename Conversation Dialog
    state.renameTarget?.let { target ->
        var draftTitle by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = viewModel::dismissRename,
            containerColor = ObsidianSurfaceHigh,
            title = { Text(stringResource(R.string.rename_dialog_title), color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.rename_hint), color = TextTertiary) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberGreen,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = CyberGreen
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.confirmRename(draftTitle) },
                    colors = ButtonDefaults.textButtonColors(contentColor = CyberGreen)
                ) {
                    Text(stringResource(R.string.confirm_save))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissRename,
                    colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // Delete Conversation Dialog
    state.deleteTarget?.let {
        AlertDialog(
            onDismissRequest = viewModel::dismissDelete,
            containerColor = ObsidianSurfaceHigh,
            title = { Text(stringResource(R.string.delete_dialog_title), color = TextPrimary) },
            text = { Text(stringResource(R.string.delete_dialog_body), color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = ErrorCoral)
                ) {
                    Text(stringResource(R.string.confirm_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // Clear All Dialog
    if (state.showClearAllDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissClearAll,
            containerColor = ObsidianSurfaceHigh,
            title = { Text(stringResource(R.string.clear_all_dialog_title), color = TextPrimary) },
            text = { Text(stringResource(R.string.clear_all_dialog_body), color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = viewModel::confirmClearAll,
                    colors = ButtonDefaults.textButtonColors(contentColor = ErrorCoral)
                ) {
                    Text(stringResource(R.string.confirm_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = viewModel::dismissClearAll,
                    colors = ButtonDefaults.textButtonColors(contentColor = TextSecondary)
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun JoudTopBar(
    conversationTitle: String,
    selectedMode: AiMode,
    isNetworkOnline: Boolean,
    showMenuButton: Boolean,
    onOpenDrawer: () -> Unit,
    onToggleMode: () -> Unit,
    onNewChat: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val accent = if (selectedMode == AiMode.ONLINE) {
        if (isNetworkOnline) CyberGreen else ErrorCoral
    } else {
        OfflineAmber
    }
    val chipBg = if (selectedMode == AiMode.ONLINE) CyberGreenContainer else OfflineAmberContainer

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianVoid.copy(alpha = 0.96f))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showMenuButton) {
                IconButton(
                    onClick = onOpenDrawer,
                    modifier = Modifier.testTag("open_drawer_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = stringResource(R.string.cd_open_drawer),
                        tint = TextPrimary
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = conversationTitle.ifBlank { "JOUD AI 2050" },
                    style = if (conversationTitle.isBlank()) {
                        MaterialTheme.typography.titleMedium.copy(
                            fontFamily = SpaceGrotesk,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        MaterialTheme.typography.titleMedium.copy(color = TextPrimary)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Mode toggle pill (48dp touch target via padding around Surface inside IconButton-height Box)
            Surface(
                onClick = onToggleMode,
                shape = RoundedCornerShape(50),
                color = chipBg,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .testTag("mode_toggle_chip")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(accent, CircleShape)
                    )
                    Icon(
                        imageVector = if (selectedMode == AiMode.ONLINE) {
                            Icons.Rounded.AutoAwesome
                        } else {
                            Icons.Rounded.OfflineBolt
                        },
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(
                            if (selectedMode == AiMode.ONLINE) R.string.mode_online else R.string.mode_offline
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.cd_open_settings),
                    tint = TextSecondary
                )
            }

            IconButton(
                onClick = onNewChat,
                modifier = Modifier.testTag("topbar_new_chat_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = stringResource(R.string.new_chat),
                    tint = CyberGreen
                )
            }
        }
        HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.7f))
    }
}

@Composable
private fun OfflineWarningBanner(
    onSwitchToOffline: () -> Unit
) {
    Surface(
        color = OfflineAmberContainer,
        border = BorderStroke(1.dp, OfflineAmber.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = null,
                tint = OfflineAmber,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stringResource(R.string.banner_offline_online_mode),
                style = MaterialTheme.typography.bodySmall.copy(color = TextPrimary),
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onSwitchToOffline,
                colors = ButtonDefaults.textButtonColors(contentColor = OfflineAmber),
                modifier = Modifier.testTag("banner_switch_offline_button")
            ) {
                Text(
                    text = stringResource(R.string.mode_offline),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
