package com.example

import com.example.data.ai.AiErrorKind
import com.example.data.ai.AiErrorMapper
import com.example.data.ai.ChatTurn
import com.example.data.ai.FirebaseProfesseurAiService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.UnknownHostException

class AiErrorMapperTest {

    @Test
    fun `classify detects offline state`() {
        val kind = AiErrorMapper.classify(UnknownHostException("host"), isOnline = false)
        assertEquals(AiErrorKind.NO_INTERNET, kind)
    }

    @Test
    fun `classifyMessage detects App Check 403 error`() {
        val kind = AiErrorMapper.classifyMessage("HTTP 403 App Check token is invalid")
        assertEquals(AiErrorKind.APP_CHECK_FORBIDDEN, kind)
    }

    @Test
    fun `classifyMessage detects quota 429 error`() {
        val kind = AiErrorMapper.classifyMessage("429 RESOURCE_EXHAUSTED quota exceeded")
        assertEquals(AiErrorKind.QUOTA_EXCEEDED, kind)
    }

    @Test
    fun `classifyMessage detects timeout error`() {
        val kind = AiErrorMapper.classifyMessage("Request deadline exceeded / timed out")
        assertEquals(AiErrorKind.TIMEOUT, kind)
    }

    @Test
    fun `classifyMessage detects oversized payload`() {
        val kind = AiErrorMapper.classifyMessage("HTTP 413 Payload Too Large")
        assertEquals(AiErrorKind.IMAGE_TOO_LARGE, kind)
    }

    @Test
    fun `windowHistory limits long conversations and starts with user turn`() {
        val turns = (1..30).flatMap { idx ->
            listOf(
                ChatTurn(role = "user", text = "Question $idx"),
                ChatTurn(role = "model", text = "Réponse $idx")
            )
        }
        val windowed = FirebaseProfesseurAiService.windowHistory(turns)
        assertTrue(windowed.size <= 20)
        assertEquals("user", windowed.first().role)
        assertEquals("Réponse 30", windowed.last().text)
    }
}
