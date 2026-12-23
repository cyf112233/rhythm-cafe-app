package io.github.cyf112233.rdcafe.ui.mochi

import android.content.ActivityNotFoundException
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cafe.rdcafe.core.model.ApprovalStatus
import cafe.rdcafe.core.model.RDLevel
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.component.NetworkImage
import io.github.cyf112233.rdcafe.ui.component.approvalLabel
import io.github.cyf112233.rdcafe.ui.component.bpmLabel
import io.github.cyf112233.rdcafe.ui.component.difficultyLabel
import io.github.cyf112233.rdcafe.ui.component.playersLabel
import io.github.cyf112233.rdcafe.ui.component.portEditorUri
import io.github.cyf112233.rdcafe.ui.hitTypeToggles
import io.github.cyf112233.rdcafe.ui.resolve
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import io.github.cyf112233.rdcafe.ui.viewmodel.LevelEditForm
import io.github.cyf112233.rdcafe.ui.viewmodel.LevelEditViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.MyLevelsViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.SimpleViewModelFactory
import kotlinx.collections.immutable.persistentListOf
import ui.feice.mochi.basic.MochiActivityIndicator
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiDialog
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import ui.feice.mochi.basic.MochiEmptyState
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.basic.MochiTextField
import ui.feice.mochi.basic.MochiToastHost
import ui.feice.mochi.basic.Text
import ui.feice.mochi.basic.rememberMochiToastState
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.navigation.MochiLazyCompactTitleScaffold
import ui.feice.mochi.theme.MochiTheme

@Composable
fun MochiMyLevelsPage(
    onBack: () -> Unit,
    onOpenLevel: (String) -> Unit,
    onEditLevel: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: MyLevelsViewModel = viewModel(
        factory = remember(container) {
            SimpleViewModelFactory {
                MyLevelsViewModel(container.client, container.myLevelsRefresh.version)
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val toast = rememberMochiToastState()
    val listState = rememberLazyListState()
    var pendingDelete by remember { mutableStateOf<RDLevel?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            toast.show(event.resolve(context))
        }
    }

    val shouldLoadMore by remember(listState) {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 3
        }
    }
    LaunchedEffect(shouldLoadMore, state.hasMore, state.loadingMore, state.loading) {
        if (shouldLoadMore && state.hasMore && !state.loadingMore && !state.loading) {
            viewModel.loadMore()
        }
    }

    Box(Modifier.fillMaxSize()) {
        MochiLazyCompactTitleScaffold(
            title = stringResource(R.string.my_levels_title),
            listState = listState,
            navigationIcon = { MochiBackButton(onBack = onBack) },
            actions = {
                MochiBarIconButton(onClick = viewModel::load) {
                    MochiLucideIcon(
                        name = "refresh-cw",
                        size = 20.dp,
                        contentDescription = stringResource(R.string.cd_refresh),
                    )
                }
            },
            contentSpacing = 12.dp,
        ) {
            when {
                state.loading && state.levels.isEmpty() -> {
                    item(key = "loading") { MochiLoadingState() }
                }

                state.error != null && state.levels.isEmpty() -> {
                    item(key = "error") {
                        val error = state.error
                        if (error != null) {
                            MochiErrorState(
                                error = error,
                                onRetry = viewModel::load,
                                title = stringResource(R.string.my_levels_error),
                            )
                        }
                    }
                }

                state.levels.isEmpty() -> {
                    item(key = "empty") {
                        MochiStateBox {
                            MochiEmptyState(
                                title = stringResource(R.string.my_levels_empty_title),
                                message = stringResource(R.string.my_levels_empty_desc),
                                icon = { MochiLucideIcon("list-music", size = 32.dp) },
                            )
                        }
                    }
                }

                else -> {
                    item(key = "hint") {
                        Text(
                            text = stringResource(R.string.my_levels_hint),
                            style = MochiTheme.textStyles.footnote,
                            color = MochiTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                        )
                    }
                    items(state.levels, key = { it.id }) { level ->
                        MochiMyLevelCard(
                            level = level,
                            deleting = state.deletingId == level.id,
                            onClick = { onOpenLevel(level.id) },
                            onEdit = { onEditLevel(level.id) },
                            onDelete = { pendingDelete = level },
                            onOpenInEditor = {
                                try {
                                    uriHandler.openUri(portEditorUri(level))
                                } catch (_: ActivityNotFoundException) {
                                    toast.show(context.getString(R.string.level_import_unavailable))
                                } catch (_: IllegalArgumentException) {
                                    toast.show(context.getString(R.string.level_import_unavailable))
                                }
                            },
                        )
                    }
                    if (state.hasMore) {
                        item(key = "load_more") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (state.loadingMore) {
                                    MochiActivityIndicator(size = 24.dp)
                                } else {
                                    MochiButton(
                                        onClick = viewModel::loadMore,
                                        style = MochiButtonStyle.Tonal,
                                    ) {
                                        Text(stringResource(R.string.my_levels_load_more))
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "no_more") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.my_levels_no_more),
                                    style = MochiTheme.textStyles.footnote,
                                    color = MochiTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        val deleting = pendingDelete
        MochiDialog(
            visible = deleting != null,
            onDismissRequest = { pendingDelete = null },
            title = stringResource(R.string.my_levels_delete_title),
            message = deleting?.let {
                stringResource(R.string.my_levels_delete_summary, it.song)
            }.orEmpty(),
            actions = persistentListOf(
                MochiDialogAction(
                    label = stringResource(R.string.my_levels_delete_confirm),
                    role = MochiDialogActionRole.Primary,
                    onClick = {
                        val level = pendingDelete
                        pendingDelete = null
                        if (level != null) {
                            viewModel.deleteLevel(level.id)
                        }
                    },
                ),
                MochiDialogAction(
                    label = stringResource(R.string.common_cancel),
                    role = MochiDialogActionRole.Cancel,
                    onClick = { pendingDelete = null },
                ),
            ),
        )

        MochiToastHost(toast)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MochiMyLevelCard(
    level: RDLevel,
    deleting: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenInEditor: () -> Unit,
) {
    val colors = MochiTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(colors.surfaceContainer),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClick)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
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
                        style = MochiTheme.textStyles.titleMedium.copy(
                            fontWeight = FontWeight.Medium,
                        ),
                        color = colors.onSurface,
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
                        color = colors.onSurfaceVariant,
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
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MochiMetaPill(
                            text = approvalLabel(level.approvalStatus),
                            emphasized = level.approvalStatus == ApprovalStatus.APPROVED,
                        )
                        if (level.isHidden) {
                            MochiMetaPill(text = stringResource(R.string.my_levels_status_hidden))
                        }
                        if (level.isPrivate) {
                            MochiMetaPill(text = stringResource(R.string.my_levels_status_private))
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MochiButton(
                    onClick = onOpenInEditor,
                    enabled = !deleting,
                    modifier = Modifier.fillMaxWidth(),
                    style = MochiButtonStyle.Tonal,
                ) {
                    Text(stringResource(R.string.level_open_in_editor))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MochiButton(
                        onClick = onEdit,
                        enabled = !deleting,
                        modifier = Modifier.weight(1f),
                        style = MochiButtonStyle.Tonal,
                    ) {
                        Text(stringResource(R.string.my_levels_edit))
                    }
                    MochiButton(
                        onClick = onDelete,
                        enabled = !deleting,
                        modifier = Modifier.weight(1f),
                        style = MochiButtonStyle.Tonal,
                    ) {
                        Text(
                            if (deleting) {
                                stringResource(R.string.my_levels_deleting)
                            } else {
                                stringResource(R.string.my_levels_delete)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MochiLevelEditPage(
    levelId: String,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: LevelEditViewModel = viewModel(
        key = levelId,
        factory = remember(container, levelId) {
            SimpleViewModelFactory {
                LevelEditViewModel(container.client, levelId, container.myLevelsRefresh)
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toast = rememberMochiToastState()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            toast.show(event.resolve(context))
        }
    }
    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    Box(Modifier.fillMaxSize()) {
        MochiLazyCompactTitleScaffold(
            title = stringResource(R.string.level_edit_title),
            navigationIcon = { MochiBackButton(onBack = onBack) },
            actions = {
                MochiBarIconButton(
                    onClick = viewModel::save,
                    enabled = !state.saving && state.form != null,
                ) {
                    if (state.saving) {
                        MochiActivityIndicator(size = 20.dp)
                    } else {
                        MochiLucideIcon(
                            name = "check",
                            size = 22.dp,
                            contentDescription = stringResource(R.string.level_edit_save),
                        )
                    }
                }
            },
            contentSpacing = 16.dp,
        ) {
            val form = state.form
            when {
                state.loading && form == null -> {
                    item(key = "loading") { MochiLoadingState() }
                }

                state.error != null && form == null -> {
                    item(key = "error") {
                        val error = state.error
                        if (error != null) {
                            MochiErrorState(
                                error = error,
                                onRetry = viewModel::load,
                                title = stringResource(R.string.level_edit_error),
                            )
                        }
                    }
                }

                form != null -> {
                    if (state.validationErrors.isNotEmpty() || !state.serverError.isNullOrBlank()) {
                        item(key = "errors") {
                            MochiLevelEditErrors(
                                validationErrors = state.validationErrors,
                                serverError = state.serverError,
                            )
                        }
                    }
                    item(key = "basic") {
                        MochiLevelEditBasicSection(
                            form = form,
                            saving = state.saving,
                            onUpdate = viewModel::updateForm,
                        )
                    }
                    item(key = "meta") {
                        MochiLevelEditMetaSection(
                            form = form,
                            saving = state.saving,
                            onUpdate = viewModel::updateForm,
                        )
                    }
                    item(key = "hits") {
                        MochiLevelEditHitsSection(
                            form = form,
                            saving = state.saving,
                            onUpdate = viewModel::updateForm,
                        )
                    }
                    item(key = "save") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        ) {
                            MochiButton(
                                onClick = viewModel::save,
                                enabled = !state.saving,
                                modifier = Modifier.fillMaxWidth(),
                                style = MochiButtonStyle.Filled,
                            ) {
                                if (state.saving) {
                                    MochiActivityIndicator(
                                        size = 20.dp,
                                        color = MochiTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.level_edit_saving))
                                } else {
                                    Text(stringResource(R.string.level_edit_save))
                                }
                            }
                        }
                    }
                }
            }
        }
        MochiToastHost(toast)
    }
}

@Composable
private fun MochiLevelEditErrors(
    validationErrors: List<Int>,
    serverError: String?,
) {
    val colors = MochiTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.tertiaryContainer)
            .padding(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            validationErrors.forEach { resId ->
                Text(
                    text = stringResource(resId),
                    style = MochiTheme.textStyles.footnote,
                    color = colors.onTertiaryContainer,
                )
            }
            if (!serverError.isNullOrBlank()) {
                Text(
                    text = serverError,
                    style = MochiTheme.textStyles.footnote,
                    color = colors.error,
                )
            }
        }
    }
}

@Composable
private fun MochiLevelEditBasicSection(
    form: LevelEditForm,
    saving: Boolean,
    onUpdate: ((LevelEditForm) -> LevelEditForm) -> Unit,
) {
    MochiListSection(header = stringResource(R.string.level_edit_section_basic)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MochiEditField(
                value = form.song,
                onValueChange = { value -> onUpdate { it.copy(song = value) } },
                label = stringResource(R.string.level_edit_song),
                enabled = !saving,
            )
            MochiEditField(
                value = form.songAlt,
                onValueChange = { value -> onUpdate { it.copy(songAlt = value) } },
                label = stringResource(R.string.level_edit_song_alt),
                enabled = !saving,
            )
            MochiEditField(
                value = form.artist,
                onValueChange = { value -> onUpdate { it.copy(artist = value) } },
                label = stringResource(R.string.level_edit_artist),
                enabled = !saving,
            )
            MochiEditField(
                value = form.artistTokens,
                onValueChange = { value -> onUpdate { it.copy(artistTokens = value) } },
                label = stringResource(R.string.level_edit_artist_tokens),
                enabled = !saving,
            )
            MochiEditHint(stringResource(R.string.level_edit_artist_tokens_hint))
            MochiEditField(
                value = form.authors,
                onValueChange = { value -> onUpdate { it.copy(authors = value) } },
                label = stringResource(R.string.level_edit_authors),
                enabled = !saving,
            )
            MochiEditHint(stringResource(R.string.level_edit_authors_hint))
            MochiEditField(
                value = form.description,
                onValueChange = { value -> onUpdate { it.copy(description = value) } },
                label = stringResource(R.string.level_edit_description),
                enabled = !saving,
                singleLine = false,
            )
            MochiEditField(
                value = form.tags,
                onValueChange = { value -> onUpdate { it.copy(tags = value) } },
                label = stringResource(R.string.level_edit_tags),
                enabled = !saving,
            )
            MochiEditHint(stringResource(R.string.level_edit_tags_hint))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MochiLevelEditMetaSection(
    form: LevelEditForm,
    saving: Boolean,
    onUpdate: ((LevelEditForm) -> LevelEditForm) -> Unit,
) {
    MochiListSection(header = stringResource(R.string.level_edit_section_meta)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.level_edit_difficulty),
                style = MochiTheme.textStyles.footnote,
                color = MochiTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (difficulty in 0..3) {
                    MochiMetaPill(
                        text = difficultyLabel(difficulty),
                        emphasized = form.difficulty == difficulty,
                        onClick = {
                            onUpdate { it.copy(difficulty = difficulty) }
                        },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MochiEditField(
                    value = form.minBpm,
                    onValueChange = { value -> onUpdate { it.copy(minBpm = value) } },
                    label = stringResource(R.string.level_edit_min_bpm),
                    enabled = !saving,
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
                MochiEditField(
                    value = form.maxBpm,
                    onValueChange = { value -> onUpdate { it.copy(maxBpm = value) } },
                    label = stringResource(R.string.level_edit_max_bpm),
                    enabled = !saving,
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MochiEditField(
                    value = form.hue,
                    onValueChange = { value -> onUpdate { it.copy(hue = value) } },
                    label = stringResource(R.string.level_edit_hue),
                    enabled = !saving,
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                )
                MochiEditField(
                    value = form.totalHitsApprox,
                    onValueChange = { value -> onUpdate { it.copy(totalHitsApprox = value) } },
                    label = stringResource(R.string.level_edit_total_hits),
                    enabled = !saving,
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        MochiListRow(
            title = stringResource(R.string.level_edit_single_player),
            trailing = {
                MochiSwitch(
                    checked = form.singlePlayer,
                    onCheckedChange = { value -> onUpdate { it.copy(singlePlayer = value) } },
                    enabled = !saving,
                )
            },
        )
        MochiListRow(
            title = stringResource(R.string.level_edit_two_player),
            trailing = {
                MochiSwitch(
                    checked = form.twoPlayer,
                    onCheckedChange = { value -> onUpdate { it.copy(twoPlayer = value) } },
                    enabled = !saving,
                )
            },
        )
        MochiListRow(
            title = stringResource(R.string.level_edit_private),
            trailing = {
                MochiSwitch(
                    checked = form.isPrivate,
                    onCheckedChange = { value -> onUpdate { it.copy(isPrivate = value) } },
                    enabled = !saving,
                )
            },
        )
    }
}

@Composable
private fun MochiLevelEditHitsSection(
    form: LevelEditForm,
    saving: Boolean,
    onUpdate: ((LevelEditForm) -> LevelEditForm) -> Unit,
) {
    MochiListSection(header = stringResource(R.string.level_edit_section_hits)) {
        hitTypeToggles.forEach { toggle ->
            MochiListRow(
                title = stringResource(toggle.labelRes),
                trailing = {
                    MochiSwitch(
                        checked = toggle.get(form),
                        onCheckedChange = { value -> onUpdate { toggle.set(it, value) } },
                        enabled = !saving,
                    )
                },
            )
        }
    }
}

@Composable
private fun MochiEditField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = MochiTheme.textStyles.footnote,
            color = MochiTheme.colorScheme.onSurfaceVariant,
        )
        MochiTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = label,
            enabled = enabled,
            singleLine = singleLine,
            clearButton = false,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MochiEditHint(text: String) {
    Text(
        text = text,
        style = MochiTheme.textStyles.footnote,
        color = MochiTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    )
}
