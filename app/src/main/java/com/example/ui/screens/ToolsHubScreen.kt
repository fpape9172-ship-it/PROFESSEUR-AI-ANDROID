package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

const val ROUTE_TOOL_PRO_TRAINING = "tool_pro_training"
const val ROUTE_TOOL_IMAGE = "tool_image"
const val ROUTE_TOOL_VOICE = "tool_voice"
const val ROUTE_TOOL_TRANSLATE = "tool_translate"
const val ROUTE_TOOL_WEB = "tool_web"
const val ROUTE_TOOL_DOCS = "tool_docs"

private data class StudioHubItem(
    val route: String,
    val title: String,
    val subtitle: String,
    val badge: String,
    val icon: ImageVector,
    val testTag: String
)

private val STUDIO_ITEMS = listOf(
    StudioHubItem(
        route = ROUTE_TOOL_PRO_TRAINING,
        title = "Matières Pro & Formation",
        subtitle = "24 métiers (Info, Électricité, Mécanique, Bâtiment, Menuiserie, Soudure, Couture, Hôtellerie, Agri/Élevage, Gestion…), CAP à Master, calculs, quiz & photos/PDF.",
        badge = "24 domaines",
        icon = Icons.Outlined.Engineering,
        testTag = "hub_pro_training"
    ),
    StudioHubItem(
        route = ROUTE_TOOL_WEB,
        title = "Recherche Web Temps Réel",
        subtitle = "Croise DuckDuckGo & Wikipedia en direct avec une synthèse sourcée par l’IA.",
        badge = "Direct",
        icon = Icons.Outlined.Language,
        testTag = "hub_web"
    ),
    StudioHubItem(
        route = ROUTE_TOOL_DOCS,
        title = "Docs & Médias",
        subtitle = "Analyse d’images, PDF (≤ 18 Mo) et fichiers texte ou code source.",
        badge = "Multi-format",
        icon = Icons.Outlined.Description,
        testTag = "hub_docs"
    ),
    StudioHubItem(
        route = ROUTE_TOOL_TRANSLATE,
        title = "Traducteur multilingue",
        subtitle = "Français, Wolof, Pulaar, Sérère, Anglais, Arabe, Espagnol, Portugais…",
        badge = "10 langues",
        icon = Icons.Outlined.Translate,
        testTag = "hub_translate"
    ),
    StudioHubItem(
        route = ROUTE_TOOL_VOICE,
        title = "Assistant Vocal",
        subtitle = "Dictée au microphone en direct et lecture audio naturelle des réponses.",
        badge = "Voix",
        icon = Icons.Outlined.Mic,
        testTag = "hub_voice"
    ),
    StudioHubItem(
        route = ROUTE_TOOL_IMAGE,
        title = "Studio Images IA",
        subtitle = "Génération et édition d’images via Firebase AI Logic (plan Blaze requis).",
        badge = "Création",
        icon = Icons.Outlined.Image,
        testTag = "hub_image"
    )
)

@Composable
fun ToolsHubScreen(
    onOpenTool: (String) -> Unit,
    modifier: Modifier = Modifier
) {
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
                text = "Studios IA",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Tous les outils spécialisés de PROFESSEUR AI, sans compte requis.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .testTag("tools_hub_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(STUDIO_ITEMS, key = { it.route }) { item ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onOpenTool(item.route) }
                            .testTag(item.testTag),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                        )
                                    ) {
                                        Text(
                                            text = item.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
