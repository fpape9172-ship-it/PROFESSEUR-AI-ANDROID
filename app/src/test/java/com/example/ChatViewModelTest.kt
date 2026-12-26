package com.example

import android.graphics.Bitmap
import com.example.data.ai.AiErrorKind
import com.example.data.ai.ChatTurn
import com.example.data.ai.NetworkMonitor
import com.example.data.ai.ProfesseurAiService
import com.example.data.local.ChatDao
import com.example.data.local.ChatRepository
import com.example.data.local.ConversationEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.MessageEntity
import com.example.data.local.SearchHistoryEntity
import com.example.data.local.VocationalProgressEntity
import com.example.data.web.WebSearchBundle
import com.example.data.web.WebSearchService
import com.example.data.web.WebSearchSnippet
import com.example.ui.state.AiStreamState
import com.example.ui.state.ReasoningMode
import com.example.ui.state.SubjectMode
import com.example.ui.viewmodel.ChatViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `sendMessage streams reply and saves conversation locally`() = runTest {
        val fakeDao = FakeChatDao()
        val fakeAi = fakeAiService { _, _, _ ->
            emit("2 × 3 ")
            emit("= 6")
        }
        val vm = buildViewModel(fakeDao, fakeAi, online = true)

        vm.setSubjectMode(SubjectMode.MATHS)
        vm.setReasoningMode(ReasoningMode.DEEP)
        vm.updateDraft("Calcule 2 × 3")
        vm.sendMessage()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals(1, state.conversations.size)
        assertEquals(2, state.messages.size)
        assertEquals("user", state.messages[0].role)
        assertEquals("model", state.messages[1].role)
        assertEquals("2 × 3 = 6", state.messages[1].content)
        assertEquals(ReasoningMode.DEEP, state.reasoningMode)
        assertEquals(AiStreamState.Idle, state.streamState)
    }

    @Test
    fun `web search enabled attaches sources and stores search history`() = runTest {
        val fakeDao = FakeChatDao()
        var capturedWebContext: String? = null
        val fakeAi = fakeAiService { _, webCtx, _ ->
            capturedWebContext = webCtx
            emit("Synthèse vérifiée.")
        }
        val fakeWeb = object : WebSearchService() {
            override suspend fun searchLive(query: String, language: String): WebSearchBundle =
                WebSearchBundle(
                    snippets = listOf(WebSearchSnippet("Source 1", "Extrait test", "https://fr.wikipedia.org/wiki/Test")),
                    contextForAi = "CTX:$query",
                    sourcesSummary = "[1] Source 1 — https://fr.wikipedia.org/wiki/Test"
                )
        }
        val vm = buildViewModel(fakeDao, fakeAi, online = true, webSearchService = fakeWeb)

        vm.toggleWebSearch()
        vm.updateDraft("Actualité scientifique")
        vm.sendMessage()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertEquals("CTX:Actualité scientifique", capturedWebContext)
        assertTrue(state.messages.last().webGrounded)
        assertTrue(state.messages.last().sourcesSummary!!.contains("Source 1"))
        assertEquals(1, fakeDao.observeSearchHistory().first().size)
    }

    @Test
    fun `saveMessageToFavorites persists entry locally`() = runTest {
        val fakeDao = FakeChatDao()
        val vm = buildViewModel(fakeDao, fakeAiService { _, _, _ -> emit("ok") }, online = true)

        vm.saveMessageToFavorites("Théorème de Pythagore", "a² + b² = c²")
        advanceUntilIdle()

        val favs = fakeDao.observeFavorites().first()
        assertEquals(1, favs.size)
        assertEquals("Théorème de Pythagore", favs[0].title)
        assertEquals("a² + b² = c²", favs[0].content)
    }

    @Test
    fun `offline send surfaces NO_INTERNET error cleanly`() = runTest {
        val fakeDao = FakeChatDao()
        val fakeAi = fakeAiService { _, _, _ ->
            throw com.example.data.ai.OfflineException()
        }
        val vm = buildViewModel(fakeDao, fakeAi, online = false)

        vm.updateDraft("Nanga def ?")
        vm.sendMessage()
        advanceUntilIdle()

        val state = vm.uiState.value
        assertTrue(state.streamState is AiStreamState.Error)
        assertEquals(AiErrorKind.NO_INTERNET, (state.streamState as AiStreamState.Error).kind)
        assertTrue(state.messages.last().isError)
    }

    @Test
    fun `clearActiveConversation removes messages and keeps conversation ready`() = runTest {
        val fakeDao = FakeChatDao()
        val vm = buildViewModel(fakeDao, fakeAiService { _, _, _ -> emit("Réponse test") }, online = true)

        vm.updateDraft("Bonjour")
        vm.sendMessage()
        advanceUntilIdle()
        assertEquals(2, vm.uiState.value.messages.size)

        vm.clearActiveConversation()
        advanceUntilIdle()
        assertTrue(vm.uiState.value.messages.isEmpty())
    }

    @Test
    fun `insertMathSymbol appends real symbols to draft`() = runTest {
        val vm = buildViewModel(FakeChatDao(), fakeAiService { _, _, _ -> emit("ok") }, online = true)
        vm.updateDraft("A = π")
        vm.insertMathSymbol("×")
        vm.insertMathSymbol("r")
        vm.insertMathSymbol("²")
        assertEquals("A = π×r²", vm.uiState.value.draftText)
    }

    private fun fakeAiService(
        block: suspend kotlinx.coroutines.flow.FlowCollector<String>.(SubjectMode, String?, ReasoningMode) -> Unit
    ): ProfesseurAiService = object : ProfesseurAiService {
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
        ): Flow<String> = flow { block(subjectMode, webContext, reasoningMode) }
    }

    private fun buildViewModel(
        dao: FakeChatDao,
        aiService: ProfesseurAiService,
        online: Boolean,
        webSearchService: WebSearchService = WebSearchService()
    ): ChatViewModel {
        return ChatViewModel(
            repository = ChatRepository(dao),
            aiService = aiService,
            networkMonitor = object : NetworkMonitor {
                override fun isOnline(): Boolean = online
            },
            errorMessageProvider = { kind -> "ERR:${kind.name}" },
            defaultImagePromptProvider = { "Analyse cette image." },
            webSearchService = webSearchService
        )
    }

    private class FakeChatDao : ChatDao {
        private val conversations = MutableStateFlow<List<ConversationEntity>>(emptyList())
        private val messages = MutableStateFlow<List<MessageEntity>>(emptyList())
        private val favorites = MutableStateFlow<List<FavoriteEntity>>(emptyList())
        private val searches = MutableStateFlow<List<SearchHistoryEntity>>(emptyList())
        private val progress = MutableStateFlow<List<VocationalProgressEntity>>(emptyList())
        private var nextConvId = 1L
        private var nextMsgId = 1L
        private var nextFavId = 1L
        private var nextSearchId = 1L

        override fun observeConversations(): Flow<List<ConversationEntity>> =
            conversations.map { list -> list.sortedByDescending { it.updatedAt } }

        override suspend fun getConversationById(id: Long): ConversationEntity? =
            conversations.value.firstOrNull { it.id == id }

        override suspend fun insertConversation(conversation: ConversationEntity): Long {
            val id = if (conversation.id == 0L) nextConvId++ else conversation.id
            conversations.value = conversations.value.filterNot { it.id == id } + conversation.copy(id = id)
            return id
        }

        override suspend fun updateConversationHeader(id: Long, title: String, updatedAt: Long) {
            conversations.value = conversations.value.map {
                if (it.id == id) it.copy(title = title, updatedAt = updatedAt) else it
            }
        }

        override suspend fun updateConversationMode(id: Long, mode: String, updatedAt: Long) {
            conversations.value = conversations.value.map {
                if (it.id == id) it.copy(subjectMode = mode, updatedAt = updatedAt) else it
            }
        }

        override suspend fun touchConversation(id: Long, updatedAt: Long) {
            conversations.value = conversations.value.map {
                if (it.id == id) it.copy(updatedAt = updatedAt) else it
            }
        }

        override suspend fun deleteConversationById(id: Long) {
            conversations.value = conversations.value.filterNot { it.id == id }
            messages.value = messages.value.filterNot { it.conversationId == id }
        }

        override suspend fun deleteAllConversations() {
            conversations.value = emptyList()
            messages.value = emptyList()
        }

        override fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
            messages.map { list -> list.filter { it.conversationId == conversationId }.sortedBy { it.id } }

        override suspend fun getMessagesSnapshot(conversationId: Long): List<MessageEntity> =
            messages.value.filter { it.conversationId == conversationId }.sortedBy { it.id }

        override suspend fun insertMessage(message: MessageEntity): Long {
            val id = if (message.id == 0L) nextMsgId++ else message.id
            messages.value = messages.value + message.copy(id = id)
            return id
        }

        override suspend fun clearMessagesForConversation(conversationId: Long) {
            messages.value = messages.value.filterNot { it.conversationId == conversationId }
        }

        override suspend fun deleteMessageById(id: Long) {
            messages.value = messages.value.filterNot { it.id == id }
        }

        override suspend fun getImagePathsForConversation(conversationId: Long): List<String> =
            messages.value.filter { it.conversationId == conversationId }.mapNotNull { it.imagePath }

        override suspend fun getAllImagePaths(): List<String> =
            messages.value.mapNotNull { it.imagePath }

        override fun observeFavorites(): Flow<List<FavoriteEntity>> = favorites

        override suspend fun insertFavorite(favorite: FavoriteEntity): Long {
            val id = if (favorite.id == 0L) nextFavId++ else favorite.id
            favorites.value = favorites.value + favorite.copy(id = id)
            return id
        }

        override suspend fun deleteFavoriteById(id: Long) {
            favorites.value = favorites.value.filterNot { it.id == id }
        }

        override suspend fun deleteAllFavorites() {
            favorites.value = emptyList()
        }

        override fun observeSearchHistory(): Flow<List<SearchHistoryEntity>> = searches

        override suspend fun insertSearchHistory(entry: SearchHistoryEntity): Long {
            val id = if (entry.id == 0L) nextSearchId++ else entry.id
            searches.value = searches.value + entry.copy(id = id)
            return id
        }

        override suspend fun deleteSearchHistoryById(id: Long) {
            searches.value = searches.value.filterNot { it.id == id }
        }

        override suspend fun deleteAllSearchHistory() {
            searches.value = emptyList()
        }

        override fun observeVocationalProgress(): Flow<List<VocationalProgressEntity>> = progress

        override suspend fun upsertVocationalProgress(entry: VocationalProgressEntity) {
            progress.value = progress.value.filterNot { it.progressKey == entry.progressKey } + entry
        }

        override suspend fun deleteVocationalProgress(key: String) {
            progress.value = progress.value.filterNot { it.progressKey == key }
        }

        override suspend fun resetVocationalProgress() {
            progress.value = emptyList()
        }
    }
}
