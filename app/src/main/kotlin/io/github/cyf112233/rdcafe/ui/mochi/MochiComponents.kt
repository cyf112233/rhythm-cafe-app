package io.github.cyf112233.rdcafe.ui.mochi

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.rdcafe.core.model.RDLevel
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.LoadError
import io.github.cyf112233.rdcafe.ui.asString
import io.github.cyf112233.rdcafe.ui.component.NetworkImage
import io.github.cyf112233.rdcafe.ui.component.bpmLabel
import io.github.cyf112233.rdcafe.ui.component.difficultyLabel
import io.github.cyf112233.rdcafe.ui.component.playersLabel
import ui.feice.mochi.basic.MochiActivityIndicator
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.Text
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.theme.MochiTheme

@Composable
fun MochiStateBox(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 64.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, content = content)
    }
}

@Composable
fun MochiLoadingState() {
    MochiStateBox {
        MochiActivityIndicator(size = 28.dp)
    }
}

@Composable
fun MochiErrorState(
    error: LoadError,
    onRetry: () -> Unit,
    title: String,
) {
    MochiStateBox {
        MochiLucideIcon(
            name = "triangle-exclamation-point",
            size = 44.dp,
            tint = MochiTheme.colorScheme.error,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = title,
            style = MochiTheme.textStyles.titleLarge.copy(textAlign = TextAlign.Center),
            color = MochiTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = error.asString(),
            style = MochiTheme.textStyles.footnote.copy(textAlign = TextAlign.Center),
            color = MochiTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        MochiButton(onClick = onRetry, style = MochiButtonStyle.Tonal) {
            Text(stringResource(R.string.common_retry))
        }
    }
}

@Composable
fun MochiMetaPill(
    text: String,
    emphasized: Boolean = false,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
) {
    val colors = MochiTheme.colorScheme
    val background = if (emphasized) colors.primary else colors.surfaceContainerHigh
    val foreground = when {
        emphasized -> colors.onPrimary
        onClick != null -> colors.primary
        else -> colors.onSurface
    }
    val clickable = if (onClick != null) {
        Modifier.clickable(onClickLabel = onClickLabel, onClick = onClick)
    } else {
        Modifier
    }
    Text(
        text = text,
        style = MochiTheme.textStyles.footnote.copy(
            fontWeight = if (emphasized) FontWeight.Medium else null,
        ),
        color = foreground,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .then(clickable)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MochiLevelCard(
    level: RDLevel,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    val colors = MochiTheme.colorScheme
    val container: Color = if (highlighted) colors.tertiaryContainer else colors.surfaceContainer
    val contentColor: Color = if (highlighted) colors.onTertiaryContainer else colors.onSurface
    val secondary: Color = if (highlighted) colors.onTertiaryContainer else colors.onSurfaceVariant
    val clickable = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(container)
            .then(clickable)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            NetworkImage(
                url = level.thumbUrl.ifBlank { level.imageUrl },
                contentDescription = null,
                modifier = Modifier
                    .size(width = 96.dp, height = 60.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = level.song,
                    style = MochiTheme.textStyles.titleMedium,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = buildString {
                        append(level.artist)
                        if (level.authors.isNotEmpty()) {
                            append(" · ")
                            append(level.authors.joinToString(", "))
                        }
                    },
                    style = MochiTheme.textStyles.footnote,
                    color = secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    MochiMetaPill(
                        text = difficultyLabel(level.difficulty),
                        emphasized = true,
                    )
                    MochiMetaPill(text = bpmLabel(level))
                    playersLabel(level)?.let { MochiMetaPill(text = it) }
                }
            }
        }
    }
}

@Composable
fun MochiBackButton(
    onBack: () -> Unit,
    contentDescription: String = stringResource(R.string.cd_back),
) {
    MochiBarIconButton(onClick = onBack) {
        MochiLucideIcon(
            name = "chevron-left",
            size = 22.dp,
            contentDescription = contentDescription,
        )
    }
}
