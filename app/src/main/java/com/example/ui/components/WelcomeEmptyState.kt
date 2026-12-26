package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.state.SubjectMode

private data class StarterItem(
    val titleRes: Int,
    val subtitleRes: Int,
    val promptRes: Int,
    val mode: SubjectMode,
    val icon: ImageVector,
    val tag: String
)

private val STARTERS = listOf(
    StarterItem(
        titleRes = R.string.starter_math_title,
        subtitleRes = R.string.starter_math_subtitle,
        promptRes = R.string.starter_math_prompt,
        mode = SubjectMode.MATHS,
        icon = Icons.Outlined.Functions,
        tag = "starter_math_card"
    ),
    StarterItem(
        titleRes = R.string.starter_homework_title,
        subtitleRes = R.string.starter_homework_subtitle,
        promptRes = R.string.starter_homework_prompt,
        mode = SubjectMode.HOMEWORK,
        icon = Icons.AutoMirrored.Outlined.MenuBook,
        tag = "starter_homework_card"
    ),
    StarterItem(
        titleRes = R.string.starter_wolof_title,
        subtitleRes = R.string.starter_wolof_subtitle,
        promptRes = R.string.starter_wolof_prompt,
        mode = SubjectMode.WOLOF,
        icon = Icons.Outlined.Translate,
        tag = "starter_wolof_card"
    ),
    StarterItem(
        titleRes = R.string.starter_writing_title,
        subtitleRes = R.string.starter_writing_subtitle,
        promptRes = R.string.starter_writing_prompt,
        mode = SubjectMode.WRITING,
        icon = Icons.Outlined.EditNote,
        tag = "starter_writing_card"
    )
)

@Composable
fun WelcomeEmptyState(
    onSelectStarter: (prompt: String, mode: SubjectMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val glowColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_professeur_emblem_1798274505068)
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor, androidx.compose.ui.graphics.Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.20f),
                        radius = size.minDimension * 0.65f
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.20f),
                    radius = size.minDimension * 0.65f
                )
            }
            .padding(horizontal = 18.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(92.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
        ) {
            AsyncImage(
                model = R.drawable.img_professeur_emblem_1798274505068,
                contentDescription = stringResource(R.string.cd_emblem),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
            )
        }

        Spacer(Modifier.height(12.dp))

        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.app_tagline),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.secondary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = stringResource(R.string.app_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 360.dp)
        )

        Spacer(Modifier.height(18.dp))

        Column(
            modifier = Modifier.widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            STARTERS.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { item ->
                        val promptText = stringResource(item.promptRes)
                        StarterCard(
                            title = stringResource(item.titleRes),
                            subtitle = stringResource(item.subtitleRes),
                            icon = item.icon,
                            onClick = { onSelectStarter(promptText, item.mode) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag(item.tag)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StarterCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}
