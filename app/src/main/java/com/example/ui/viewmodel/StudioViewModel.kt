package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiErrorKind
import com.example.data.ai.AiErrorMapper
import com.example.data.ai.DiagnosticProbeResult
import com.example.data.ai.EmptyAiResponseException
import com.example.data.ai.NetworkMonitor
import com.example.data.ai.OfflineException
import com.example.data.ai.ProfesseurAiService
import com.example.data.local.ChatRepository
import com.example.data.local.FavoriteEntity
import com.example.data.local.LocalProfileStore
import com.example.data.local.SearchHistoryEntity
import com.example.data.vocational.VocationalPromptBuilder
import com.example.data.voice.VoiceAssistantManager
import com.example.data.web.WebSearchBundle
import com.example.data.web.WebSearchService
import com.example.ui.state.AiSpace
import com.example.ui.state.AttachmentKind
import com.example.ui.state.CodeLanguage
import com.example.ui.state.CodeTaskMode
import com.example.ui.state.ImageGenUiState
import com.example.ui.state.LocalUserProfile
import com.example.ui.state.MediaAttachment
import com.example.ui.state.ReasoningMode
import com.example.ui.state.SchoolLevel
import com.example.ui.state.StudyMode
import com.example.ui.state.SubjectMode
import com.example.ui.state.ToolResultState
import com.example.ui.state.VocationalActivity
import com.example.ui.state.VocationalDomain
import com.example.ui.state.VocationalFramework
import com.example.ui.state.VocationalLevel
import com.example.ui.state.VocationalProgressSnapshot
import com.example.ui.util.ImageLoaderUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "StudioViewModel"

class StudioViewModel(
    private val repository: ChatRepository,
    private val aiService: ProfesseurAiService,
    private val networkMonitor: NetworkMonitor,
    private val webSearchService: WebSearchService,
    private val profileStore: LocalProfileStore,
    val voiceManager: VoiceAssistantManager,
    private val errorMessageProvider: (AiErrorKind) -> String,
    private val imageDecodeFn: suspend (String) -> Bitmap? = { ImageLoaderUtil.loadBitmapFromPath(it) }
) : ViewModel() {

    val profile: StateFlow<LocalUserProfile> = profileStore.profile

    val favorites: StateFlow<List<FavoriteEntity>> = repository.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val searchHistory: StateFlow<List<SearchHistoryEntity>> = repository.observeSearchHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val vocationalProgress: StateFlow<VocationalProgressSnapshot> = repository.observeVocationalProgress()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), VocationalProgressSnapshot())

    private val _studiesState = MutableStateFlow<ToolResultState>(ToolResultState.Idle)
    val studiesState: StateFlow<ToolResultState> = _studiesState.asStateFlow()

    private val _codeState = MutableStateFlow<ToolResultState>(ToolResultState.Idle)
    val codeState: StateFlow<ToolResultState> = _codeState.asStateFlow()

    private val _vocationalState = MutableStateFlow<ToolResultState>(ToolResultState.Idle)
    val vocationalState: StateFlow<ToolResultState> = _vocationalState.asStateFlow()

    private val _voiceState = MutableStateFlow<ToolResultState>(ToolResultState.Idle)
    val voiceState: StateFlow<ToolResultState> = _voiceState.asStateFlow()

    private val _translateState = MutableStateFlow<ToolResultState>(ToolResultState.Idle)
    val translateState: StateFlow<ToolResultState> = _translateState.asStateFlow()

    private val _webState = MutableStateFlow<ToolResultState>(ToolResultState.Idle)
    val webState: StateFlow<ToolResultState> = _webState.asStateFlow()

    private val _webBundle = MutableStateFlow<WebSearchBundle?>(null)
    val webBundle: StateFlow<WebSearchBundle?> = _webBundle.asStateFlow()

    private val _docState = MutableStateFlow<ToolResultState>(ToolResultState.Idle)
    val docState: StateFlow<ToolResultState> = _docState.asStateFlow()

    private val _imageGenState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val imageGenState: StateFlow<ImageGenUiState> = _imageGenState.asStateFlow()

    private val _diagnosticRunning = MutableStateFlow(false)
    val diagnosticRunning: StateFlow<Boolean> = _diagnosticRunning.asStateFlow()

    private val _diagnosticResult = MutableStateFlow<DiagnosticProbeResult?>(null)
    val diagnosticResult: StateFlow<DiagnosticProbeResult?> = _diagnosticResult.asStateFlow()

    fun saveProfile(updated: LocalUserProfile) = profileStore.saveProfile(updated)

    fun saveFavorite(title: String, content: String, space: AiSpace) {
        viewModelScope.launch {
            repository.saveFavorite(title, content, space.name)
        }
    }

    fun deleteFavorite(id: Long) {
        viewModelScope.launch { repository.deleteFavorite(id) }
    }

    fun clearFavorites() {
        viewModelScope.launch { repository.clearFavorites() }
    }

    fun deleteSearchEntry(id: Long) {
        viewModelScope.launch { repository.deleteSearchHistory(id) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { repository.clearSearchHistory() }
    }

    fun toggleVocationalCompleted(
        domain: VocationalDomain,
        level: VocationalLevel,
        activity: VocationalActivity
    ) {
        val currentlyCompleted = vocationalProgress.value.isCompleted(domain, level, activity)
        viewModelScope.launch {
            repository.toggleVocationalCompleted(domain, level, activity, currentlyCompleted)
        }
    }

    fun resetVocationalProgress() {
        viewModelScope.launch { repository.resetVocationalProgress() }
    }

    fun runStudy(level: SchoolLevel, subject: String, mode: StudyMode, topic: String) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isBlank()) return
        val prompt = buildString {
            appendLine("Espace Études — PROFESSEUR AI")
            appendLine("Niveau : ${level.label} (${level.subtitle})")
            appendLine("Matière : $subject")
            appendLine("Mode : ${mode.label}")
            appendLine("Demande : $cleanTopic")
            appendLine("Utilise les vrais symboles mathématiques Unicode (×, ÷, √, π, ², ³, ≤, ≥, ≠, ≈) et explique étape par étape.")
        }
        streamInto(
            target = _studiesState,
            prompt = prompt,
            subjectMode = if (subject.contains("Math", ignoreCase = true)) SubjectMode.MATHS else SubjectMode.HOMEWORK,
            reasoningMode = profile.value.reasoningMode,
            autoSpeak = profile.value.autoReadAloud
        )
    }

    fun runCode(language: CodeLanguage, taskMode: CodeTaskMode, deep: Boolean, promptInput: String) {
        val clean = promptInput.trim()
        if (clean.isBlank()) return
        val prompt = buildString {
            appendLine("Assistant Programmation — PROFESSEUR AI")
            appendLine("Langage / Stack : ${language.label}")
            appendLine("Tâche : ${taskMode.label}")
            appendLine("Consigne : Fournis un code propre, commenté en français dans un bloc ```${language.label.lowercase()}, suivi d'une explication claire.")
            appendLine("Demande : $clean")
        }
        streamInto(
            target = _codeState,
            prompt = prompt,
            subjectMode = SubjectMode.GENERAL,
            reasoningMode = if (deep) ReasoningMode.DEEP else profile.value.reasoningMode,
            autoSpeak = false
        )
    }

    fun runVocational(
        domain: VocationalDomain,
        level: VocationalLevel,
        activity: VocationalActivity,
        framework: VocationalFramework,
        topic: String,
        attachment: MediaAttachment? = null
    ) {
        val cleanTopic = topic.trim().ifBlank {
            if (attachment != null) {
                "Analyse cette photo, ce schéma ou ce document technique (${attachment.displayName}) et explique-le étape par étape."
            } else {
                return
            }
        }
        val prompt = VocationalPromptBuilder.buildPrompt(
            domain = domain,
            level = level,
            activity = activity,
            framework = framework,
            topic = cleanTopic,
            language = profile.value.language,
            hasAttachment = attachment != null,
            attachmentName = attachment?.displayName
        )
        viewModelScope.launch {
            _vocationalState.value = ToolResultState.Loading
            val bitmap = attachment?.localImagePath?.let { imageDecodeFn(it) }
            val accumulated = StringBuilder()
            try {
                aiService.streamReply(
                    history = emptyList(),
                    userText = prompt,
                    imageBitmap = bitmap,
                    inlinePdfBytes = attachment?.takeIf { it.kind == AttachmentKind.PDF }?.inlineBytes,
                    attachmentText = attachment?.takeIf { it.kind == AttachmentKind.CODE_OR_TEXT }?.extractedText,
                    attachmentName = attachment?.displayName,
                    subjectMode = SubjectMode.PRO_TECH,
                    reasoningMode = activity.preferredReasoning
                ).collect { chunk ->
                    if (chunk.isNotEmpty()) {
                        accumulated.append(chunk)
                        _vocationalState.value = ToolResultState.Streaming(accumulated.toString())
                    }
                }
                val finalText = accumulated.toString().trim()
                if (finalText.isEmpty()) throw EmptyAiResponseException()
                _vocationalState.value = ToolResultState.Success(finalText)
                repository.markVocationalCompleted(domain, level, activity)
                if (profile.value.autoReadAloud) voiceManager.speak(finalText, profile.value.language)
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    _vocationalState.value = ToolResultState.Error(errorMessageProvider(AiErrorKind.TIMEOUT))
                } else throw e
            } catch (e: Exception) {
                _vocationalState.value = ToolResultState.Error(classifyErrorMessage(e))
            } finally {
                bitmap?.recycle()
            }
        }
    }

    fun askVoiceAssistant(query: String, autoSpeak: Boolean) {
        val clean = query.trim()
        if (clean.isBlank()) return
        streamInto(
            target = _voiceState,
            prompt = "Réponds de façon concise, claire et naturelle pour une lecture vocale.\nQuestion : $clean",
            subjectMode = SubjectMode.GENERAL,
            reasoningMode = ReasoningMode.FAST,
            autoSpeak = autoSpeak
        )
    }

    fun translateText(text: String, sourceLang: String, targetLang: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val prompt = buildString {
            appendLine("Traducteur pédagogique PROFESSEUR AI")
            appendLine("Langue source : $sourceLang")
            appendLine("Langue cible : $targetLang")
            appendLine("1. Donne la traduction naturelle et fidèle.")
            appendLine("2. Ajoute 2 à 3 notes courtes sur les expressions ou nuances importantes (en particulier pour le wolof, le pulaar ou le sérère).")
            appendLine("Texte à traduire :")
            append(clean)
        }
        streamInto(
            target = _translateState,
            prompt = prompt,
            subjectMode = SubjectMode.WOLOF,
            reasoningMode = ReasoningMode.FAST,
            autoSpeak = profile.value.autoReadAloud
        )
    }

    fun runWebSearch(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _webState.value = ToolResultState.Loading
            _webBundle.value = null
            if (!networkMonitor.isOnline()) {
                _webState.value = ToolResultState.Error(errorMessageProvider(AiErrorKind.NO_INTERNET))
                return@launch
            }
            val bundle = runCatching {
                webSearchService.searchLive(clean, language = profile.value.language)
            }.getOrNull()
            _webBundle.value = bundle
            val accumulated = StringBuilder()
            try {
                aiService.streamReply(
                    history = emptyList(),
                    userText = "Synthétise clairement la réponse à : $clean",
                    webContext = bundle?.contextForAi,
                    subjectMode = SubjectMode.GENERAL,
                    reasoningMode = profile.value.reasoningMode
                ).collect { chunk ->
                    if (chunk.isNotEmpty()) {
                        accumulated.append(chunk)
                        _webState.value = ToolResultState.Streaming(
                            text = accumulated.toString(),
                            sourcesSummary = bundle?.sourcesSummary?.takeIf { it.isNotBlank() }
                        )
                    }
                }
                val finalText = accumulated.toString().trim()
                if (finalText.isEmpty()) throw EmptyAiResponseException()
                _webState.value = ToolResultState.Success(
                    text = finalText,
                    sourcesSummary = bundle?.sourcesSummary?.takeIf { it.isNotBlank() }
                )
                repository.addSearchHistory(clean, finalText.take(240))
                if (profile.value.autoReadAloud) voiceManager.speak(finalText, profile.value.language)
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    _webState.value = ToolResultState.Error(errorMessageProvider(AiErrorKind.TIMEOUT))
                } else throw e
            } catch (e: Exception) {
                _webState.value = ToolResultState.Error(classifyErrorMessage(e))
            }
        }
    }

    fun analyzeDocument(attachment: MediaAttachment, instruction: String) {
        val cleanInstr = instruction.trim().ifBlank {
            "Analyse ce document en détail et explique les points clés étape par étape."
        }
        viewModelScope.launch {
            _docState.value = ToolResultState.Loading
            val bitmap = attachment.localImagePath?.let { imageDecodeFn(it) }
            val accumulated = StringBuilder()
            try {
                aiService.streamReply(
                    history = emptyList(),
                    userText = cleanInstr,
                    imageBitmap = bitmap,
                    inlinePdfBytes = attachment.takeIf { it.kind == AttachmentKind.PDF }?.inlineBytes,
                    attachmentText = attachment.takeIf { it.kind == AttachmentKind.CODE_OR_TEXT }?.extractedText,
                    attachmentName = attachment.displayName,
                    subjectMode = SubjectMode.HOMEWORK,
                    reasoningMode = profile.value.reasoningMode
                ).collect { chunk ->
                    if (chunk.isNotEmpty()) {
                        accumulated.append(chunk)
                        _docState.value = ToolResultState.Streaming(accumulated.toString())
                    }
                }
                val finalText = accumulated.toString().trim()
                if (finalText.isEmpty()) throw EmptyAiResponseException()
                _docState.value = ToolResultState.Success(finalText)
                if (profile.value.autoReadAloud) voiceManager.speak(finalText, profile.value.language)
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    _docState.value = ToolResultState.Error(errorMessageProvider(AiErrorKind.TIMEOUT))
                } else throw e
            } catch (e: Exception) {
                _docState.value = ToolResultState.Error(classifyErrorMessage(e))
            } finally {
                bitmap?.recycle()
            }
        }
    }

    fun generateImage(prompt: String, referenceImagePath: String? = null) {
        val clean = prompt.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            _imageGenState.value = ImageGenUiState.Loading
            val refBitmap = referenceImagePath?.let { imageDecodeFn(it) }
            try {
                val bitmap = aiService.generateImage(clean, refBitmap)
                if (bitmap != null) {
                    _imageGenState.value = ImageGenUiState.Success(bitmap, clean)
                } else {
                    _imageGenState.value = ImageGenUiState.Error(
                        "Aucune image n'a été retournée. Vérifiez que le plan Firebase Blaze et le modèle d'image sont activés."
                    )
                }
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    _imageGenState.value = ImageGenUiState.Error(errorMessageProvider(AiErrorKind.TIMEOUT))
                } else throw e
            } catch (e: Exception) {
                runCatching { Log.e(TAG, "Échec génération image", e) }
                _imageGenState.value = ImageGenUiState.Error(classifyErrorMessage(e))
            } finally {
                refBitmap?.recycle()
            }
        }
    }

    fun runGeminiDiagnostic() {
        if (_diagnosticRunning.value) return
        viewModelScope.launch {
            _diagnosticRunning.value = true
            try {
                _diagnosticResult.value = aiService.testConnection()
            } finally {
                _diagnosticRunning.value = false
            }
        }
    }

    private fun streamInto(
        target: MutableStateFlow<ToolResultState>,
        prompt: String,
        subjectMode: SubjectMode,
        reasoningMode: ReasoningMode,
        autoSpeak: Boolean,
        onSuccess: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            target.value = ToolResultState.Loading
            val accumulated = StringBuilder()
            try {
                aiService.streamReply(
                    history = emptyList(),
                    userText = prompt,
                    subjectMode = subjectMode,
                    reasoningMode = reasoningMode
                ).collect { chunk ->
                    if (chunk.isNotEmpty()) {
                        accumulated.append(chunk)
                        target.value = ToolResultState.Streaming(accumulated.toString())
                    }
                }
                val finalText = accumulated.toString().trim()
                if (finalText.isEmpty()) throw EmptyAiResponseException()
                target.value = ToolResultState.Success(finalText)
                onSuccess?.invoke()
                if (autoSpeak) voiceManager.speak(finalText, profile.value.language)
            } catch (e: CancellationException) {
                if (e is TimeoutCancellationException) {
                    target.value = ToolResultState.Error(errorMessageProvider(AiErrorKind.TIMEOUT))
                } else throw e
            } catch (e: Exception) {
                target.value = ToolResultState.Error(classifyErrorMessage(e))
            }
        }
    }

    private fun classifyErrorMessage(e: Throwable): String {
        val kind = when (e) {
            is OfflineException -> AiErrorKind.NO_INTERNET
            is EmptyAiResponseException -> AiErrorKind.EMPTY_RESPONSE
            else -> AiErrorMapper.classify(e, isOnline = networkMonitor.isOnline())
        }
        return errorMessageProvider(kind)
    }

    class Factory(
        private val repository: ChatRepository,
        private val aiService: ProfesseurAiService,
        private val networkMonitor: NetworkMonitor,
        private val webSearchService: WebSearchService,
        private val profileStore: LocalProfileStore,
        private val voiceManager: VoiceAssistantManager,
        private val errorMessageProvider: (AiErrorKind) -> String
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StudioViewModel(
                repository = repository,
                aiService = aiService,
                networkMonitor = networkMonitor,
                webSearchService = webSearchService,
                profileStore = profileStore,
                voiceManager = voiceManager,
                errorMessageProvider = errorMessageProvider
            ) as T
        }
    }
}
