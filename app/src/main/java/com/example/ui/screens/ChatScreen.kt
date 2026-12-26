package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ConversationEntity
import com.example.ui.components.AboutSecuritySheet
import com.example.ui.components.AssistantMessageBubble
import com.example.ui.components.AttachmentSheet
import com.example.ui.components.ConversationDrawerContent
import com.example.ui.components.PromptComposer
import com.example.ui.components.ThinkingIndicatorBubble
import com.example.ui.components.UserMessageBubble
import com.example.ui.components.WelcomeEmptyState
import com.example.data.voice.VoiceAssistantManager
import com.example.ui.state.AiStreamState
import com.example.ui.state.ChatUiState
import com.example.ui.state.ReasoningMode
import com.example.ui.state.SubjectMode
import com.example.ui.util.ImageLoaderUtil
import com.example.ui.viewmodel.ChatViewModel
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    modifier: Modifier = Modifier,
    voiceManager: VoiceAssistantManager? = null,
    autoReadAloud: Boolean = false,
    applyBottomNavBarPadding: Boolean = true
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showAttachSheet by remember { mutableStateOf(false) }
    var showSecuritySheet by remember { mutableStateOf(false) }
    var showClearChatDialog by remember { mutableStateOf(false) }
    var showClearAllDialog by remember { mutableStateOf(false) }
    var conversationToDelete by remember { mutableStateOf<ConversationEntity?>(null) }

    var pendingCameraUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }

    val imageLoadErrorMsg = stringResource(R.string.image_load_error)
    val cameraPermissionDeniedMsg = stringResource(R.string.camera_permission_denied)
    val cameraLaunchErrorMsg = stringResource(R.string.camera_launch_error)
    val micPermissionDeniedMsg = stringResource(R.string.mic_permission_denied)
    val copiedMsg = stringResource(R.string.action_copied)

    val isSpeaking by (voiceManager?.isSpeaking?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(false) })
    val isListening by (voiceManager?.isListening?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(false) })
    val voiceError by (voiceManager?.voiceError?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf<String?>(null) })

    LaunchedEffect(voiceError) {
        voiceError?.let {
            snackbarHostState.showSnackbar(it)
            voiceManager?.clearError()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachImageUri(uri) { err ->
                scope.launch { snackbarHostState.showSnackbar(err) }
            }
        }
    }

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.attachImageUri(uri) { err ->
                scope.launch { snackbarHostState.showSnackbar(err) }
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceManager?.startListening("fr-FR") { spoken ->
                viewModel.updateDraft(
                    if (uiState.draftText.isBlank()) spoken else "${uiState.draftText} $spoken"
                )
            }
        } else {
            scope.launch { snackbarHostState.showSnackbar(micPermissionDeniedMsg) }
        }
    }

    fun toggleMicDictation() {
        val manager = voiceManager ?: return
        if (manager.isListening.value) {
            manager.stopListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            manager.startListening("fr-FR") { spoken ->
                viewModel.updateDraft(
                    if (uiState.draftText.isBlank()) spoken else "${uiState.draftText} $spoken"
                )
            }
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUriStr?.let(Uri::parse)
        val file = pendingCameraPath?.let(::File)
        pendingCameraUriStr = null
        pendingCameraPath = null
        if (success && uri != null) {
            viewModel.attachImageUri(uri) {
                file?.delete()
                scope.launch { snackbarHostState.showSnackbar(imageLoadErrorMsg) }
            }
        } else {
            file?.delete()
        }
    }

    fun launchCameraSafely() {
        runCatching {
            val (file, uri) = ImageLoaderUtil.createCameraOutputUri(context)
            pendingCameraPath = file.absolutePath
            pendingCameraUriStr = uri.toString()
            cameraLauncher.launch(uri)
        }.onFailure {
            pendingCameraPath?.let { path -> File(path).delete() }
            pendingCameraPath = null
            pendingCameraUriStr = null
            scope.launch { snackbarHostState.showSnackbar(cameraLaunchErrorMsg) }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraSafely()
        } else {
            scope.launch { snackbarHostState.showSnackbar(cameraPermissionDeniedMsg) }
        }
    }

    fun requestCamera() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchCameraSafely()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("PROFESSEUR AI", text))
        scope.launch { snackbarHostState.showSnackbar(copiedMsg) }
    }

    LaunchedEffect(uiState.noticeMessage) {
        uiState.noticeMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearNotice()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 840.dp
        val drawerState = rememberDrawerState(DrawerValue.Closed)

        if (!isExpanded) {
            BackHandler(enabled = drawerState.isOpen) {
                scope.launch { drawerState.close() }
            }
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        modifier = Modifier.widthIn(max = 320.dp),
                        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        ConversationDrawerContent(
                            conversations = uiState.filteredConversations,
                            activeConversationId = uiState.activeConversationId,
                            searchQuery = uiState.searchQuery,
                            onSearchChange = viewModel::updateSearchQuery,
                            onSelectConversation = { id ->
                                viewModel.selectConversation(id)
                                scope.launch { drawerState.close() }
                            },
                            onNewConversation = {
                                viewModel.startNewConversation()
                                scope.launch { drawerState.close() }
                            },
                            onRequestDeleteConversation = { conversationToDelete = it },
                            onRequestClearAll = { showClearAllDialog = true },
                            onOpenSecurityInfo = {
                                scope.launch { drawerState.close() }
                                showSecuritySheet = true
                            }
                        )
                    }
                }
            ) {
                ChatWorkspaceScaffold(
                    uiState = uiState,
                    isExpanded = false,
                    snackbarHostState = snackbarHostState,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onNewChat = viewModel::startNewConversation,
                    onRequestClearChat = { showClearChatDialog = true },
                    onDraftChange = viewModel::updateDraft,
                    onSelectMode = viewModel::setSubjectMode,
                    onSelectReasoningMode = viewModel::setReasoningMode,
                    onToggleWebSearch = viewModel::toggleWebSearch,
                    onInsertMathSymbol = viewModel::insertMathSymbol,
                    onToggleMathBar = viewModel::toggleMathBar,
                    onAttachClick = { showAttachSheet = true },
                    onRemoveImage = viewModel::clearPendingImage,
                    onSend = { viewModel.sendMessage(autoReadAloud = autoReadAloud) },
                    onStop = viewModel::stopGeneration,
                    onSelectStarter = viewModel::sendStarterPrompt,
                    onCopyText = ::copyToClipboard,
                    onRetry = viewModel::retryLastError,
                    isSpeaking = isSpeaking,
                    onSpeak = if (voiceManager != null) { text -> voiceManager.speak(text) } else null,
                    onStopSpeak = if (voiceManager != null) { { voiceManager.stopSpeaking() } } else null,
                    onSaveFavorite = { content ->
                        viewModel.saveMessageToFavorites(uiState.activeConversationTitle, content)
                    },
                    isListening = isListening,
                    onMicClick = if (voiceManager != null) ::toggleMicDictation else null,
                    applyBottomNavBarPadding = applyBottomNavBarPadding
                )
            }
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                ConversationDrawerContent(
                    conversations = uiState.filteredConversations,
                    activeConversationId = uiState.activeConversationId,
                    searchQuery = uiState.searchQuery,
                    onSearchChange = viewModel::updateSearchQuery,
                    onSelectConversation = viewModel::selectConversation,
                    onNewConversation = viewModel::startNewConversation,
                    onRequestDeleteConversation = { conversationToDelete = it },
                    onRequestClearAll = { showClearAllDialog = true },
                    onOpenSecurityInfo = { showSecuritySheet = true },
                    modifier = Modifier
                        .width(300.dp)
                        .fillMaxHeight()
                )
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                ChatWorkspaceScaffold(
                    uiState = uiState,
                    isExpanded = true,
                    snackbarHostState = snackbarHostState,
                    onOpenDrawer = {},
                    onNewChat = viewModel::startNewConversation,
                    onRequestClearChat = { showClearChatDialog = true },
                    onDraftChange = viewModel::updateDraft,
                    onSelectMode = viewModel::setSubjectMode,
                    onSelectReasoningMode = viewModel::setReasoningMode,
                    onToggleWebSearch = viewModel::toggleWebSearch,
                    onInsertMathSymbol = viewModel::insertMathSymbol,
                    onToggleMathBar = viewModel::toggleMathBar,
                    onAttachClick = { showAttachSheet = true },
                    onRemoveImage = viewModel::clearPendingImage,
                    onSend = { viewModel.sendMessage(autoReadAloud = autoReadAloud) },
                    onStop = viewModel::stopGeneration,
                    onSelectStarter = viewModel::sendStarterPrompt,
                    onCopyText = ::copyToClipboard,
                    onRetry = viewModel::retryLastError,
                    isSpeaking = isSpeaking,
                    onSpeak = if (voiceManager != null) { text -> voiceManager.speak(text) } else null,
                    onStopSpeak = if (voiceManager != null) { { voiceManager.stopSpeaking() } } else null,
                    onSaveFavorite = { content ->
                        viewModel.saveMessageToFavorites(uiState.activeConversationTitle, content)
                    },
                    isListening = isListening,
                    onMicClick = if (voiceManager != null) ::toggleMicDictation else null,
                    applyBottomNavBarPadding = applyBottomNavBarPadding,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showAttachSheet) {
        AttachmentSheet(
            onPickCamera = ::requestCamera,
            onPickGallery = {
                galleryLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onPickDocument = {
                documentLauncher.launch(
                    arrayOf("application/pdf", "text/*", "application/json", "application/xml")
                )
            },
            onDismiss = { showAttachSheet = false }
        )
    }

    if (showSecuritySheet) {
        AboutSecuritySheet(onDismiss = { showSecuritySheet = false })
    }

    if (showClearChatDialog) {
        AlertDialog(
            onDismissRequest = { showClearChatDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.chat_clear_title)) },
            text = { Text(stringResource(R.string.chat_clear_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearChatDialog = false
                        viewModel.clearActiveConversation()
                    },
                    modifier = Modifier.testTag("confirm_clear_chat_button")
                ) {
                    Text(
                        stringResource(R.string.action_confirm_clear),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearChatDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    conversationToDelete?.let { conv ->
        AlertDialog(
            onDismissRequest = { conversationToDelete = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.history_delete_title)) },
            text = { Text(stringResource(R.string.history_delete_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = conv.id
                        conversationToDelete = null
                        viewModel.deleteConversation(id)
                    }
                ) {
                    Text(
                        stringResource(R.string.action_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { conversationToDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showClearAllDialog) {
        AlertDialog(
            onDismissRequest = { showClearAllDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text(stringResource(R.string.history_clear_all_title)) },
            text = { Text(stringResource(R.string.history_clear_all_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearAllDialog = false
                        viewModel.deleteAllConversations()
                    }
                ) {
                    Text(
                        stringResource(R.string.history_clear_all),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearAllDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatWorkspaceScaffold(
    uiState: ChatUiState,
    isExpanded: Boolean,
    snackbarHostState: SnackbarHostState,
    onOpenDrawer: () -> Unit,
    onNewChat: () -> Unit,
    onRequestClearChat: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSelectMode: (SubjectMode) -> Unit,
    onSelectReasoningMode: (ReasoningMode) -> Unit,
    onToggleWebSearch: () -> Unit,
    onInsertMathSymbol: (String) -> Unit,
    onToggleMathBar: () -> Unit,
    onAttachClick: () -> Unit,
    onRemoveImage: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onSelectStarter: (String, SubjectMode) -> Unit,
    onCopyText: (String) -> Unit,
    onRetry: () -> Unit,
    isSpeaking: Boolean,
    onSpeak: ((String) -> Unit)?,
    onStopSpeak: (() -> Unit)?,
    onSaveFavorite: (String) -> Unit,
    isListening: Boolean,
    onMicClick: (() -> Unit)?,
    applyBottomNavBarPadding: Boolean,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val hasMessages = uiState.messages.isNotEmpty() || uiState.isGenerating

    val streamingText = (uiState.streamState as? AiStreamState.Streaming)?.partialText
    LaunchedEffect(uiState.messages.size, streamingText?.length, uiState.streamState) {
        if (hasMessages) {
            val totalItems = uiState.messages.size + if (uiState.isGenerating) 1 else 0
            if (totalItems > 0) {
                listState.animateScrollToItem(totalItems - 1)
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentWindowInsets = if (applyBottomNavBarPadding) WindowInsets.safeDrawing else WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        titleContentColor = MaterialTheme.colorScheme.onBackground
                    ),
                    navigationIcon = {
                        if (!isExpanded) {
                            IconButton(
                                onClick = onOpenDrawer,
                                modifier = Modifier.testTag("open_history_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = stringResource(R.string.cd_open_drawer)
                                )
                            }
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AsyncImage(
                                model = R.drawable.app_icon_professeur_1798274504267,
                                contentDescription = stringResource(R.string.cd_brand_icon),
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column {
                                Text(
                                    text = if (uiState.messages.isEmpty()) {
                                        stringResource(R.string.app_name)
                                    } else {
                                        uiState.activeConversationTitle
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(uiState.subjectMode.labelRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    maxLines = 1
                                )
                            }
                        }
                    },
                    actions = {
                        if (uiState.messages.isNotEmpty()) {
                            IconButton(
                                onClick = onRequestClearChat,
                                modifier = Modifier.testTag("clear_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteSweep,
                                    contentDescription = stringResource(R.string.cd_clear_chat),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = onNewChat,
                            modifier = Modifier.testTag("new_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AddComment,
                                contentDescription = stringResource(R.string.cd_new_chat),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                if (!hasMessages) {
                    WelcomeEmptyState(
                        onSelectStarter = onSelectStarter,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                            .testTag("chat_messages_list"),
                        contentPadding = PaddingValues(top = 10.dp, bottom = 14.dp)
                    ) {
                        itemsIndexed(
                            items = uiState.messages,
                            key = { _, msg -> msg.id }
                        ) { index, message ->
                            if (message.role == "user") {
                                UserMessageBubble(message = message)
                            } else {
                                val isLastMessage = index == uiState.messages.lastIndex
                                AssistantMessageBubble(
                                    text = message.content,
                                    isError = message.isError,
                                    isStreaming = false,
                                    showRetry = message.isError && isLastMessage && !uiState.isGenerating,
                                    onCopy = onCopyText,
                                    onRetry = onRetry,
                                    sourcesSummary = message.sourcesSummary,
                                    isSpeaking = isSpeaking,
                                    onSpeak = onSpeak,
                                    onStopSpeak = onStopSpeak,
                                    onSaveFavorite = if (!message.isError) onSaveFavorite else null
                                )
                            }
                        }

                        when (val stream = uiState.streamState) {
                            is AiStreamState.Waiting -> {
                                item(key = "stream_waiting") {
                                    ThinkingIndicatorBubble(
                                        analyzingImage = stream.analyzingImage,
                                        searchingWeb = stream.searchingWeb
                                    )
                                }
                            }

                            is AiStreamState.Streaming -> {
                                item(key = "stream_active") {
                                    AssistantMessageBubble(
                                        text = stream.partialText,
                                        isError = false,
                                        isStreaming = true,
                                        showRetry = false,
                                        onCopy = onCopyText,
                                        onRetry = {},
                                        sourcesSummary = stream.sourcesSummary
                                    )
                                }
                            }

                            else -> Unit
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    PromptComposer(
                        draftText = uiState.draftText,
                        subjectMode = uiState.subjectMode,
                        pendingImagePath = uiState.pendingImagePath,
                        isLoadingImage = uiState.isLoadingImage,
                        isGenerating = uiState.isGenerating,
                        showMathBar = uiState.showMathBar,
                        onDraftChange = onDraftChange,
                        onSelectMode = onSelectMode,
                        onInsertMathSymbol = onInsertMathSymbol,
                        onToggleMathBar = onToggleMathBar,
                        onAttachClick = onAttachClick,
                        onRemoveImage = onRemoveImage,
                        onSend = onSend,
                        onStop = onStop,
                        reasoningMode = uiState.reasoningMode,
                        onSelectReasoningMode = onSelectReasoningMode,
                        webSearchEnabled = uiState.webSearchEnabled,
                        onToggleWebSearch = onToggleWebSearch,
                        pendingAttachment = uiState.pendingAttachment,
                        isListening = isListening,
                        onMicClick = onMicClick,
                        applyNavigationBarPadding = applyBottomNavBarPadding,
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }
            }
        }
    }
}
