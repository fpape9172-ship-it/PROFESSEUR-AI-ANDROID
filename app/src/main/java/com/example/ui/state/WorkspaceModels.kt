package com.example.ui.state

import android.graphics.Bitmap

enum class AiSpace(val label: String, val shortLabel: String) {
    CHAT("Assistant IA", "Chat"),
    WEB("Recherche Web", "Web"),
    STUDIES("Espace Études", "Études"),
    CODE("Programmation", "Code"),
    DOCS("Docs & Médias", "Docs"),
    IMAGE("Studio Images", "Images"),
    VOICE("Assistant Vocal", "Vocal"),
    TRANSLATE("Traducteur", "Traduire"),
    PRO_TRAINING("Formation Professionnelle", "Pro");

    companion object {
        fun fromKey(key: String?): AiSpace =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: CHAT
    }
}

enum class ReasoningMode(val label: String, val description: String) {
    FAST("Rapide", "Réponses quasi instantanées"),
    BALANCED("Équilibré", "Précision et fluidité"),
    DEEP("Approfondi", "Raisonnement détaillé étape par étape");

    companion object {
        fun fromKey(key: String?): ReasoningMode =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: BALANCED
    }
}

enum class SchoolLevel(val label: String, val subtitle: String) {
    COLLEGE("Collège", "6e – 3e · Bases claires et progressives"),
    LYCEE("Lycée", "Seconde – Terminale · Bac et méthodologie"),
    UNIVERSITE("Université", "Licence – Master · Rigueur académique"),
    PRO("Professionnel", "Expertise terrain et synthèse rapide");

    companion object {
        fun fromKey(key: String?): SchoolLevel =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: LYCEE
    }
}

enum class StudyMode(val label: String) {
    COURSE("Cours complet"),
    EXERCISES("Exercices + Corrigés"),
    SUMMARY("Résumé structuré"),
    EXPLAIN("Explication simple")
}

enum class CodeLanguage(val label: String) {
    ANDROID("Android"),
    KOTLIN("Kotlin"),
    JAVA("Java"),
    PYTHON("Python"),
    JAVASCRIPT("JavaScript"),
    HTML("HTML"),
    CSS("CSS"),
    SQL("SQL"),
    REACT("React"),
    FLUTTER("Flutter")
}

enum class CodeTaskMode(val label: String) {
    GENERATE("Générer"),
    DEBUG("Déboguer"),
    OPTIMIZE("Optimiser"),
    EXPLAIN("Expliquer")
}

enum class AttachmentKind(val label: String) {
    IMAGE("Image"),
    PDF("PDF"),
    CODE_OR_TEXT("Document / Code")
}

data class MediaAttachment(
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val kind: AttachmentKind,
    val extractedText: String? = null,
    val inlineBytes: ByteArray? = null,
    val localImagePath: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MediaAttachment) return false
        return uriString == other.uriString && displayName == other.displayName && mimeType == other.mimeType
    }

    override fun hashCode(): Int {
        var result = uriString.hashCode()
        result = 31 * result + displayName.hashCode()
        result = 31 * result + mimeType.hashCode()
        return result
    }
}

data class LocalUserProfile(
    val displayName: String = "Invité PROFESSEUR AI",
    val language: String = "fr",
    val schoolLevel: SchoolLevel = SchoolLevel.LYCEE,
    val reasoningMode: ReasoningMode = ReasoningMode.BALANCED,
    val webSearchDefault: Boolean = false,
    val autoReadAloud: Boolean = false
)

sealed interface ToolResultState {
    data object Idle : ToolResultState
    data object Loading : ToolResultState
    data class Streaming(val text: String, val sourcesSummary: String? = null) : ToolResultState
    data class Success(val text: String, val sourcesSummary: String? = null) : ToolResultState
    data class Error(val message: String) : ToolResultState
}

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: Bitmap, val prompt: String) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}
