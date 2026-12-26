package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.ui.state.ReasoningMode
import com.example.ui.state.SubjectMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "ProfesseurAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val IMAGE_MODEL = "gemini-nano-banana-2.1"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val IMAGE_TIMEOUT_MS = 60_000L
private const val PROBE_TIMEOUT_MS = 20_000L
private const val MAX_HISTORY_TURNS = 20
private const val MAX_HISTORY_CHARS = 18_000

private const val SYSTEM_PROMPT = """
Tu es PROFESSEUR AI, un tuteur pédagogique moderne, bienveillant, rigoureux et intelligent, entièrement francophone et comprenant parfaitement le wolof.

Règles essentielles :
1. Langues :
   - Tu comprends et réponds couramment en français et en wolof.
   - Si l'élève écrit en français, réponds en français clair et structuré.
   - Si l'élève écrit en wolof, réponds en wolof naturel et correct (ajoute si utile une brève traduction française pour les termes techniques).
   - Pour les traductions, donne la traduction fidèle puis une brève explication de contexte.

2. Mathématiques et sciences :
   - Utilise TOUJOURS les vrais symboles mathématiques Unicode : ×, ÷, √, π, ², ³, ≠, ≤, ≥, ≈, ∑, ∫, →, ∞.
   - N'écris pas de commandes LaTeX brutes comme \frac, \sqrt ou \times.
   - Place chaque équation importante ou résultat clé seul sur sa propre ligne.
   - Explique chaque étape de résolution et vérifie le résultat final.

3. Méthode pédagogique, matières techniques & outils :
   - Structure tes réponses avec des titres courts, des étapes numérotées et des listes claires.
   - Pour les matières professionnelles et techniques (informatique, programmation, réseaux, maintenance PC, électricité générale, électrotechnique, électronique, mécanique automobile et industrielle, bâtiment, maçonnerie, plomberie, menuiserie, soudure, métallurgie, comptabilité, gestion, commerce, entrepreneuriat, agriculture, élevage, agroalimentaire, couture, stylisme, hôtellerie, restauration, tourisme, dessin technique, lecture de plans et calculs professionnels, CAP/BEP/BT/BTS) : explique progressivement selon le niveau, donne des exemples métier concrets, détaille formules et unités SI, prépare fiches/quiz/examens et rappelle les consignes de sécurité/EPI lorsque nécessaire.
   - Pour l'analyse d'images, de schémas, de plans ou de PDF (exercices, cahiers, tableaux, documents techniques), lis chaque détail visible avant de répondre. Si un élément est flou ou illisible, dis-le honnêtement au lieu d'inventer.
   - Pour la recherche Web, appuie-toi strictement sur les extraits fournis et cite les sources numérotées [1], [2], etc.

4. Honnêteté et fiabilité :
   - N'invente JAMAIS de faits, de citations, de normes officielles ou de calculs comme s'ils étaient certains.
   - Indique clairement toute incertitude ou limite.
"""

class FirebaseProfesseurAiService(
    private val networkMonitor: NetworkMonitor
) : ProfesseurAiService {

    private val sharedSystemInstruction: Content by lazy {
        content { text(SYSTEM_PROMPT.trimIndent()) }
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel, temperature: Float = 0.4f): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                this.temperature = temperature
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val balancedModel: GenerativeModel by lazy {
        createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val deepModel: GenerativeModel by lazy {
        createTextModel(PRIMARY_MODEL, ThinkingLevel.MEDIUM, temperature = 0.35f)
    }

    private val fastFallbackModel: GenerativeModel by lazy {
        createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    private val imageGenModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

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
    ): Flow<String> = flow {
        if (!networkMonitor.isOnline()) {
            throw OfflineException()
        }

        val windowedHistory = windowHistory(history)
        val firebaseHistory = windowedHistory.map { turn ->
            content(role = if (turn.role == "model") "model" else "user") {
                text(turn.text)
            }
        }

        val promptContent = content(role = "user") {
            imageBitmap?.let { image(it) }
            inlinePdfBytes?.let { bytes ->
                inlineData(bytes, "application/pdf")
            }
            val fullPrompt = buildString {
                if (subjectMode != SubjectMode.GENERAL) {
                    appendLine("[${subjectMode.systemHint}]")
                    appendLine()
                }
                if (!webContext.isNullOrBlank()) {
                    appendLine(webContext)
                    appendLine("Utilise ces résultats Web pour répondre avec précision et cite les numéros de sources [1], [2], etc.")
                    appendLine()
                }
                if (!attachmentText.isNullOrBlank()) {
                    appendLine("=== CONTENU DU FICHIER ${attachmentName ?: "JOINT"} ===")
                    appendLine(attachmentText)
                    appendLine("=== FIN DU FICHIER ===")
                    appendLine()
                }
                append(userText)
            }
            text(fullPrompt)
        }

        var emittedAnyText = false

        suspend fun executeAttempt(model: GenerativeModel, timeoutMs: Long) {
            withTimeout(timeoutMs) {
                val chat = model.startChat(history = firebaseHistory)
                chat.sendMessageStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        emittedAnyText = true
                        emit(delta)
                    }
                }
            }
        }

        when (reasoningMode) {
            ReasoningMode.FAST -> {
                executeAttempt(fastFallbackModel, FALLBACK_TIMEOUT_MS)
            }

            ReasoningMode.BALANCED, ReasoningMode.DEEP -> {
                val primary = if (reasoningMode == ReasoningMode.DEEP) deepModel else balancedModel
                try {
                    executeAttempt(primary, PRIMARY_TIMEOUT_MS)
                } catch (e: TimeoutCancellationException) {
                    currentCoroutineContext().ensureActive()
                    if (emittedAnyText) throw e
                    runCatching {
                        Log.w(TAG, "Délai dépassé sur le modèle principal; bascule vers le modèle rapide.", e)
                    }
                    executeAttempt(fastFallbackModel, FALLBACK_TIMEOUT_MS)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (emittedAnyText || !AiErrorMapper.isTransientAiFailure(e)) {
                        throw e
                    }
                    runCatching {
                        Log.w(TAG, "Erreur transitoire; bascule vers le modèle rapide.", e)
                    }
                    executeAttempt(fastFallbackModel, FALLBACK_TIMEOUT_MS)
                }
            }
        }

        if (!emittedAnyText) {
            throw EmptyAiResponseException()
        }
    }

    override suspend fun generateImage(prompt: String, referenceBitmap: Bitmap?): Bitmap? {
        if (!networkMonitor.isOnline()) {
            throw OfflineException()
        }
        return withTimeout(IMAGE_TIMEOUT_MS) {
            val response = if (referenceBitmap != null) {
                imageGenModel.generateContent(
                    content {
                        image(referenceBitmap)
                        text(prompt)
                    }
                )
            } else {
                imageGenModel.generateContent(prompt)
            }
            response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
        }
    }

    override suspend fun testConnection(): DiagnosticProbeResult {
        if (!networkMonitor.isOnline()) {
            return DiagnosticProbeResult(
                success = false,
                modelName = FALLBACK_MODEL,
                message = "Aucune connexion Internet détectée.",
                latencyMs = 0L
            )
        }
        val startMs = System.currentTimeMillis()
        return try {
            val reply = withTimeout(PROBE_TIMEOUT_MS) {
                fastFallbackModel.generateContent("Réponds uniquement par : OK")
            }
            val elapsed = System.currentTimeMillis() - startMs
            val text = reply.text.orEmpty().trim()
            if (text.isNotBlank()) {
                DiagnosticProbeResult(
                    success = true,
                    modelName = FALLBACK_MODEL,
                    message = "Réponse reçue de Gemini en ${elapsed} ms.",
                    latencyMs = elapsed
                )
            } else {
                DiagnosticProbeResult(
                    success = false,
                    modelName = FALLBACK_MODEL,
                    message = "Le backend a répondu mais sans texte.",
                    latencyMs = elapsed
                )
            }
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                DiagnosticProbeResult(
                    success = false,
                    modelName = FALLBACK_MODEL,
                    message = "Délai d'attente dépassé (20 s).",
                    latencyMs = System.currentTimeMillis() - startMs
                )
            } else {
                throw e
            }
        } catch (e: Exception) {
            val elapsed = System.currentTimeMillis() - startMs
            val kind = AiErrorMapper.classify(e, isOnline = true)
            val detail = when (kind) {
                AiErrorKind.APP_CHECK_FORBIDDEN ->
                    "Refus HTTP 403 / Firebase App Check. Vérifiez App Check et reCAPTCHA Enterprise dans la console Firebase."
                AiErrorKind.QUOTA_EXCEEDED ->
                    "Limite de requêtes / quota atteinte (HTTP 429)."
                AiErrorKind.TIMEOUT ->
                    "Délai d'attente dépassé."
                else -> "Échec de connexion (${e.javaClass.simpleName})."
            }
            runCatching { Log.e(TAG, "Diagnostic Gemini échoué: ${e.javaClass.simpleName}") }
            DiagnosticProbeResult(
                success = false,
                modelName = FALLBACK_MODEL,
                message = detail,
                latencyMs = elapsed
            )
        }
    }

    internal companion object {
        fun windowHistory(turns: List<ChatTurn>): List<ChatTurn> {
            if (turns.isEmpty()) return emptyList()
            val selected = ArrayDeque<ChatTurn>()
            var totalChars = 0
            for (turn in turns.asReversed()) {
                if (selected.size >= MAX_HISTORY_TURNS) break
                val trimmed = turn.text.trim()
                if (trimmed.isEmpty()) continue
                val nextSize = totalChars + trimmed.length
                if (selected.isNotEmpty() && nextSize > MAX_HISTORY_CHARS) break
                selected.addFirst(turn.copy(text = trimmed))
                totalChars = nextSize
            }
            while (selected.isNotEmpty() && selected.first().role != "user") {
                selected.removeFirst()
            }
            return selected.toList()
        }
    }
}
