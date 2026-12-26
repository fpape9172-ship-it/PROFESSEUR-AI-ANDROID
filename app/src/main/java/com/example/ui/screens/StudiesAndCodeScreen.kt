package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.ToolResultCard
import com.example.ui.state.CodeLanguage
import com.example.ui.state.CodeTaskMode
import com.example.ui.state.SchoolLevel
import com.example.ui.state.StudyMode
import com.example.ui.state.ToolResultState

private val STUDY_SUBJECTS = listOf(
    "Mathématiques",
    "Physique-Chimie",
    "SVT",
    "Français",
    "Anglais",
    "Histoire-Géographie",
    "Philosophie",
    "Informatique"
)

private val CODE_SAMPLES = listOf(
    "Créer une fonction Kotlin qui valide une adresse e-mail",
    "Expliquer la différence entre StateFlow et SharedFlow",
    "Requête SQL pour lister les 5 meilleurs scores par classe"
)

@Composable
fun StudiesAndCodeScreen(
    studiesState: ToolResultState,
    codeState: ToolResultState,
    defaultSchoolLevel: SchoolLevel,
    isSpeaking: Boolean,
    onRunStudy: (SchoolLevel, String, StudyMode, String) -> Unit,
    onRunCode: (CodeLanguage, CodeTaskMode, Boolean, String) -> Unit,
    onCopy: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onSaveStudyFavorite: (String, String) -> Unit,
    onSaveCodeFavorite: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenProTraining: (() -> Unit)? = null
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                .padding(start = 20.dp, end = 20.dp, top = 16.dp)
        ) {
            Text(
                text = "Espace Études & Code",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.secondary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Études") },
                    icon = { Icon(Icons.Outlined.School, contentDescription = null) },
                    modifier = Modifier.testTag("tab_studies_inner")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Programmation") },
                    icon = { Icon(Icons.Outlined.Code, contentDescription = null) },
                    modifier = Modifier.testTag("tab_code_inner")
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            if (selectedTab == 0) {
                StudiesPane(
                    state = studiesState,
                    defaultLevel = defaultSchoolLevel,
                    isSpeaking = isSpeaking,
                    onRunStudy = onRunStudy,
                    onCopy = onCopy,
                    onSpeak = onSpeak,
                    onStopSpeak = onStopSpeak,
                    onSaveFavorite = onSaveStudyFavorite,
                    onOpenProTraining = onOpenProTraining,
                    modifier = Modifier.widthIn(max = 760.dp)
                )
            } else {
                CodePane(
                    state = codeState,
                    isSpeaking = isSpeaking,
                    onRunCode = onRunCode,
                    onCopy = onCopy,
                    onSpeak = onSpeak,
                    onStopSpeak = onStopSpeak,
                    onSaveFavorite = onSaveCodeFavorite,
                    modifier = Modifier.widthIn(max = 760.dp)
                )
            }
        }
    }
}

@Composable
private fun StudiesPane(
    state: ToolResultState,
    defaultLevel: SchoolLevel,
    isSpeaking: Boolean,
    onRunStudy: (SchoolLevel, String, StudyMode, String) -> Unit,
    onCopy: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onSaveFavorite: (String, String) -> Unit,
    onOpenProTraining: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    var level by rememberSaveable { mutableStateOf(defaultLevel) }
    var subject by rememberSaveable { mutableStateOf(STUDY_SUBJECTS.first()) }
    var mode by rememberSaveable { mutableStateOf(StudyMode.COURSE) }
    var topic by rememberSaveable { mutableStateOf("") }

    val isBusy = state is ToolResultState.Loading || state is ToolResultState.Streaming

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (onOpenProTraining != null) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenProTraining)
                        .testTag("studies_open_pro_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Engineering,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Matières Professionnelles & Techniques",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "24 métiers (CAP, BEP, BT, BTS) · Calculs, quiz & photos/PDF",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
        item {
            SectionLabel("Niveau scolaire")
            Spacer(Modifier.height(6.dp))
            ChipStrip(
                items = SchoolLevel.entries,
                selected = level,
                label = { it.label },
                onSelect = { level = it },
                tagPrefix = "study_level"
            )
        }
        item {
            SectionLabel("Matière")
            Spacer(Modifier.height(6.dp))
            ChipStrip(
                items = STUDY_SUBJECTS,
                selected = subject,
                label = { it },
                onSelect = { subject = it },
                tagPrefix = "study_subject"
            )
        }
        item {
            SectionLabel("Mode pédagogique")
            Spacer(Modifier.height(6.dp))
            ChipStrip(
                items = StudyMode.entries,
                selected = mode,
                label = { it.label },
                onSelect = { mode = it },
                tagPrefix = "study_mode"
            )
        }
        item {
            OutlinedTextField(
                value = topic,
                onValueChange = { topic = it },
                label = { Text("Chapitre, exercice ou question") },
                placeholder = { Text("Ex. : Équations du second degré, Δ et racines") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("study_topic_input")
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { onRunStudy(level, subject, mode, topic) },
                enabled = topic.isNotBlank() && !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("study_generate_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Générer ${mode.label.lowercase()}")
            }
        }
        item {
            ToolResultCard(
                state = state,
                title = "$subject · ${level.label}",
                isSpeaking = isSpeaking,
                onCopy = onCopy,
                onSpeak = onSpeak,
                onStopSpeak = onStopSpeak,
                onSaveFavorite = { content -> onSaveFavorite("$subject — $topic".take(55), content) },
                onRetry = { onRunStudy(level, subject, mode, topic) }
            )
        }
    }
}

@Composable
private fun CodePane(
    state: ToolResultState,
    isSpeaking: Boolean,
    onRunCode: (CodeLanguage, CodeTaskMode, Boolean, String) -> Unit,
    onCopy: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onSaveFavorite: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var language by rememberSaveable { mutableStateOf(CodeLanguage.KOTLIN) }
    var taskMode by rememberSaveable { mutableStateOf(CodeTaskMode.GENERATE) }
    var deepReasoning by rememberSaveable { mutableStateOf(false) }
    var prompt by rememberSaveable { mutableStateOf("") }

    val isBusy = state is ToolResultState.Loading || state is ToolResultState.Streaming

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionLabel("Langage ou technologie")
            Spacer(Modifier.height(6.dp))
            ChipStrip(
                items = CodeLanguage.entries,
                selected = language,
                label = { it.label },
                onSelect = { language = it },
                tagPrefix = "code_lang"
            )
        }
        item {
            SectionLabel("Action")
            Spacer(Modifier.height(6.dp))
            ChipStrip(
                items = CodeTaskMode.entries,
                selected = taskMode,
                label = { it.label },
                onSelect = { taskMode = it },
                tagPrefix = "code_task"
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Raisonnement approfondi",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Analyse complète des cas limites et performances.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = deepReasoning,
                        onCheckedChange = { deepReasoning = it },
                        modifier = Modifier.testTag("code_deep_switch")
                    )
                }
            }
        }
        item {
            SectionLabel("Exemples rapides")
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CODE_SAMPLES.forEach { sample ->
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { prompt = sample },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = sample.take(36) + "…",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text("Besoin technique ou code à analyser") },
                placeholder = { Text("Décrivez votre fonctionnalité ou collez le code…") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("code_prompt_input")
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { onRunCode(language, taskMode, deepReasoning, prompt) },
                enabled = prompt.isNotBlank() && !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("code_generate_button")
            ) {
                Icon(Icons.Outlined.Code, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("${taskMode.label} en ${language.label}")
            }
        }
        item {
            ToolResultCard(
                state = state,
                title = "${language.label} · ${taskMode.label}",
                isSpeaking = isSpeaking,
                onCopy = onCopy,
                onSpeak = onSpeak,
                onStopSpeak = onStopSpeak,
                onSaveFavorite = { content -> onSaveFavorite("${language.label} — ${taskMode.label}", content) },
                onRetry = { onRunCode(language, taskMode, deepReasoning, prompt) }
            )
        }
    }
}

@Composable
internal fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.secondary,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
internal fun <T> ChipStrip(
    items: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEachIndexed { index, item ->
            val isSelected = item == selected
            Surface(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(item) }
                    .testTag("${tagPrefix}_$index"),
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label(item),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
