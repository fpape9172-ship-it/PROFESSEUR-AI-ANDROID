package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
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
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.media.AttachmentProcessor
import com.example.ui.components.ToolResultCard
import com.example.ui.state.AttachmentKind
import com.example.ui.state.MediaAttachment
import com.example.ui.state.ToolResultState
import com.example.ui.state.VocationalActivity
import com.example.ui.state.VocationalCategory
import com.example.ui.state.VocationalDomain
import com.example.ui.state.VocationalFramework
import com.example.ui.state.VocationalLevel
import com.example.ui.state.VocationalProgressSnapshot
import com.example.ui.util.ImageLoaderUtil
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocationalTrainingScreen(
    state: ToolResultState,
    progress: VocationalProgressSnapshot,
    isSpeaking: Boolean,
    onRunVocational: (VocationalDomain, VocationalLevel, VocationalActivity, VocationalFramework, String, MediaAttachment?) -> Unit,
    onToggleCompleted: (VocationalDomain, VocationalLevel, VocationalActivity) -> Unit,
    onResetProgress: () -> Unit,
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

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var level by rememberSaveable { mutableStateOf(VocationalLevel.BT) }
    var category by rememberSaveable { mutableStateOf(VocationalCategory.ALL) }
    val availableDomains = remember(level, category) {
        VocationalDomain.domainsFor(level, category).ifEmpty { VocationalDomain.domainsForLevel(level) }
    }
    var domain by rememberSaveable { mutableStateOf(VocationalDomain.ELECTRONIQUE) }
    var activity by rememberSaveable { mutableStateOf(VocationalActivity.COURS) }
    var framework by rememberSaveable { mutableStateOf(VocationalFramework.SENEGAL) }
    var topic by rememberSaveable { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }

    var attachment by remember { mutableStateOf<MediaAttachment?>(null) }
    var attachmentError by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(availableDomains) {
        if (domain !in availableDomains) {
            domain = availableDomains.first()
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                AttachmentProcessor.processUri(context, uri)
                    .onSuccess {
                        attachment = it
                        attachmentError = null
                        if (activity == VocationalActivity.COURS && topic.isBlank()) {
                            activity = VocationalActivity.ANALYSE_SCHEMA_DOC
                        }
                    }
                    .onFailure { attachmentError = it.message ?: "Impossible de charger cette image." }
            }
        }
    }

    val docLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                AttachmentProcessor.processUri(context, uri)
                    .onSuccess {
                        attachment = it
                        attachmentError = null
                        if (activity == VocationalActivity.COURS && topic.isBlank()) {
                            activity = VocationalActivity.ANALYSE_SCHEMA_DOC
                        }
                    }
                    .onFailure { attachmentError = it.message ?: "Impossible de lire ce document." }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUriStr?.let(Uri::parse)
        val file = pendingCameraPath?.let(::File)
        pendingCameraUriStr = null
        pendingCameraPath = null
        if (success && uri != null) {
            scope.launch {
                AttachmentProcessor.processUri(context, uri)
                    .onSuccess {
                        attachment = it
                        attachmentError = null
                        if (activity == VocationalActivity.COURS && topic.isBlank()) {
                            activity = VocationalActivity.ANALYSE_SCHEMA_DOC
                        }
                    }
                    .onFailure {
                        file?.delete()
                        attachmentError = it.message ?: "Impossible de lire la photo prise."
                    }
            }
        } else {
            file?.delete()
        }
    }

    fun launchCameraSafely() {
        runCatching {
            val (file, uri) = ImageLoaderUtil.createCameraOutputUri(context)
            pendingCameraPath = file.absolutePath
            pendingCameraUriStr = uri.toString()
            cameraLauncher.launch(uri)
        }.onFailure {
            pendingCameraPath?.let { p -> File(p).delete() }
            pendingCameraPath = null
            pendingCameraUriStr = null
            attachmentError = "Impossible d’ouvrir l’appareil photo sur cet appareil."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraSafely()
        } else {
            attachmentError = "Autorisation appareil photo refusée. Utilisez la galerie ou un fichier."
        }
    }

    fun requestCamera() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) launchCameraSafely() else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    val isBusy = state is ToolResultState.Loading || state is ToolResultState.Streaming
    val canSubmit = (topic.isNotBlank() || attachment != null) && !isBusy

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("pro_back_button")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
            },
            title = {
                Column {
                    Text(
                        text = "Matières Pro & Formation",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${VocationalLevel.orderedLevels.size} niveaux · ${VocationalDomain.entries.size} domaines · Photo & PDF",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        )
        PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.secondary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Assistant & TP") },
                icon = { Icon(Icons.Outlined.Engineering, contentDescription = null) },
                modifier = Modifier.testTag("pro_tab_course")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Progression (${progress.totalCompleted})") },
                icon = { Icon(Icons.AutoMirrored.Outlined.TrendingUp, contentDescription = null) },
                modifier = Modifier.testTag("pro_tab_progress")
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        SectionLabel("Niveau de l’apprenant")
                        Spacer(Modifier.height(6.dp))
                        ChipStrip(
                            items = VocationalLevel.orderedLevels,
                            selected = level,
                            label = { it.label },
                            onSelect = { level = it },
                            tagPrefix = "pro_level"
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${level.fullTitle} — ${level.guidance}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    item {
                        SectionLabel("Famille de métiers")
                        Spacer(Modifier.height(6.dp))
                        ChipStrip(
                            items = VocationalCategory.entries,
                            selected = category,
                            label = { it.label },
                            onSelect = { category = it },
                            tagPrefix = "pro_category"
                        )
                    }
                    item {
                        SectionLabel(
                            if (level == VocationalLevel.BT) "Spécialités BT (${availableDomains.size})"
                            else "Matière professionnelle (${availableDomains.size})"
                        )
                        Spacer(Modifier.height(6.dp))
                        ChipStrip(
                            items = availableDomains,
                            selected = domain,
                            label = { it.shortLabel },
                            onSelect = { domain = it },
                            tagPrefix = "pro_domain"
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = domain.label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    item {
                        SectionLabel("Aide demandée")
                        Spacer(Modifier.height(6.dp))
                        ChipStrip(
                            items = VocationalActivity.entries,
                            selected = activity,
                            label = { it.shortLabel },
                            onSelect = { activity = it },
                            tagPrefix = "pro_activity"
                        )
                    }
                    item {
                        SectionLabel("Référentiel")
                        Spacer(Modifier.height(6.dp))
                        ChipStrip(
                            items = VocationalFramework.entries,
                            selected = framework,
                            label = { it.label },
                            onSelect = { framework = it },
                            tagPrefix = "pro_framework"
                        )
                    }

                    if (domain.requiresSafetyWarning) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pro_safety_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = "Sécurité atelier : vérifiez toujours les EPI, la consignation et les procédures métier avant toute manipulation réelle.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SectionLabel("Analyser une photo, un schéma ou un PDF")
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = ::requestCamera,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pro_attach_camera_button")
                            ) {
                                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Photo")
                            }
                            OutlinedButton(
                                onClick = {
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pro_attach_gallery_button")
                            ) {
                                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Galerie")
                            }
                            OutlinedButton(
                                onClick = {
                                    docLauncher.launch(arrayOf("application/pdf", "text/*", "application/json", "application/xml"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pro_attach_doc_button")
                            ) {
                                Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("PDF")
                            }
                        }
                        attachmentError?.let { err ->
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        attachment?.let { att ->
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pro_attachment_preview")
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (att.kind == AttachmentKind.IMAGE && !att.localImagePath.isNullOrBlank()) {
                                        AsyncImage(
                                            model = File(att.localImagePath),
                                            contentDescription = att.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Description,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = att.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${att.kind.label} joint(e) pour analyse technique",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    IconButton(onClick = { attachment = null }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Retirer la pièce jointe",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionLabel("Sujets et cas concrets conseillés")
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            domain.sampleTopics.forEach { sample ->
                                Surface(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { topic = sample },
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = sample.take(36) + if (sample.length > 36) "…" else "",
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
                            value = topic,
                            onValueChange = { topic = it },
                            label = { Text("Thème, calcul, exercice ou consigne sur la photo") },
                            placeholder = { Text(domain.sampleTopics.first()) },
                            minLines = 3,
                            maxLines = 5,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pro_topic_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                onRunVocational(domain, level, activity, framework, topic, attachment)
                            },
                            enabled = canSubmit,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("pro_generate_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (attachment != null && topic.isBlank()) "Analyser la pièce jointe (${level.label})"
                                else "Lancer ${activity.shortLabel} (${level.label})"
                            )
                        }
                    }

                    item {
                        ToolResultCard(
                            state = state,
                            title = "${domain.shortLabel} · ${level.label} · ${activity.shortLabel}",
                            isSpeaking = isSpeaking,
                            onCopy = onCopy,
                            onSpeak = onSpeak,
                            onStopSpeak = onStopSpeak,
                            onSaveFavorite = { content ->
                                onSaveFavorite("${domain.shortLabel} (${level.label})", content)
                            },
                            onRetry = {
                                onRunVocational(domain, level, activity, framework, topic, attachment)
                            }
                        )
                    }
                }
            } else {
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
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Modules validés : ${progress.totalCompleted}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (progress.totalCompleted > 0) {
                                        IconButton(onClick = { showResetDialog = true }) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "Réinitialiser la progression",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Progression enregistrée localement pour ${domain.label} (${level.label}).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val doneHere = progress.completedCountFor(domain, level)
                                LinearProgressIndicator(
                                    progress = { doneHere.toFloat() / VocationalActivity.entries.size.coerceAtLeast(1) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                            }
                        }
                    }
                    items(VocationalActivity.entries, key = { it.name }) { act ->
                        val completed = progress.isCompleted(domain, level, act)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggleCompleted(domain, level, act) }
                                .testTag("pro_progress_item_${act.name}"),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (completed) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (completed) Icons.Outlined.CheckCircle
                                    else Icons.Outlined.RadioButtonUnchecked,
                                    contentDescription = if (completed) "Validé" else "Non validé",
                                    tint = if (completed) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = act.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = "${domain.shortLabel} · ${level.label}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Réinitialiser la progression ?") },
            text = { Text("Tous les modules cochés en Formation Professionnelle seront remis à zéro sur cet appareil.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    }
                ) {
                    Text("Réinitialiser", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
