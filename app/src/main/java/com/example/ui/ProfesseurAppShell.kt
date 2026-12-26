package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AutoAwesomeMosaic
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.screens.ArchivesScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DocsMediaAnalyzerScreen
import com.example.ui.screens.ImageStudioScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.ROUTE_TOOL_DOCS
import com.example.ui.screens.ROUTE_TOOL_IMAGE
import com.example.ui.screens.ROUTE_TOOL_PRO_TRAINING
import com.example.ui.screens.ROUTE_TOOL_TRANSLATE
import com.example.ui.screens.ROUTE_TOOL_VOICE
import com.example.ui.screens.ROUTE_TOOL_WEB
import com.example.ui.screens.StudiesAndCodeScreen
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.screens.TranslateScreen
import com.example.ui.screens.VocationalTrainingScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.screens.WebSearchScreen
import com.example.ui.state.AiSpace
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.StudioViewModel
import kotlinx.coroutines.launch

private enum class AppTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val testTag: String
) {
    CHAT("tab_chat", R.string.tab_chat, Icons.Outlined.ChatBubbleOutline, Icons.Rounded.ChatBubble, "nav_tab_chat"),
    STUDIOS("tab_studios", R.string.tab_studios, Icons.Outlined.AutoAwesomeMosaic, Icons.Rounded.AutoAwesomeMosaic, "nav_tab_studios"),
    STUDIES("tab_studies", R.string.tab_studies, Icons.Outlined.School, Icons.Rounded.School, "nav_tab_studies"),
    ARCHIVES("tab_archives", R.string.tab_archives, Icons.Outlined.History, Icons.Rounded.History, "nav_tab_archives"),
    PROFILE("tab_profile", R.string.tab_profile, Icons.Outlined.PersonOutline, Icons.Rounded.Person, "nav_tab_profile")
}

@Composable
fun ProfesseurAppShell(
    chatViewModel: ChatViewModel,
    studioViewModel: StudioViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val copiedMsg = stringResource(R.string.action_copied)

    var currentTab by rememberSaveable { mutableStateOf(AppTab.CHAT) }
    var activeToolRoute by rememberSaveable { mutableStateOf<String?>(null) }

    val chatState by chatViewModel.uiState.collectAsStateWithLifecycle()
    val profile by studioViewModel.profile.collectAsStateWithLifecycle()
    val favorites by studioViewModel.favorites.collectAsStateWithLifecycle()
    val searchHistory by studioViewModel.searchHistory.collectAsStateWithLifecycle()
    val vocationalProgress by studioViewModel.vocationalProgress.collectAsStateWithLifecycle()
    val studiesState by studioViewModel.studiesState.collectAsStateWithLifecycle()
    val codeState by studioViewModel.codeState.collectAsStateWithLifecycle()
    val vocationalState by studioViewModel.vocationalState.collectAsStateWithLifecycle()
    val voiceState by studioViewModel.voiceState.collectAsStateWithLifecycle()
    val translateState by studioViewModel.translateState.collectAsStateWithLifecycle()
    val webState by studioViewModel.webState.collectAsStateWithLifecycle()
    val webBundle by studioViewModel.webBundle.collectAsStateWithLifecycle()
    val docState by studioViewModel.docState.collectAsStateWithLifecycle()
    val imageGenState by studioViewModel.imageGenState.collectAsStateWithLifecycle()
    val diagnosticRunning by studioViewModel.diagnosticRunning.collectAsStateWithLifecycle()
    val diagnosticResult by studioViewModel.diagnosticResult.collectAsStateWithLifecycle()
    val isSpeaking by studioViewModel.voiceManager.isSpeaking.collectAsStateWithLifecycle()

    LaunchedEffect(profile.reasoningMode, profile.webSearchDefault) {
        if (chatState.messages.isEmpty() && chatState.activeConversationId == null) {
            chatViewModel.setReasoningMode(profile.reasoningMode)
            if (profile.webSearchDefault != chatState.webSearchEnabled) {
                chatViewModel.toggleWebSearch()
            }
        }
    }

    fun copyText(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("PROFESSEUR AI", text))
        scope.launch { snackbarHostState.showSnackbar(copiedMsg) }
    }

    fun saveFav(title: String, content: String, space: AiSpace) {
        studioViewModel.saveFavorite(title, content, space)
        scope.launch { snackbarHostState.showSnackbar("Enregistré dans les favoris.") }
    }

    val content: @Composable () -> Unit = {
        val tool = activeToolRoute
        if (tool != null) {
            when (tool) {
                ROUTE_TOOL_PRO_TRAINING -> VocationalTrainingScreen(
                    state = vocationalState,
                    progress = vocationalProgress,
                    isSpeaking = isSpeaking,
                    onRunVocational = studioViewModel::runVocational,
                    onToggleCompleted = studioViewModel::toggleVocationalCompleted,
                    onResetProgress = studioViewModel::resetVocationalProgress,
                    onCopy = ::copyText,
                    onSpeak = { studioViewModel.voiceManager.speak(it, profile.language) },
                    onStopSpeak = studioViewModel.voiceManager::stopSpeaking,
                    onSaveFavorite = { title, body -> saveFav(title, body, AiSpace.PRO_TRAINING) },
                    onBack = { activeToolRoute = null }
                )

                ROUTE_TOOL_IMAGE -> ImageStudioScreen(
                    state = imageGenState,
                    onGenerate = studioViewModel::generateImage,
                    onBack = { activeToolRoute = null }
                )

                ROUTE_TOOL_VOICE -> VoiceAssistantScreen(
                    state = voiceState,
                    voiceManager = studioViewModel.voiceManager,
                    defaultAutoSpeak = profile.autoReadAloud,
                    onAskVoice = studioViewModel::askVoiceAssistant,
                    onCopy = ::copyText,
                    onSaveFavorite = { title, body -> saveFav(title, body, AiSpace.VOICE) },
                    onBack = { activeToolRoute = null }
                )

                ROUTE_TOOL_TRANSLATE -> TranslateScreen(
                    state = translateState,
                    voiceManager = studioViewModel.voiceManager,
                    onTranslate = studioViewModel::translateText,
                    onCopy = ::copyText,
                    onSaveFavorite = { title, body -> saveFav(title, body, AiSpace.TRANSLATE) },
                    onBack = { activeToolRoute = null }
                )

                ROUTE_TOOL_WEB -> WebSearchScreen(
                    state = webState,
                    webBundle = webBundle,
                    isSpeaking = isSpeaking,
                    onSearch = studioViewModel::runWebSearch,
                    onCopy = ::copyText,
                    onSpeak = { studioViewModel.voiceManager.speak(it, profile.language) },
                    onStopSpeak = studioViewModel.voiceManager::stopSpeaking,
                    onSaveFavorite = { title, body -> saveFav(title, body, AiSpace.WEB) },
                    onBack = { activeToolRoute = null }
                )

                ROUTE_TOOL_DOCS -> DocsMediaAnalyzerScreen(
                    state = docState,
                    isSpeaking = isSpeaking,
                    onAnalyze = studioViewModel::analyzeDocument,
                    onCopy = ::copyText,
                    onSpeak = { studioViewModel.voiceManager.speak(it, profile.language) },
                    onStopSpeak = studioViewModel.voiceManager::stopSpeaking,
                    onSaveFavorite = { title, body -> saveFav(title, body, AiSpace.DOCS) },
                    onBack = { activeToolRoute = null }
                )

                else -> activeToolRoute = null
            }
        } else {
            when (currentTab) {
                AppTab.CHAT -> ChatScreen(
                    viewModel = chatViewModel,
                    voiceManager = studioViewModel.voiceManager,
                    autoReadAloud = profile.autoReadAloud,
                    applyBottomNavBarPadding = false
                )

                AppTab.STUDIOS -> ToolsHubScreen(
                    onOpenTool = { route -> activeToolRoute = route }
                )

                AppTab.STUDIES -> StudiesAndCodeScreen(
                    studiesState = studiesState,
                    codeState = codeState,
                    defaultSchoolLevel = profile.schoolLevel,
                    isSpeaking = isSpeaking,
                    onRunStudy = studioViewModel::runStudy,
                    onRunCode = studioViewModel::runCode,
                    onCopy = ::copyText,
                    onSpeak = { studioViewModel.voiceManager.speak(it, profile.language) },
                    onStopSpeak = studioViewModel.voiceManager::stopSpeaking,
                    onSaveStudyFavorite = { title, body -> saveFav(title, body, AiSpace.STUDIES) },
                    onSaveCodeFavorite = { title, body -> saveFav(title, body, AiSpace.CODE) },
                    onOpenProTraining = { activeToolRoute = ROUTE_TOOL_PRO_TRAINING }
                )

                AppTab.ARCHIVES -> ArchivesScreen(
                    conversations = chatState.conversations,
                    favorites = favorites,
                    searchHistory = searchHistory,
                    onOpenConversation = { id ->
                        chatViewModel.selectConversation(id)
                        currentTab = AppTab.CHAT
                    },
                    onDeleteConversation = chatViewModel::deleteConversation,
                    onClearConversations = chatViewModel::deleteAllConversations,
                    onDeleteFavorite = studioViewModel::deleteFavorite,
                    onClearFavorites = studioViewModel::clearFavorites,
                    onDeleteSearchEntry = studioViewModel::deleteSearchEntry,
                    onClearSearchHistory = studioViewModel::clearSearchHistory,
                    onCopy = ::copyText,
                    onSpeak = { studioViewModel.voiceManager.speak(it, profile.language) }
                )

                AppTab.PROFILE -> ProfileSettingsScreen(
                    profile = profile,
                    diagnosticRunning = diagnosticRunning,
                    diagnosticResult = diagnosticResult,
                    onSaveProfile = studioViewModel::saveProfile,
                    onRunDiagnostic = studioViewModel::runGeminiDiagnostic
                )
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp
        if (isWide) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab && activeToolRoute == null
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    activeToolRoute = null
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.icon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        content()
                    }
                }
            }
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (activeToolRoute == null) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 0.dp
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.icon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.secondary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    content()
                }
            }
        }
    }
}
