package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.ChatTurn
import com.example.data.ai.NetworkMonitor
import com.example.data.ai.ProfesseurAiService
import com.example.data.local.ChatRepository
import com.example.data.local.ProfesseurDatabase
import com.example.ui.screens.ChatScreen
import com.example.ui.state.ReasoningMode
import com.example.ui.state.SubjectMode
import com.example.ui.state.VocationalActivity
import com.example.ui.state.VocationalDomain
import com.example.ui.state.VocationalLevel
import com.example.ui.theme.ProfesseurAiTheme
import com.example.ui.viewmodel.ChatViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name and french resources match PROFESSEUR AI`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("PROFESSEUR AI", context.getString(R.string.app_name))
        assertEquals("Mode invité", context.getString(R.string.guest_mode_badge))
        assertTrue(context.getString(R.string.app_tagline).contains("wolof"))
    }

    @Test
    fun `room v2 database persists conversations favorites search history and vocational progress`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ProfesseurDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ChatRepository(db.chatDao())
            val convId = repo.createConversation("Équations du 2e degré", "MATHS")
            repo.addMessage(
                conversationId = convId,
                role = "user",
                content = "Résous x² - 4 = 0",
                attachmentLabel = "exo.pdf",
                attachmentMime = "application/pdf"
            )
            repo.addMessage(
                conversationId = convId,
                role = "model",
                content = "x = 2 ou x = -2",
                webGrounded = true,
                sourcesSummary = "[1] Source"
            )
            assertEquals(2, repo.getMessagesSnapshot(convId).size)
            assertEquals("exo.pdf", repo.getMessagesSnapshot(convId).first().attachmentLabel)

            repo.saveFavorite("Formule", "x = ±2", "MATHS")
            assertEquals(1, repo.observeFavorites().first().size)

            repo.addSearchHistory("Pythagore", "a² + b² = c²")
            assertEquals(1, repo.observeSearchHistory().first().size)

            repo.markVocationalCompleted(
                VocationalDomain.ELECTRONIQUE,
                VocationalLevel.BT,
                VocationalActivity.TP_SIMULATION
            )
            assertTrue(
                repo.observeVocationalProgress().first().isCompleted(
                    VocationalDomain.ELECTRONIQUE,
                    VocationalLevel.BT,
                    VocationalActivity.TP_SIMULATION
                )
            )

            repo.deleteConversation(convId)
            assertTrue(repo.getMessagesSnapshot(convId).isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `chat screen displays welcome starters and math symbol bar toggles cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, ProfesseurDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val vm = ChatViewModel(
            repository = ChatRepository(db.chatDao()),
            aiService = object : ProfesseurAiService {
                override fun streamReply(
                    history: List<ChatTurn>,
                    userText: String,
                    imageBitmap: Bitmap?,
                    inlinePdfBytes: ByteArray?,
                    attachmentText: String?,
                    attachmentName: String?,
                    webContext: String?,
                    subjectMode: SubjectMode,
                    reasoningMode: ReasoningMode
                ): Flow<String> = flow { emit("Réponse pédagogique") }
            },
            networkMonitor = object : NetworkMonitor {
                override fun isOnline(): Boolean = true
            },
            errorMessageProvider = { "Erreur" },
            defaultImagePromptProvider = { "Analyse" }
        )

        composeTestRule.setContent {
            ProfesseurAiTheme {
                ChatScreen(viewModel = vm)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("starter_math_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("starter_wolof_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("math_bar_toggle_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("math_sym_√").assertIsDisplayed()
        composeTestRule.onNodeWithTag("prompt_input").performTextInput("Calculer ")
        composeTestRule.onNodeWithTag("math_sym_√").performClick()
        composeTestRule.waitForIdle()

        assertEquals("Calculer √", vm.uiState.value.draftText)
        db.close()
    }
}
