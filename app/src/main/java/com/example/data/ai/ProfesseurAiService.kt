package com.example.data.ai

import android.graphics.Bitmap
import com.example.ui.state.ReasoningMode
import com.example.ui.state.SubjectMode
import kotlinx.coroutines.flow.Flow

data class ChatTurn(
    val role: String, // "user" or "model"
    val text: String
)

data class DiagnosticProbeResult(
    val success: Boolean,
    val modelName: String,
    val message: String,
    val latencyMs: Long
)

class EmptyAiResponseException : Exception("Empty model response")

class OfflineException : Exception("No internet connection")

interface ProfesseurAiService {
    fun streamReply(
        history: List<ChatTurn>,
        userText: String,
        imageBitmap: Bitmap? = null,
        inlinePdfBytes: ByteArray? = null,
        attachmentText: String? = null,
        attachmentName: String? = null,
        webContext: String? = null,
        subjectMode: SubjectMode = SubjectMode.GENERAL,
        reasoningMode: ReasoningMode = ReasoningMode.BALANCED
    ): Flow<String>

    suspend fun generateImage(
        prompt: String,
        referenceBitmap: Bitmap? = null
    ): Bitmap? = null

    suspend fun testConnection(): DiagnosticProbeResult =
        DiagnosticProbeResult(false, "non configuré", "Test non disponible.", 0L)
}
