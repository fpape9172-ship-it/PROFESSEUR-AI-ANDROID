package com.example.ui.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.ai.AiErrorKind
import com.example.data.ai.AiErrorMapper
import com.example.data.ai.AndroidNetworkMonitor
import com.example.data.ai.ChatTurn
import com.example.data.ai.EmptyAiResponseException
import com.example.data.ai.FirebaseProfesseurAiService
import com.example.data.ai.NetworkMonitor
import com.example.data.ai.OfflineException
import com.example.data.ai.ProfesseurAiService
import com.example.data.local.ChatRepository
import com.example.data.local.ProfesseurDatabase
import com.example.data.media.AttachmentProcessor
import com.example.data.web.WebSearchService
import com.example.ui.state.AiSpace
import com.example.ui.state.AiStreamState
import com.example.ui.state.AttachmentKind
import com.example.ui.state.ChatUiState
import com.example.ui.state.MediaAttachment
import com.example.ui.state.ReasoningMode
import com.example.ui.state.SubjectMode
import com.example.ui.util.ImageLoaderUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "ChatViewModel"

class ChatViewModel(
    private val repository: ChatRepository,
    private val aiService: ProfesseurAiService,
    private val networkMonitor: NetworkMonitor,
    private val errorMessageProvider: (AiErrorKind) -> String,
    private val defaultImagePromptProvider: () -> String,
    private val webSearchService: WebSearchService = WebSearchService(),
    private val imagePersistFn: suspend (Uri) -> String? = { null },
    private val mediaProcessFn: suspend (Uri) -> Result<MediaAttachment> = { uri ->
        val path = imagePersistFn(uri)
        if (path != null) {
            Result.success(
                MediaAttachment(
                    uriString = uri.toString(),
                    displayName = "Image",
                    mimeType = "image/jpeg",
                    sizeBytes = 0L,
                    kind = AttachmentKind.IMAGE,
                    localImagePath = path
                )
            )
        } else {
            Result.failure(IllegalArgumentException("Impossible de lire le fichier"))
        }
    },
    private val imageDecodeFn: suspend (String) -> Bitmap? = {
        ImageLoaderUtil.loadBitmapFromPath(it)
    },
    private val onAutoSpeak: ((String) -> Unit)? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var messagesJob: Job? = null
    private var generationJob: Job? = null
    private var lastFailedPrompt: String? = null
    private var lastFailedImagePath: String? = null
    private var lastFailedAttachment: MediaAttachment? = null
    private var lastFailedMessageId: Long? = null

    init {
        observeConversations()
    }

    private fun observeConversations() {
        viewModelScope.launch {
            repository.observeConversations()
                .catch { e -> runCatching { Log.e(TAG, "Erreur lecture historique", e) } }
                .collect { list ->
                    _uiState.update { state ->
                        val activeTitle = state.activeConversationId?.let { id ->
                            list.firstOrNull { it.id == id }?.title
                        } ?: "Nouvelle conversation"
                        state.copy(
                            conversations = list,
                            activeConversationTitle = activeTitle
                        )
                    }
                }
        }
    }

    fun selectConversation(conversationId: Long) {
        if (_uiState.value.activeConversationId == conversationId) return
        stopGeneration()
        _uiState.update {
            it.copy(
                activeConversationId = conversationId,
                streamState = AiStreamState.Idle,
                noticeMessage = null
            )
        }
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            val conv = repository.getConversationById(conversationId)
            if (conv != null) {
                _uiState.update {
                    it.copy(
                        activeConversationTitle = conv.title,
                        subjectMode = SubjectMode.fromKey(conv.subjectMode)
                    )
                }
            }
            repository.observeMessages(conversationId)
                .catch { e -> runCatching { Log.e(TAG, "Erreur lecture messages", e) } }
                .collect { msgs ->
                    _uiState.update { it.copy(messages = msgs) }
                }
        }
    }

    fun startNewConversation() {
        stopGeneration()
        messagesJob?.cancel()
        clearPendingImage()
        lastFailedPrompt = null
        lastFailedImagePath = null
        lastFailedAttachment = null
        lastFailedMessageId = null
        _uiState.update {
            it.copy(
                activeConversationId = null,
                activeConversationTitle = "Nouvelle conversation",
                messages = emptyList(),
                draftText = "",
                streamState = AiStreamState.Idle,
                noticeMessage = null
            )
        }
    }

    fun updateDraft(text: String) {
        _uiState.update { it.copy(draftText = text) }
    }

    fun insertMathSymbol(symbol: String) {
        _uiState.update { state -> state.copy(draftText = state.draftText + symbol) }
    }

    fun toggleMathBar() {
        _uiState.update { it.copy(showMathBar = !it.showMathBar) }
    }

    fun setSubjectMode(mode: SubjectMode) {
        _uiState.update { it.copy(subjectMode = mode) }
        val activeId = _uiState.value.activeConversationId ?: return
        viewModelScope.launch {
            runCatching { repository.updateConversationMode(activeId, mode.storageKey) }
        }
    }

    fun setReasoningMode(mode: ReasoningMode) {
        _uiState.update { it.copy(reasoningMode = mode) }
    }

    fun toggleWebSearch() {
        _uiState.update { it.copy(webSearchEnabled = !it.webSearchEnabled) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearNotice() {
        _uiState.update { it.copy(noticeMessage = null) }
    }

    fun showNotice(message: String) {
        _uiState.update { it.copy(noticeMessage = message) }
    }

    fun saveMessageToFavorites(titleHint: String, content: String) {
        viewModelScope.launch {
            val cleanTitle = titleHint.replace(Regex("\\s+"), " ").trim().take(60).ifBlank { "Réponse IA" }
            repository.saveFavorite(cleanTitle, content, AiSpace.CHAT.name)
            showNotice("Enregistré dans les favoris.")
        }
    }

    fun attachImageUri(uri: Uri, onError: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingImage = true) }
            val result = mediaProcessFn(uri)
            result.onSuccess { attachment ->
                removePendingImageFileOnly()
                _uiState.update {
                    it.copy(
                        pendingImagePath = attachment.localImagePath,
                        pendingAttachment = attachment,
                        isLoadingImage = false
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isLoadingImage = false) }
                onError(err.message ?: "Impossible de lire ce fichier. Veuillez en choisir un autre.")
            }
        }
    }

    fun clearPendingImage() {
        removePendingImageFileOnly()
        _uiState.update { it.copy(pendingImagePath = null, pendingAttachment = null) }
    }

    private fun removePendingImageFileOnly() {
        val path = _uiState.value.pendingImagePath ?: return
        val isSavedInHistory = _uiState.value.messages.any { it.imagePath == path }
        if (!isSavedInHistory) {
            runCatching { File(path).delete() }
        }
    }

    fun sendStarterPrompt(prompt: String, mode: SubjectMode) {
        setSubjectMode(mode)
        _uiState.update { it.copy(draftText = prompt) }
        sendMessage()
    }

    fun sendMessage(autoReadAloud: Boolean = false) {
        val currentState = _uiState.value
        if (currentState.isGenerating) return

        val rawPrompt = currentState.draftText.trim()
        val imagePath = currentState.pendingImagePath
        val attachment = currentState.pendingAttachment
        if (rawPrompt.isEmpty() && imagePath == null && attachment == null) return

        val finalPrompt = if (rawPrompt.isEmpty()) defaultImagePromptProvider() else rawPrompt
        val mode = currentState.subjectMode
        val reasoning = currentState.reasoningMode
        val useWeb = currentState.webSearchEnabled

        generationJob = viewModelScope.launch {
            try {
                val conversationId = currentState.activeConversationId ?: run {
                    val title = buildConversationTitle(finalPrompt)
                    val newId = repository.createConversation(title, mode.storageKey)
                    _uiState.update {
                        it.copy(
                            activeConversationId = newId,
                            activeConversationTitle = title
                        )
                    }
                    subscribeToConversationMessages(newId)
                    newId
                }

                if (currentState.messages.isEmpty() && currentState.activeConversationId != null) {
                    repository.updateConversationHeader(conversationId, buildConversationTitle(finalPrompt))
                }

                val previousTurns = repository.getMessagesSnapshot(conversationId)
                    .filter { !it.isError && it.content.isNotBlank() }
                    .map { ChatTurn(role = it.role, text = it.content) }

                repository.addMessage(
                    conversationId = conversationId,
                    role = "user",
                    content = finalPrompt,
                    imagePath = imagePath,
                    attachmentLabel = attachment?.takeIf { it.kind != AttachmentKind.IMAGE }?.displayName,
                    attachmentMime = attachment?.mimeType
                )

                _uiState.update {
                    it.copy(
                        draftText = "",
                        pendingImagePath = null,
                        pendingAttachment = null,
                        streamState = AiStreamState.Waiting(
                            analyzingImage = imagePath != null || attachment != null,
                            searchingWeb = useWeb
                        )
                    )
                }

                lastFailedPrompt = finalPrompt
                lastFailedImagePath = imagePath
                lastFailedAttachment = attachment
                lastFailedMessageId = null

                performAiStream(
                    conversationId = conversationId,
                    history = previousTurns,
                    prompt = finalPrompt,
                    imagePath = imagePath,
                    attachment = attachment,
                    mode = mode,
                    reasoningMode = reasoning,
                    useWebSearch = useWeb,
                    autoReadAloud = autoReadAloud
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                runCatching { Log.e(TAG, "Erreur lors de l'envoi du message", e) }
                _uiState.update {
                    it.copy(
                        streamState = AiStreamState.Error(
                            kind = AiErrorKind.GENERIC,
                            messageResFallback = errorMessageProvider(AiErrorKind.GENERIC)
                        )
                    )
                }
            }
        }
    }

    fun retryLastError() {
        val state = _uiState.value
        val conversationId = state.activeConversationId ?: return
        val prompt = lastFailedPrompt ?: state.messages.lastOrNull { it.role == "user" }?.content ?: return
        val imagePath = lastFailedImagePath ?: state.messages.lastOrNull { it.role == "user" }?.imagePath
        val attachment = lastFailedAttachment
        val mode = state.subjectMode
        val reasoning = state.reasoningMode
        val useWeb = state.webSearchEnabled

        if (state.isGenerating) return

        generationJob = viewModelScope.launch {
            lastFailedMessageId?.let { errId ->
                runCatching { repository.deleteMessage(errId) }
                lastFailedMessageId = null
            }

            val snapshot = repository.getMessagesSnapshot(conversationId)
                .filter { !it.isError && it.content.isNotBlank() }
            val historyWithoutLastUser = if (snapshot.lastOrNull()?.role == "user") {
                snapshot.dropLast(1)
            } else {
                snapshot
            }.map { ChatTurn(role = it.role, text = it.content) }

            _uiState.update {
                it.copy(
                    streamState = AiStreamState.Waiting(
                        analyzingImage = imagePath != null || attachment != null,
                        searchingWeb = useWeb
                    )
                )
            }

            performAiStream(
                conversationId = conversationId,
                history = historyWithoutLastUser,
                prompt = prompt,
                imagePath = imagePath,
                attachment = attachment,
                mode = mode,
                reasoningMode = reasoning,
                useWebSearch = useWeb,
                autoReadAloud = false
            )
        }
    }

    private suspend fun performAiStream(
        conversationId: Long,
        history: List<ChatTurn>,
        prompt: String,
        imagePath: String?,
        attachment: MediaAttachment?,
        mode: SubjectMode,
        reasoningMode: ReasoningMode,
        useWebSearch: Boolean,
        autoReadAloud: Boolean
    ) {
        val webBundle = if (useWebSearch && networkMonitor.isOnline()) {
            runCatching { webSearchService.searchLive(prompt) }.getOrNull()
        } else {
            null
        }
        val bitmap = if (imagePath != null) imageDecodeFn(imagePath) else null
        val accumulated = StringBuilder()
        try {
            aiService.streamReply(
                history = history,
                userText = prompt,
                imageBitmap = bitmap,
                inlinePdfBytes = attachment?.takeIf { it.kind == AttachmentKind.PDF }?.inlineBytes,
                attachmentText = attachment?.takeIf { it.kind == AttachmentKind.CODE_OR_TEXT }?.extractedText,
                attachmentName = attachment?.displayName,
                webContext = webBundle?.contextForAi,
                subjectMode = mode,
                reasoningMode = reasoningMode
            ).collect { chunk ->
                if (chunk.isNotEmpty()) {
                    accumulated.append(chunk)
                    _uiState.update {
                        it.copy(
                            streamState = AiStreamState.Streaming(
                                partialText = accumulated.toString(),
                                sourcesSummary = webBundle?.sourcesSummary?.takeIf { s -> s.isNotBlank() }
                            )
                        )
                    }
                }
            }

            val finalText = accumulated.toString().trim()
            if (finalText.isEmpty()) throw EmptyAiResponseException()

            repository.addMessage(
                conversationId = conversationId,
                role = "model",
                content = finalText,
                webGrounded = webBundle != null && webBundle.snippets.isNotEmpty(),
                sourcesSummary = webBundle?.sourcesSummary?.takeIf { it.isNotBlank() }
            )
            if (webBundle != null && webBundle.snippets.isNotEmpty()) {
                repository.addSearchHistory(prompt, finalText.take(220))
            }
            if (autoReadAloud) {
                onAutoSpeak?.invoke(finalText)
            }
            lastFailedPrompt = null
            lastFailedImagePath = null
            lastFailedAttachment = null
            lastFailedMessageId = null
            _uiState.update { it.copy(streamState = AiStreamState.Idle) }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                recordAiError(conversationId, e)
            } else {
                val partial = accumulated.toString().trim()
                if (partial.isNotEmpty()) {
                    runCatching {
                        repository.addMessage(
                            conversationId = conversationId,
                            role = "model",
                            content = partial
                        )
                    }
                }
                _uiState.update { it.copy(streamState = AiStreamState.Idle) }
                throw e
            }
        } catch (e: Exception) {
            recordAiError(conversationId, e)
        } finally {
            bitmap?.recycle()
        }
    }

    private suspend fun recordAiError(conversationId: Long, error: Throwable) {
        runCatching { Log.e(TAG, "Échec génération Gemini", error) }
        val kind = when (error) {
            is OfflineException -> AiErrorKind.NO_INTERNET
            is EmptyAiResponseException -> AiErrorKind.EMPTY_RESPONSE
            else -> AiErrorMapper.classify(error, isOnline = networkMonitor.isOnline())
        }
        val friendlyMessage = errorMessageProvider(kind)
        val errId = runCatching {
            repository.addMessage(
                conversationId = conversationId,
                role = "model",
                content = friendlyMessage,
                isError = true
            )
        }.getOrNull()
        lastFailedMessageId = errId
        _uiState.update {
            it.copy(
                streamState = AiStreamState.Error(kind = kind, messageResFallback = friendlyMessage)
            )
        }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        generationJob = null
        val current = _uiState.value.streamState
        if (current is AiStreamState.Waiting || current is AiStreamState.Streaming) {
            _uiState.update { it.copy(streamState = AiStreamState.Idle) }
        }
    }

    fun clearActiveConversation() {
        val id = _uiState.value.activeConversationId ?: run {
            startNewConversation()
            return
        }
        stopGeneration()
        lastFailedPrompt = null
        lastFailedImagePath = null
        lastFailedAttachment = null
        lastFailedMessageId = null
        viewModelScope.launch {
            repository.clearConversation(id)
            _uiState.update {
                it.copy(
                    streamState = AiStreamState.Idle,
                    activeConversationTitle = "Nouvelle conversation"
                )
            }
        }
    }

    fun deleteConversation(conversationId: Long) {
        val wasActive = _uiState.value.activeConversationId == conversationId
        viewModelScope.launch {
            repository.deleteConversation(conversationId)
            if (wasActive) {
                startNewConversation()
            }
        }
    }

    fun deleteAllConversations() {
        stopGeneration()
        viewModelScope.launch {
            repository.deleteAllConversations()
            startNewConversation()
        }
    }

    private fun subscribeToConversationMessages(conversationId: Long) {
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            repository.observeMessages(conversationId)
                .catch { e -> runCatching { Log.e(TAG, "Erreur lecture messages", e) } }
                .collect { msgs ->
                    _uiState.update { it.copy(messages = msgs) }
                }
        }
    }

    private fun buildConversationTitle(prompt: String): String {
        val singleLine = prompt.replace(Regex("\\s+"), " ").trim()
        return if (singleLine.length <= 44) singleLine else singleLine.take(41).trimEnd() + "…"
    }

    class Factory(
        private val context: Context,
        private val aiService: ProfesseurAiService,
        private val repository: ChatRepository,
        private val networkMonitor: NetworkMonitor,
        private val onAutoSpeak: (String) -> Unit
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appContext = context.applicationContext
            val errorProvider: (AiErrorKind) -> String = { kind ->
                when (kind) {
                    AiErrorKind.NO_INTERNET -> appContext.getString(R.string.error_no_internet)
                    AiErrorKind.APP_CHECK_FORBIDDEN -> appContext.getString(R.string.error_app_check)
                    AiErrorKind.QUOTA_EXCEEDED -> appContext.getString(R.string.error_quota)
                    AiErrorKind.TIMEOUT -> appContext.getString(R.string.error_timeout)
                    AiErrorKind.EMPTY_RESPONSE -> appContext.getString(R.string.error_empty_response)
                    AiErrorKind.IMAGE_TOO_LARGE -> appContext.getString(R.string.error_image_too_large)
                    AiErrorKind.BAD_REQUEST -> appContext.getString(R.string.error_bad_request)
                    AiErrorKind.GENERIC -> appContext.getString(R.string.error_generic)
                }
            }
            return ChatViewModel(
                repository = repository,
                aiService = aiService,
                networkMonitor = networkMonitor,
                errorMessageProvider = errorProvider,
                defaultImagePromptProvider = { appContext.getString(R.string.image_default_prompt) },
                mediaProcessFn = { uri -> AttachmentProcessor.processUri(appContext, uri) },
                onAutoSpeak = onAutoSpeak
            ) as T
        }
    }
}
