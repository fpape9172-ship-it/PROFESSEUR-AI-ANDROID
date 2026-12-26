package com.example.data.ai

import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import kotlinx.coroutines.TimeoutCancellationException
import java.io.IOException
import java.net.UnknownHostException

enum class AiErrorKind {
    NO_INTERNET,
    APP_CHECK_FORBIDDEN,
    QUOTA_EXCEEDED,
    TIMEOUT,
    EMPTY_RESPONSE,
    IMAGE_TOO_LARGE,
    BAD_REQUEST,
    GENERIC
}

object AiErrorMapper {
    private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
    private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
    private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
        "unavailable",
        "overloaded",
        "high demand",
        "resource exhausted",
        "resource_exhausted",
        "quota",
        "rate limit",
        "too many requests",
        "deadline exceeded"
    )

    fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    fun classify(error: Throwable, isOnline: Boolean = true): AiErrorKind {
        if (!isOnline || error is UnknownHostException) {
            return AiErrorKind.NO_INTERNET
        }
        if (error is TimeoutCancellationException || error is RequestTimeoutException) {
            return AiErrorKind.TIMEOUT
        }
        if (error is QuotaExceededException) {
            return AiErrorKind.QUOTA_EXCEEDED
        }
        val message = error.message.orEmpty().lowercase()
        return classifyMessage(message, error)
    }

    fun classifyMessage(message: String, error: Throwable? = null): AiErrorKind {
        val normalized = message.lowercase()
        return when {
            "app check" in normalized ||
                "403" in normalized ||
                "permission_denied" in normalized ||
                "unauthenticated" in normalized ||
                "attestation" in normalized -> AiErrorKind.APP_CHECK_FORBIDDEN

            "413" in normalized ||
                "payload too large" in normalized ||
                "too large" in normalized -> AiErrorKind.IMAGE_TOO_LARGE

            "429" in normalized ||
                "quota" in normalized ||
                "resource_exhausted" in normalized ||
                "resource exhausted" in normalized ||
                "rate limit" in normalized -> AiErrorKind.QUOTA_EXCEEDED

            "timeout" in normalized ||
                "timed out" in normalized ||
                "deadline exceeded" in normalized -> AiErrorKind.TIMEOUT

            "400" in normalized ||
                "invalid_argument" in normalized -> AiErrorKind.BAD_REQUEST

            "unable to resolve host" in normalized ||
                "failed to connect" in normalized ||
                "network" in normalized && error is IOException -> AiErrorKind.NO_INTERNET

            "empty" in normalized && "response" in normalized -> AiErrorKind.EMPTY_RESPONSE

            else -> AiErrorKind.GENERIC
        }
    }
}
