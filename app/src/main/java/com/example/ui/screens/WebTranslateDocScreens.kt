package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.media.AttachmentProcessor
import com.example.data.voice.VoiceAssistantManager
import com.example.data.web.WebSearchBundle
import com.example.ui.components.ToolResultCard
import com.example.ui.state.MediaAttachment
import com.example.ui.state.ToolResultState
import kotlinx.coroutines.launch

private val TRANSLATION_LANGUAGES = listOf(
    "Français",
    "Wolof",
    "Pulaar",
    "Sérère",
    "Anglais",
    "Arabe",
    "Espagnol",
    "Portugais",
    "Allemand",
    "Italien"
)

private val DOC_PRESETS = listOf(
    "Résume ce document en 5 points clés.",
    "Explique les notions difficiles étape par étape.",
    "Résous les exercices présents dans ce fichier.",
    "Corrige l'orthographe et améliore la structure."
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebSearchScreen(
    state: ToolResultState,
    webBundle: WebSearchBundle?,
    isSpeaking: Boolean,
    onSearch: (String) -> Unit,
    onCopy: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onSaveFavorite: (String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val uriHandler = LocalUriHandler.current
    var query by rememberSaveable { mutableStateOf("") }
    val isBusy = state is ToolResultState.Loading || state is ToolResultState.Streaming

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ),
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("web_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
            },
            title = {
                Text("Recherche Web Temps Réel", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        )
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
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Que souhaitez-vous vérifier en direct ?") },
                        placeholder = { Text("Ex. : Résultats scientifiques récents, histoire, géographie…") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("web_query_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onSearch(query) },
                        enabled = query.isNotBlank() && !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("web_search_button")
                    ) {
                        Icon(Icons.Outlined.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Rechercher et synthétiser")
                    }
                }
                item {
                    ToolResultCard(
                        state = state,
                        title = "Synthèse Web vérifiée",
                        isSpeaking = isSpeaking,
                        onCopy = onCopy,
                        onSpeak = onSpeak,
                        onStopSpeak = onStopSpeak,
                        onSaveFavorite = { content -> onSaveFavorite("Web — ${query.take(40)}", content) },
                        onRetry = { onSearch(query) }
                    )
                }
                if (webBundle != null && webBundle.snippets.isNotEmpty()) {
                    item {
                        SectionLabel("Sources en direct (${webBundle.snippets.size})")
                    }
                    items(webBundle.snippets, key = { it.url }) { snippet ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { runCatching { uriHandler.openUri(snippet.url) } }
                                .testTag("web_source_card"),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = snippet.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (snippet.snippet.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = snippet.snippet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = snippet.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                        maxLines = 1
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.OpenInNew,
                                    contentDescription = "Ouvrir la source",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslateScreen(
    state: ToolResultState,
    voiceManager: VoiceAssistantManager,
    onTranslate: (String, String, String) -> Unit,
    onCopy: (String) -> Unit,
    onSaveFavorite: (String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val isListening by voiceManager.isListening.collectAsStateWithLifecycle()
    val isSpeaking by voiceManager.isSpeaking.collectAsStateWithLifecycle()

    var sourceLang by rememberSaveable { mutableStateOf("Français") }
    var targetLang by rememberSaveable { mutableStateOf("Wolof") }
    var inputText by rememberSaveable { mutableStateOf("") }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceManager.startListening("fr-FR") { spoken ->
                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
            }
        }
    }

    val isBusy = state is ToolResultState.Loading || state is ToolResultState.Streaming

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ),
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("translate_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
            },
            title = {
                Text("Traducteur multilingue", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        )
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
                    SectionLabel("Langue source")
                    Spacer(Modifier.height(6.dp))
                    ChipStrip(
                        items = TRANSLATION_LANGUAGES,
                        selected = sourceLang,
                        label = { it },
                        onSelect = { sourceLang = it },
                        tagPrefix = "tr_src"
                    )
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        OutlinedButton(
                            onClick = {
                                val tmp = sourceLang
                                sourceLang = targetLang
                                targetLang = tmp
                            },
                            modifier = Modifier.testTag("translate_swap_button")
                        ) {
                            Icon(Icons.Outlined.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("$sourceLang ↔ $targetLang")
                        }
                    }
                }
                item {
                    SectionLabel("Langue cible")
                    Spacer(Modifier.height(6.dp))
                    ChipStrip(
                        items = TRANSLATION_LANGUAGES,
                        selected = targetLang,
                        label = { it },
                        onSelect = { targetLang = it },
                        tagPrefix = "tr_dst"
                    )
                }
                item {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        label = { Text("Texte à traduire") },
                        placeholder = { Text("Écrivez ou dictez votre phrase…") },
                        minLines = 3,
                        maxLines = 6,
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    if (isListening) {
                                        voiceManager.stopListening()
                                    } else {
                                        val ok = ContextCompat.checkSelfPermission(
                                            context, Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (ok) {
                                            voiceManager.startListening("fr-FR") { spoken ->
                                                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
                                            }
                                        } else {
                                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("translate_mic_button")
                            ) {
                                Icon(
                                    imageVector = if (isListening) Icons.Rounded.Stop else Icons.Outlined.Mic,
                                    contentDescription = stringResource(R.string.cd_mic_dictate),
                                    tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("translate_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onTranslate(inputText, sourceLang, targetLang) },
                        enabled = inputText.isNotBlank() && !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("translate_button")
                    ) {
                        Icon(Icons.Outlined.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Traduire $sourceLang → $targetLang")
                    }
                }
                item {
                    ToolResultCard(
                        state = state,
                        title = "Traduction ($sourceLang → $targetLang)",
                        isSpeaking = isSpeaking,
                        onCopy = onCopy,
                        onSpeak = { voiceManager.speak(it) },
                        onStopSpeak = { voiceManager.stopSpeaking() },
                        onSaveFavorite = { content ->
                            onSaveFavorite("$sourceLang → $targetLang", content)
                        },
                        onRetry = { onTranslate(inputText, sourceLang, targetLang) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocsMediaAnalyzerScreen(
    state: ToolResultState,
    isSpeaking: Boolean,
    onAnalyze: (MediaAttachment, String) -> Unit,
    onCopy: (String) -> Unit,
    onSpeak: (String) -> Unit,
    onStopSpeak: () -> Unit,
    onSaveFavorite: (String, String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var attachment by remember { mutableStateOf<MediaAttachment?>(null) }
    var loadError by rememberSaveable { mutableStateOf<String?>(null) }
    var instruction by rememberSaveable { mutableStateOf(DOC_PRESETS.first()) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                AttachmentProcessor.processUri(context, uri)
                    .onSuccess { attachment = it; loadError = null }
                    .onFailure { loadError = it.message }
            }
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                AttachmentProcessor.processUri(context, uri)
                    .onSuccess { attachment = it; loadError = null }
                    .onFailure { loadError = it.message }
            }
        }
    }

    val isBusy = state is ToolResultState.Loading || state is ToolResultState.Streaming

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ),
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("docs_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
            },
            title = {
                Text("Docs & Médias", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        )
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("docs_pick_image_button")
                        ) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Image")
                        }
                        OutlinedButton(
                            onClick = {
                                docPicker.launch(arrayOf("application/pdf", "text/*", "application/json", "application/xml"))
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("docs_pick_file_button")
                        ) {
                            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF / Code")
                        }
                    }
                    loadError?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
                attachment?.let { att ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(att.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                    Text(att.kind.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                IconButton(onClick = { attachment = null }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Retirer", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                item {
                    SectionLabel("Consignes rapides")
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DOC_PRESETS.forEach { preset ->
                            Surface(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { instruction = preset },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                    Text(preset.take(28) + "…", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = instruction,
                        onValueChange = { instruction = it },
                        label = { Text("Instruction d’analyse") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("docs_instruction_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { attachment?.let { onAnalyze(it, instruction) } },
                        enabled = attachment != null && !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("docs_analyze_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Analyser le fichier")
                    }
                }
                item {
                    ToolResultCard(
                        state = state,
                        title = attachment?.displayName ?: "Analyse de document",
                        isSpeaking = isSpeaking,
                        onCopy = onCopy,
                        onSpeak = onSpeak,
                        onStopSpeak = onStopSpeak,
                        onSaveFavorite = { content ->
                            onSaveFavorite(attachment?.displayName ?: "Analyse document", content)
                        },
                        onRetry = { attachment?.let { onAnalyze(it, instruction) } }
                    )
                }
            }
        }
    }
}
