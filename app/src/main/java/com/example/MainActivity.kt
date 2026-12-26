package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.AiErrorKind
import com.example.data.ai.AndroidNetworkMonitor
import com.example.data.ai.FirebaseProfesseurAiService
import com.example.data.local.ChatRepository
import com.example.data.local.LocalProfileStore
import com.example.data.local.ProfesseurDatabase
import com.example.data.voice.VoiceAssistantManager
import com.example.data.web.WebSearchService
import com.example.security.configureAppCheck
import com.example.ui.ProfesseurAppShell
import com.example.ui.theme.ProfesseurAiTheme
import com.example.ui.viewmodel.ChatViewModel
import com.example.ui.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
    private var voiceManager: VoiceAssistantManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configurer Firebase App Check AVANT setContent, ViewModels et tout appel Firebase.
        configureAppCheck(this, intent)

        val appContext = applicationContext
        val database = ProfesseurDatabase.getInstance(appContext)
        val repository = ChatRepository(database.chatDao())
        val networkMonitor = AndroidNetworkMonitor(appContext)
        val aiService = FirebaseProfesseurAiService(networkMonitor)
        val webSearchService = WebSearchService()
        val profileStore = LocalProfileStore(appContext)
        val localVoiceManager = VoiceAssistantManager(appContext).also { voiceManager = it }

        val errorMessageProvider: (AiErrorKind) -> String = { kind ->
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

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )

        setContent {
            ProfesseurAiTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val chatViewModel: ChatViewModel = viewModel(
                        factory = ChatViewModel.Factory(
                            context = appContext,
                            aiService = aiService,
                            repository = repository,
                            networkMonitor = networkMonitor,
                            onAutoSpeak = { text ->
                                localVoiceManager.speak(text, profileStore.profile.value.language)
                            }
                        )
                    )
                    val studioViewModel: StudioViewModel = viewModel(
                        factory = StudioViewModel.Factory(
                            repository = repository,
                            aiService = aiService,
                            networkMonitor = networkMonitor,
                            webSearchService = webSearchService,
                            profileStore = profileStore,
                            voiceManager = localVoiceManager,
                            errorMessageProvider = errorMessageProvider
                        )
                    )
                    ProfesseurAppShell(
                        chatViewModel = chatViewModel,
                        studioViewModel = studioViewModel
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        voiceManager?.release()
        voiceManager = null
        super.onDestroy()
    }
}
