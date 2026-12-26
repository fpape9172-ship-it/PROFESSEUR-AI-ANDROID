package com.example.ui.state

import com.example.data.ai.AiErrorKind
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity

sealed interface AiStreamState {
    data object Idle : AiStreamState
    data class Waiting(val analyzingImage: Boolean = false, val searchingWeb: Boolean = false) : AiStreamState
    data class Streaming(val partialText: String, val sourcesSummary: String? = null) : AiStreamState
    data class Error(val kind: AiErrorKind, val messageResFallback: String? = null) : AiStreamState
}

data class ChatUiState(
    val conversations: List<ConversationEntity> = emptyList(),
    val activeConversationId: Long? = null,
    val activeConversationTitle: String = "Nouvelle conversation",
    val messages: List<MessageEntity> = emptyList(),
    val subjectMode: SubjectMode = SubjectMode.GENERAL,
    val reasoningMode: ReasoningMode = ReasoningMode.BALANCED,
    val webSearchEnabled: Boolean = false,
    val draftText: String = "",
    val pendingImagePath: String? = null,
    val pendingAttachment: MediaAttachment? = null,
    val isLoadingImage: Boolean = false,
    val showMathBar: Boolean = false,
    val searchQuery: String = "",
    val streamState: AiStreamState = AiStreamState.Idle,
    val noticeMessage: String? = null
) {
    val isGenerating: Boolean
        get() = streamState is AiStreamState.Waiting || streamState is AiStreamState.Streaming

    val filteredConversations: List<ConversationEntity>
        get() = if (searchQuery.isBlank()) {
            conversations
        } else {
            val q = searchQuery.trim().lowercase()
            conversations.filter { it.title.lowercase().contains(q) }
        }
}
