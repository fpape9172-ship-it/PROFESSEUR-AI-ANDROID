package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.ai.DiagnosticProbeResult
import com.example.ui.state.LocalUserProfile
import com.example.ui.state.ReasoningMode
import com.example.ui.state.SchoolLevel

@Composable
fun ProfileSettingsScreen(
    profile: LocalUserProfile,
    diagnosticRunning: Boolean,
    diagnosticResult: DiagnosticProbeResult?,
    onSaveProfile: (LocalUserProfile) -> Unit,
    onRunDiagnostic: () -> Unit,
    modifier: Modifier = Modifier
) {
    var nameDraft by remember(profile.displayName) { mutableStateOf(profile.displayName) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text(
                text = "Profil & Paramètres",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Mode invité local · aucune clé API personnelle requise.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionLabel("Profil local (sans compte)")
                            OutlinedTextField(
                                value = nameDraft,
                                onValueChange = { nameDraft = it },
                                label = { Text("Nom affiché localement") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("profile_name_input")
                            )
                            Button(
                                onClick = {
                                    onSaveProfile(profile.copy(displayName = nameDraft.trim().ifBlank { "Invité PROFESSEUR AI" }))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag("profile_save_name_button")
                            ) {
                                Text("Enregistrer le nom")
                            }
                        }
                    }
                }

                item {
                    SectionLabel("Niveau scolaire par défaut")
                    Spacer(Modifier.height(6.dp))
                    ChipStrip(
                        items = SchoolLevel.entries,
                        selected = profile.schoolLevel,
                        label = { it.label },
                        onSelect = { onSaveProfile(profile.copy(schoolLevel = it)) },
                        tagPrefix = "profile_level"
                    )
                }

                item {
                    SectionLabel("Mode de raisonnement par défaut")
                    Spacer(Modifier.height(6.dp))
                    ChipStrip(
                        items = ReasoningMode.entries,
                        selected = profile.reasoningMode,
                        label = { it.label },
                        onSelect = { onSaveProfile(profile.copy(reasoningMode = it)) },
                        tagPrefix = "profile_reasoning"
                    )
                }

                item {
                    SectionLabel("Langue principale")
                    Spacer(Modifier.height(6.dp))
                    ChipStrip(
                        items = listOf("fr" to "Français", "wo" to "Wolof", "en" to "Anglais"),
                        selected = (profile.language to when (profile.language) {
                            "wo" -> "Wolof"
                            "en" -> "Anglais"
                            else -> "Français"
                        }),
                        label = { it.second },
                        onSelect = { onSaveProfile(profile.copy(language = it.first)) },
                        tagPrefix = "profile_lang"
                    )
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ToggleRow(
                                title = "Lecture vocale automatique",
                                subtitle = "Lit chaque nouvelle réponse à voix haute.",
                                checked = profile.autoReadAloud,
                                onCheckedChange = { onSaveProfile(profile.copy(autoReadAloud = it)) },
                                testTag = "profile_autospeak_switch"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            ToggleRow(
                                title = "Recherche Web activée par défaut",
                                subtitle = "Vérifie les réponses du chat avec DuckDuckGo & Wikipedia.",
                                checked = profile.webSearchDefault,
                                onCheckedChange = { onSaveProfile(profile.copy(webSearchDefault = it)) },
                                testTag = "profile_webdefault_switch"
                            )
                        }
                    }
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "Sécurité Firebase & Diagnostic Gemini",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "Application : ${BuildConfig.APPLICATION_ID}\n" +
                                    "Variante : ${if (BuildConfig.DEBUG) "Debug (fournisseur App Check Debug isolé)" else "Release (reCAPTCHA Enterprise uniquement)"}\n" +
                                    "Backend IA : Firebase AI Logic (aucune clé Gemini personnelle).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onRunDiagnostic,
                                enabled = !diagnosticRunning,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("diagnostic_test_button")
                            ) {
                                if (diagnosticRunning) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Test en cours…")
                                } else {
                                    Icon(Icons.Outlined.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Tester la connexion Gemini")
                                }
                            }
                            diagnosticResult?.let { res ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (res.success) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("diagnostic_result_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (res.success) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (res.success) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "${res.message}\nModèle : ${res.modelName} · ${res.latencyMs} ms",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (res.success) MaterialTheme.colorScheme.onPrimaryContainer
                                            else MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
