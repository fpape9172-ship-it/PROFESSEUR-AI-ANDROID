package com.example.data.local

import android.content.Context
import com.example.ui.state.LocalUserProfile
import com.example.ui.state.ReasoningMode
import com.example.ui.state.SchoolLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val PREFS_NAME = "professeur_ai_local_prefs"
private const val KEY_DISPLAY_NAME = "display_name"
private const val KEY_LANGUAGE = "language"
private const val KEY_SCHOOL_LEVEL = "school_level"
private const val KEY_REASONING_MODE = "reasoning_mode"
private const val KEY_WEB_DEFAULT = "web_search_default"
private const val KEY_AUTO_READ = "auto_read_aloud"

/**
 * Stockage local (sans compte) des préférences du mode invité PROFESSEUR AI.
 */
class LocalProfileStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _profile = MutableStateFlow(readProfile())
    val profile: StateFlow<LocalUserProfile> = _profile.asStateFlow()

    private fun readProfile(): LocalUserProfile = LocalUserProfile(
        displayName = prefs.getString(KEY_DISPLAY_NAME, null)?.takeIf { it.isNotBlank() }
            ?: "Invité PROFESSEUR AI",
        language = prefs.getString(KEY_LANGUAGE, "fr") ?: "fr",
        schoolLevel = SchoolLevel.fromKey(prefs.getString(KEY_SCHOOL_LEVEL, SchoolLevel.LYCEE.name)),
        reasoningMode = ReasoningMode.fromKey(prefs.getString(KEY_REASONING_MODE, ReasoningMode.BALANCED.name)),
        webSearchDefault = prefs.getBoolean(KEY_WEB_DEFAULT, false),
        autoReadAloud = prefs.getBoolean(KEY_AUTO_READ, false)
    )

    fun saveProfile(profile: LocalUserProfile) {
        val clean = profile.copy(
            displayName = profile.displayName.trim().take(80).ifBlank { "Invité PROFESSEUR AI" },
            language = profile.language.trim().take(16).ifBlank { "fr" }
        )
        prefs.edit()
            .putString(KEY_DISPLAY_NAME, clean.displayName)
            .putString(KEY_LANGUAGE, clean.language)
            .putString(KEY_SCHOOL_LEVEL, clean.schoolLevel.name)
            .putString(KEY_REASONING_MODE, clean.reasoningMode.name)
            .putBoolean(KEY_WEB_DEFAULT, clean.webSearchDefault)
            .putBoolean(KEY_AUTO_READ, clean.autoReadAloud)
            .apply()
        _profile.value = clean
    }

    fun updateReasoningMode(mode: ReasoningMode) {
        saveProfile(_profile.value.copy(reasoningMode = mode))
    }

    fun updateSchoolLevel(level: SchoolLevel) {
        saveProfile(_profile.value.copy(schoolLevel = level))
    }

    fun updateAutoReadAloud(enabled: Boolean) {
        saveProfile(_profile.value.copy(autoReadAloud = enabled))
    }

    fun updateWebSearchDefault(enabled: Boolean) {
        saveProfile(_profile.value.copy(webSearchDefault = enabled))
    }
}
