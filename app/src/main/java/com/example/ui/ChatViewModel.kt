package com.example.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AiStreamEvent
import com.example.ai.DeviceReadinessChecker
import com.example.ai.GeminiFirebaseEngine
import com.example.ai.NetworkMonitor
import com.example.ai.OnDeviceLocalEngine
import com.example.data.AiMode
import com.example.data.ChatMessage
import com.example.data.ChatRepository
import com.example.data.ConversationSummary
import com.example.data.DeviceReadinessInfo
import com.example.data.LocalModelRef
import com.example.data.MessageRole
import com.example.data.VoiceLanguage
import com.example.data.local.PreferencesStore
import com.example.voice.VoiceController
import com.example.voice.VoiceUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChatUiState(
    val activeConversationId: Long? = null,
    val activeConversationTitle: String = "",
    val conversations: List<ConversationSummary> = emptyList(),
    val filteredConversations: List<ConversationSummary> = emptyList(),
    val searchQuery: String = "",
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val selectedMode: AiMode = AiMode.ONLINE,
    val isNetworkOnline: Boolean = true,
    val isGenerating: Boolean = false,
    val streamingMessageId: Long? = null,
    val streamingBuffer: String = "",
    val streamingModelTag: String? = null,
    val voiceState: VoiceUiState = VoiceUiState(),
    val voiceLanguage: VoiceLanguage = VoiceLanguage.AR_SA,
    val deviceReadiness: DeviceReadinessInfo? = null,
    val isSettingsOpen: Boolean = false,
    val renameTarget: ConversationSummary? = null,
    val deleteTarget: ConversationSummary? = null,
    val showClearAllDialog: Boolean = false
)

sealed interface UiEvent {
    data class ShowMessage(val message: String) : UiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(
    private val context: Context,
    private val repository: ChatRepository,
    private val preferencesStore: PreferencesStore,
    private val networkMonitor: NetworkMonitor,
    private val readinessChecker: DeviceReadinessChecker,
    private val onlineEngine: GeminiFirebaseEngine,
    private val offlineEngine: OnDeviceLocalEngine,
    private val voiceController: VoiceController
) : ViewModel() {

    private val _activeConversationId = MutableStateFlow<Long?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _inputText = MutableStateFlow("")
    private val _selectedMode = MutableStateFlow(preferencesStore.getSelectedMode())
    private val _voiceLanguage = MutableStateFlow(preferencesStore.getVoiceLanguage())
    private val _isGenerating = MutableStateFlow(false)
    private val _streamingMessageId = MutableStateFlow<Long?>(null)
    private val _streamingBuffer = MutableStateFlow("")
    private val _streamingModelTag = MutableStateFlow<String?>(null)
    private val _isSettingsOpen = MutableStateFlow(false)
    private val _renameTarget = MutableStateFlow<ConversationSummary?>(null)
    private val _deleteTarget = MutableStateFlow<ConversationSummary?>(null)
    private val _showClearAllDialog = MutableStateFlow(false)
    private val _deviceReadiness = MutableStateFlow<DeviceReadinessInfo?>(
        readinessChecker.inspect(preferencesStore.getLocalModelRef())
    )

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    private var generationJob: Job? = null
    private var voicePrefixText = ""

    private val messagesFlow = _activeConversationId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeMessages(id)
    }

    private data class ControlState(
        val activeId: Long?,
        val search: String,
        val input: String,
        val mode: AiMode,
        val networkOnline: Boolean,
        val generating: Boolean,
        val streamingId: Long?,
        val streamingText: String,
        val streamingTag: String?,
        val voice: VoiceUiState,
        val voiceLang: VoiceLanguage,
        val readiness: DeviceReadinessInfo?,
        val settingsOpen: Boolean,
        val renameTarget: ConversationSummary?,
        val deleteTarget: ConversationSummary?,
        val clearAllOpen: Boolean
    )

    private val controlFlow = combine(
        combine(_activeConversationId, _searchQuery, _inputText, _selectedMode, networkMonitor.isOnline) { id, q, inp, mode, net ->
            listOf(id, q, inp, mode, net)
        },
        combine(_isGenerating, _streamingMessageId, _streamingBuffer, _streamingModelTag, voiceController.state) { gen, sId, sBuf, sTag, voice ->
            listOf(gen, sId, sBuf, sTag, voice)
        },
        combine(_voiceLanguage, _deviceReadiness, _isSettingsOpen, _renameTarget, _deleteTarget) { lang, ready, setOpen, ren, del ->
            listOf(lang, ready, setOpen, ren, del)
        },
        _showClearAllDialog
    ) { partA, partB, partC, clearAll ->
        ControlState(
            activeId = partA[0] as Long?,
            search = partA[1] as String,
            input = partA[2] as String,
            mode = partA[3] as AiMode,
            networkOnline = partA[4] as Boolean,
            generating = partB[0] as Boolean,
            streamingId = partB[1] as Long?,
            streamingText = partB[2] as String,
            streamingTag = partB[3] as String?,
            voice = partB[4] as VoiceUiState,
            voiceLang = partC[0] as VoiceLanguage,
            readiness = partC[1] as DeviceReadinessInfo?,
            settingsOpen = partC[2] as Boolean,
            renameTarget = partC[3] as ConversationSummary?,
            deleteTarget = partC[4] as ConversationSummary?,
            clearAllOpen = clearAll
        )
    }

    val uiState: StateFlow<ChatUiState> = combine(
        repository.conversations,
        messagesFlow,
        controlFlow
    ) { conversations, messages, ctrl ->
        val query = ctrl.search.trim()
        val filtered = if (query.isEmpty()) {
            conversations
        } else {
            conversations.filter { it.title.contains(query, ignoreCase = true) }
        }
        val activeSummary = conversations.firstOrNull { it.id == ctrl.activeId }

        val mergedMessages = messages.map { msg ->
            if (ctrl.streamingId != null && msg.id == ctrl.streamingId && ctrl.generating) {
                msg.copy(
                    content = ctrl.streamingText,
                    isStreaming = true,
                    modelTag = ctrl.streamingTag ?: msg.modelTag
                )
            } else {
                msg
            }
        }

        ChatUiState(
            activeConversationId = ctrl.activeId,
            activeConversationTitle = activeSummary?.title.orEmpty(),
            conversations = conversations,
            filteredConversations = filtered,
            searchQuery = ctrl.search,
            messages = mergedMessages,
            inputText = ctrl.input,
            selectedMode = ctrl.mode,
            isNetworkOnline = ctrl.networkOnline,
            isGenerating = ctrl.generating,
            streamingMessageId = ctrl.streamingId,
            streamingBuffer = ctrl.streamingText,
            streamingModelTag = ctrl.streamingTag,
            voiceState = ctrl.voice,
            voiceLanguage = ctrl.voiceLang,
            deviceReadiness = ctrl.readiness,
            isSettingsOpen = ctrl.settingsOpen,
            renameTarget = ctrl.renameTarget,
            deleteTarget = ctrl.deleteTarget,
            showClearAllDialog = ctrl.clearAllOpen
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ChatUiState(
            selectedMode = preferencesStore.getSelectedMode(),
            voiceLanguage = preferencesStore.getVoiceLanguage(),
            isNetworkOnline = networkMonitor.isOnline.value,
            deviceReadiness = _deviceReadiness.value
        )
    )

    init {
        viewModelScope.launch {
            voiceController.state.collect { voiceState ->
                val error = voiceState.errorMessage
                if (!error.isNullOrBlank()) {
                    _events.tryEmit(UiEvent.ShowMessage(error))
                    voiceController.consumeError()
                }
            }
        }
    }

    fun onInputChanged(text: String) {
        _inputText.value = text
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun selectMode(mode: AiMode) {
        _selectedMode.value = mode
        preferencesStore.setSelectedMode(mode)
        if (mode == AiMode.OFFLINE) {
            refreshDeviceReadiness()
        }
    }

    fun toggleMode() {
        val next = if (_selectedMode.value == AiMode.ONLINE) AiMode.OFFLINE else AiMode.ONLINE
        selectMode(next)
    }

    fun selectVoiceLanguage(language: VoiceLanguage) {
        _voiceLanguage.value = language
        preferencesStore.setVoiceLanguage(language)
    }

    fun openSettings() {
        refreshDeviceReadiness()
        _isSettingsOpen.value = true
    }

    fun closeSettings() {
        _isSettingsOpen.value = false
    }

    fun refreshDeviceReadiness() {
        _deviceReadiness.value = readinessChecker.inspect(preferencesStore.getLocalModelRef())
    }

    fun linkLocalModelFile(uri: Uri) {
        viewModelScope.launch {
            val resolver = context.contentResolver
            var displayName = uri.lastPathSegment ?: "model.task"
            var sizeBytes = 0L

            runCatching {
                resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                            if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                                displayName = cursor.getString(nameIdx)
                            }
                            if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                                sizeBytes = cursor.getLong(sizeIdx)
                            }
                        }
                    }
            }

            val ref = LocalModelRef(
                displayName = displayName,
                sizeBytes = sizeBytes,
                uriString = uri.toString(),
                linkedAt = System.currentTimeMillis()
            )
            preferencesStore.setLocalModelRef(ref)
            refreshDeviceReadiness()
            _events.tryEmit(UiEvent.ShowMessage("تم ربط مرجع النموذج المحلي: $displayName"))
        }
    }

    fun clearLocalModelRef() {
        preferencesStore.setLocalModelRef(null)
        refreshDeviceReadiness()
    }

    fun startNewChat() {
        stopGeneration()
        voiceController.stopSpeaking()
        _activeConversationId.value = null
        _inputText.value = ""
    }

    fun selectConversation(conversationId: Long) {
        if (_activeConversationId.value == conversationId) return
        stopGeneration()
        voiceController.stopSpeaking()
        _activeConversationId.value = conversationId
    }

    fun requestRename(summary: ConversationSummary) {
        _renameTarget.value = summary
    }

    fun dismissRename() {
        _renameTarget.value = null
    }

    fun confirmRename(newTitle: String) {
        val target = _renameTarget.value ?: return
        _renameTarget.value = null
        viewModelScope.launch {
            repository.renameConversation(target.id, newTitle)
        }
    }

    fun togglePin(summary: ConversationSummary) {
        viewModelScope.launch {
            repository.togglePin(summary.id, !summary.isPinned)
        }
    }

    fun requestDelete(summary: ConversationSummary) {
        _deleteTarget.value = summary
    }

    fun dismissDelete() {
        _deleteTarget.value = null
    }

    fun confirmDelete() {
        val target = _deleteTarget.value ?: return
        _deleteTarget.value = null
        viewModelScope.launch {
            if (_activeConversationId.value == target.id) {
                stopGeneration()
                _activeConversationId.value = null
            }
            repository.deleteConversation(target.id)
            _events.tryEmit(UiEvent.ShowMessage("تم حذف المحادثة"))
        }
    }

    fun requestClearAll() {
        _showClearAllDialog.value = true
    }

    fun dismissClearAll() {
        _showClearAllDialog.value = false
    }

    fun confirmClearAll() {
        _showClearAllDialog.value = false
        stopGeneration()
        voiceController.stopSpeaking()
        viewModelScope.launch {
            repository.deleteAllConversations()
            _activeConversationId.value = null
            _isSettingsOpen.value = false
            _events.tryEmit(UiEvent.ShowMessage("تم مسح جميع المحادثات"))
        }
    }

    fun sendQuickPrompt(prompt: String) {
        _inputText.value = prompt
        sendMessage()
    }

    fun sendMessage() {
        val prompt = _inputText.value.trim()
        if (prompt.isEmpty() || _isGenerating.value) return

        voiceController.stopListening()
        voiceController.stopSpeaking()
        _inputText.value = ""

        val mode = _selectedMode.value

        generationJob = viewModelScope.launch {
            var placeholderId: Long? = null
            try {
                val convId = _activeConversationId.value
                    ?: repository.createConversation(prompt, mode).also { newId ->
                        _activeConversationId.value = newId
                    }

                val previousHistory = repository.getMessagesSnapshot(convId)

                repository.addMessage(
                    conversationId = convId,
                    role = MessageRole.USER,
                    content = prompt,
                    mode = mode
                )

                val initialTag = if (mode == AiMode.ONLINE) "Gemini" else "معالج محلي"
                placeholderId = repository.addMessage(
                    conversationId = convId,
                    role = MessageRole.ASSISTANT,
                    content = "",
                    mode = mode,
                    modelTag = initialTag
                )

                streamIntoPlaceholder(
                    prompt = prompt,
                    history = previousHistory,
                    placeholderId = placeholderId,
                    mode = mode
                )
            } catch (e: CancellationException) {
                finalizeCancelledGeneration(placeholderId)
                throw e
            } finally {
                _isGenerating.value = false
                _streamingMessageId.value = null
                _streamingBuffer.value = ""
                _streamingModelTag.value = null
            }
        }
    }

    fun regenerateLastResponse(errorOrAssistantMsg: ChatMessage) {
        if (_isGenerating.value) return
        val convId = _activeConversationId.value ?: return

        voiceController.stopSpeaking()

        generationJob = viewModelScope.launch {
            var placeholderId: Long? = null
            try {
                val allMessages = repository.getMessagesSnapshot(convId)
                val targetIndex = allMessages.indexOfFirst { it.id == errorOrAssistantMsg.id }
                val precedingUser = if (targetIndex > 0) {
                    allMessages.take(targetIndex).lastOrNull { it.role == MessageRole.USER }
                } else {
                    allMessages.lastOrNull { it.role == MessageRole.USER }
                } ?: return@launch

                val userIndex = allMessages.indexOfFirst { it.id == precedingUser.id }
                val historyBeforePrompt = if (userIndex > 0) allMessages.take(userIndex) else emptyList()

                if (errorOrAssistantMsg.role == MessageRole.ASSISTANT) {
                    repository.deleteMessage(errorOrAssistantMsg.id)
                }

                val mode = _selectedMode.value
                val initialTag = if (mode == AiMode.ONLINE) "Gemini" else "معالج محلي"
                placeholderId = repository.addMessage(
                    conversationId = convId,
                    role = MessageRole.ASSISTANT,
                    content = "",
                    mode = mode,
                    modelTag = initialTag
                )

                streamIntoPlaceholder(
                    prompt = precedingUser.content,
                    history = historyBeforePrompt,
                    placeholderId = placeholderId,
                    mode = mode
                )
            } catch (e: CancellationException) {
                finalizeCancelledGeneration(placeholderId)
                throw e
            } finally {
                _isGenerating.value = false
                _streamingMessageId.value = null
                _streamingBuffer.value = ""
                _streamingModelTag.value = null
            }
        }
    }

    private suspend fun streamIntoPlaceholder(
        prompt: String,
        history: List<ChatMessage>,
        placeholderId: Long,
        mode: AiMode
    ) {
        _isGenerating.value = true
        _streamingMessageId.value = placeholderId
        _streamingBuffer.value = ""
        _streamingModelTag.value = if (mode == AiMode.ONLINE) "Gemini" else "معالج محلي"

        val engine = if (mode == AiMode.ONLINE) onlineEngine else offlineEngine

        engine.generateReply(prompt, history).collect { event ->
            when (event) {
                is AiStreamEvent.Delta -> {
                    _streamingBuffer.value = event.accumulatedText
                    _streamingModelTag.value = event.modelTag
                }
                is AiStreamEvent.Completed -> {
                    repository.updateMessage(
                        messageId = placeholderId,
                        content = event.fullText,
                        isError = false,
                        errorDetail = null,
                        modelTag = event.modelTag
                    )
                }
                is AiStreamEvent.Failure -> {
                    repository.updateMessage(
                        messageId = placeholderId,
                        content = event.userMessageAr,
                        isError = true,
                        errorDetail = event.technicalDetail,
                        modelTag = if (mode == AiMode.ONLINE) "خطأ في الاتصال" else "تنبيه محلي"
                    )
                }
            }
        }
    }

    private suspend fun finalizeCancelledGeneration(placeholderId: Long?) {
        if (placeholderId == null) return
        val partial = _streamingBuffer.value.trim()
        if (partial.isNotEmpty()) {
            repository.updateMessage(
                messageId = placeholderId,
                content = "$partial\n\n_(تم إيقاف التوليد)_",
                isError = false,
                errorDetail = null,
                modelTag = _streamingModelTag.value
            )
        } else {
            repository.deleteMessage(placeholderId)
        }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        generationJob = null
    }

    fun startVoiceInput() {
        voicePrefixText = _inputText.value.trim()
        voiceController.startListening(
            languageTag = _voiceLanguage.value.tag,
            onPartial = { partial ->
                _inputText.value = if (voicePrefixText.isEmpty()) partial else "$voicePrefixText $partial"
            },
            onFinal = { finalTranscript ->
                _inputText.value = if (voicePrefixText.isEmpty()) finalTranscript else "$voicePrefixText $finalTranscript"
            }
        )
    }

    fun stopVoiceInput() {
        voiceController.stopListening()
    }

    fun reportMicPermissionDenied() {
        voiceController.reportError("يلزم منح إذن الميكروفون لاستخدام الإدخال الصوتي.")
    }

    fun toggleReadAloud(message: ChatMessage) {
        if (message.isError || message.content.isBlank()) return
        voiceController.toggleSpeak(message.id, message.content)
    }

    fun emitNotice(message: String) {
        _events.tryEmit(UiEvent.ShowMessage(message))
    }

    override fun onCleared() {
        generationJob?.cancel()
        voiceController.release()
        networkMonitor.release()
        super.onCleared()
    }

    class Factory(
        private val context: Context,
        private val repository: ChatRepository,
        private val preferencesStore: PreferencesStore,
        private val networkMonitor: NetworkMonitor,
        private val readinessChecker: DeviceReadinessChecker,
        private val onlineEngine: GeminiFirebaseEngine,
        private val offlineEngine: OnDeviceLocalEngine,
        private val voiceController: VoiceController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ChatViewModel(
                context = context.applicationContext,
                repository = repository,
                preferencesStore = preferencesStore,
                networkMonitor = networkMonitor,
                readinessChecker = readinessChecker,
                onlineEngine = onlineEngine,
                offlineEngine = offlineEngine,
                voiceController = voiceController
            ) as T
        }
    }
}
