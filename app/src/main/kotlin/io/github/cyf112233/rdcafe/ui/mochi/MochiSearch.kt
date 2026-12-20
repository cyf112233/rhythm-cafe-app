package io.github.cyf112233.rdcafe.ui.mochi

import android.content.ActivityNotFoundException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.LoadError
import io.github.cyf112233.rdcafe.ui.component.animateScrollToTop
import io.github.cyf112233.rdcafe.ui.component.bpmLabel
import io.github.cyf112233.rdcafe.ui.component.difficultyLabel
import io.github.cyf112233.rdcafe.ui.component.playersLabel
import io.github.cyf112233.rdcafe.ui.component.portImportUri
import io.github.cyf112233.rdcafe.ui.component.tagLabel
import io.github.cyf112233.rdcafe.ui.page.isWideLayout
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import io.github.cyf112233.rdcafe.ui.toLoadError
import io.github.cyf112233.rdcafe.ui.viewmodel.LevelDetailUiState
import io.github.cyf112233.rdcafe.ui.viewmodel.LevelDetailViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.SearchViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.SimpleViewModelFactory
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import ui.feice.mochi.basic.MochiActivityIndicator
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiChip
import ui.feice.mochi.basic.MochiChipGroup
import ui.feice.mochi.basic.MochiEmptyState
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.MochiSheet
import ui.feice.mochi.basic.MochiSheetContent
import ui.feice.mochi.basic.MochiSheetHeader
import ui.feice.mochi.basic.MochiTextField
import ui.feice.mochi.basic.MochiTextFieldDefaults
import ui.feice.mochi.basic.MochiToastHost
import ui.feice.mochi.basic.Text
import ui.feice.mochi.basic.rememberMochiSheetState
import ui.feice.mochi.basic.rememberMochiToastState
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.navigation.MochiLazyCompactTitleScaffold
import ui.feice.mochi.navigation.MochiTabScaffoldDefaults
import ui.feice.mochi.theme.MochiTheme

@Composable
fun MochiSearchTab(
    viewModel: SearchViewModel,
    onOpenLevel: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isWide = isWideLayout()
    var selectedLevelId by rememberSaveable { mutableStateOf<String?>(null) }

    if (isWide) {
        LaunchedEffect(state.items, selectedLevelId) {
            if (selectedLevelId == null || state.items.none { it.id == selectedLevelId }) {
                selectedLevelId = state.items.firstOrNull()?.id
            }
        }
        Row(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.width(380.dp).fillMaxHeight()) {
                MochiSearchListPane(
                    viewModel = viewModel,
                    state = state,
                    selectedLevelId = selectedLevelId,
                    isWide = true,
                    onSelect = { selectedLevelId = it },
                    onOpenLevel = onOpenLevel,
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clipToBounds(),
            ) {
                val selected = selectedLevelId
                if (selected == null) {
                    MochiSearchPlaceholderPane()
                } else {
                    MochiLevelDetailPane(
                        levelId = selected,
                        onSearchTag = viewModel::searchByTag,
                    )
                }
            }
        }
    } else {
        MochiSearchListPane(
            viewModel = viewModel,
            state = state,
            selectedLevelId = null,
            isWide = false,
            onSelect = {},
            onOpenLevel = onOpenLevel,
        )
    }
}

@Composable
private fun MochiSearchPlaceholderPane() {
    val colors = MochiTheme.colorScheme
    MochiStateBox {
        MochiLucideIcon(
            name = "search",
            size = 48.dp,
            tint = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.search_select_level),
            style = MochiTheme.textStyles.body.copy(textAlign = TextAlign.Center),
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.search_select_level_desc),
            style = MochiTheme.textStyles.footnote.copy(textAlign = TextAlign.Center),
            color = colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun MochiSearchListPane(
    viewModel: SearchViewModel,
    state: cafe.rdcafe.core.state.SearchState,
    selectedLevelId: String?,
    isWide: Boolean,
    onSelect: (String) -> Unit,
    onOpenLevel: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    val latestState by rememberUpdatedState(state)
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberMochiSheetState()
    val showBackToTop by remember {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            first > 1 || (first == 1 && listState.firstVisibleItemScrollOffset > 160)
        }
    }

    var draftDifficulties by remember { mutableStateOf(emptySet<Int>()) }
    var draftTags by remember { mutableStateOf(emptyList<String>()) }

    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            lastVisible >= 0 && lastVisible >= info.totalItemsCount - 3
        }
            .distinctUntilChanged()
            .collect { nearEnd ->
                val current = latestState
                if (nearEnd && current.hasMore && !current.isLoading && !current.isLoadingMore) {
                    viewModel.loadMore()
                }
            }
    }

    val activeTags = state.filters.tagsAll
    val activeDifficulties = state.filters.difficulty
    val hasActiveFilters = activeTags.isNotEmpty() || activeDifficulties.isNotEmpty()
    val activeDifficultyLabels = activeDifficulties.sorted().map { difficultyLabel(it) }
    val activeSummary = buildList {
        if (activeDifficultyLabels.isNotEmpty()) {
            add(
                stringResource(R.string.search_filter_difficulty) +
                    "：" + activeDifficultyLabels.joinToString("、"),
            )
        }
        if (activeTags.isNotEmpty()) {
            val activeTagLabels = buildList {
                for (tag in activeTags) add(tagLabel(tag))
            }
            add(stringResource(R.string.search_filter_tags) + "：" + activeTagLabels.joinToString("、"))
        }
    }.joinToString(" · ")
    val facetTags = state.facetDistribution?.tags.orEmpty().map { it.value }.filter { it.isNotBlank() }
    val tagCandidates = (facetTags + activeTags + draftTags).distinct()

    Box(Modifier.fillMaxSize()) {
        MochiLazyCompactTitleScaffold(
            title = stringResource(R.string.search_title),
            listState = listState,
            actions = {
                MochiBarIconButton(
                    onClick = {
                        draftDifficulties = activeDifficulties
                        draftTags = activeTags
                        sheetState.show()
                    },
                ) {
                    MochiLucideIcon(
                        name = "funnel",
                        size = 22.dp,
                        contentDescription = stringResource(R.string.search_filter_title),
                    )
                }
            },
            contentSpacing = 12.dp,
        ) {
            item(key = "search_field") {
                MochiTextField(
                    value = state.query,
                    onValueChange = viewModel::updateQuery,
                    placeholder = stringResource(R.string.search_hint),
                    clearButton = false,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                            viewModel.search()
                        },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    trailing = if (state.query.isNotEmpty()) {
                        {
                            MochiIconButton(
                                onClick = {
                                    viewModel.updateQuery("")
                                    viewModel.search()
                                },
                                style = MochiButtonStyle.Tonal,
                                size = MochiTextFieldDefaults.TrailingButtonSize,
                            ) {
                                MochiLucideIcon(
                                    name = "x",
                                    size = 16.dp,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                )
                            }
                        }
                    } else {
                        null
                    },
                )
            }
            if (hasActiveFilters) {
                item(key = "active_filters") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.search_active_filters, activeSummary),
                            style = MochiTheme.textStyles.footnote,
                            color = MochiTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        MochiButton(
                            onClick = viewModel::clearFilterSelection,
                            style = MochiButtonStyle.Text,
                        ) {
                            Text(stringResource(R.string.common_clear))
                        }
                    }
                }
            }

            when {
                state.items.isEmpty() && state.isLoading -> {
                    item(key = "loading") {
                        MochiLoadingState()
                    }
                }

                state.items.isEmpty() && state.error != null -> {
                    val error = state.errorCause?.toLoadError()
                        ?: LoadError.Other(state.error.orEmpty())
                    item(key = "error") {
                        MochiErrorState(
                            error = error,
                            onRetry = viewModel::refresh,
                            title = stringResource(R.string.level_load_failed),
                        )
                    }
                }

                state.items.isEmpty() && !state.isLoading -> {
                    item(key = "empty") {
                        val query = state.query.trim()
                        val title = if (query.isNotEmpty()) {
                            stringResource(R.string.search_empty_query, query)
                        } else {
                            stringResource(R.string.search_empty_title)
                        }
                        MochiStateBox {
                            MochiEmptyState(
                                title = title,
                                message = stringResource(R.string.search_empty_desc),
                                icon = { MochiLucideIcon("search", size = 32.dp) },
                                action = {
                                    MochiButton(
                                        onClick = viewModel::clearFilters,
                                        style = MochiButtonStyle.Tonal,
                                    ) {
                                        Text(stringResource(R.string.search_clear_filters))
                                    }
                                },
                            )
                        }
                    }
                }

                else -> {
                    items(
                        items = state.items,
                        key = { it.id },
                    ) { level ->
                        MochiLevelCard(
                            level = level,
                            onClick = {
                                if (isWide) onSelect(level.id) else onOpenLevel(level.id)
                            },
                            highlighted = isWide && level.id == selectedLevelId,
                        )
                    }
                    if (state.isLoadingMore) {
                        item(key = "loading_more") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                MochiActivityIndicator(size = 24.dp)
                            }
                        }
                    }
                    if (state.error != null && !state.isLoadingMore) {
                        item(key = "load_more_error") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.search_load_more_failed),
                                    style = MochiTheme.textStyles.footnote,
                                    color = MochiTheme.colorScheme.error,
                                )
                                MochiButton(
                                    onClick = viewModel::loadMore,
                                    style = MochiButtonStyle.Text,
                                ) {
                                    Text(stringResource(R.string.common_retry))
                                }
                            }
                        }
                    }
                    if (!state.hasMore && state.items.isNotEmpty()) {
                        item(key = "no_more") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.search_no_more),
                                    style = MochiTheme.textStyles.footnote,
                                    color = MochiTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showBackToTop) {
            FloatingActionButton(
                onClick = {
                    scope.launch { listState.animateScrollToTop() }
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp)
                    .padding(bottom = MochiTabScaffoldDefaults.contentBottomPadding()),
                containerColor = MochiTheme.colorScheme.primary,
            ) {
                MochiLucideIcon(
                    name = "arrow-up",
                    size = 24.dp,
                    tint = MochiTheme.colorScheme.onPrimary,
                    contentDescription = stringResource(R.string.cd_back_to_top),
                )
            }
        }

        MochiSheet(
            state = sheetState,
            onDismiss = { sheetState.hide() },
        ) {
            MochiSheetHeader(
                title = stringResource(R.string.search_filter_title),
                navigationIcon = {
                    MochiBarIconButton(onClick = { sheetState.hide() }) {
                        MochiLucideIcon(
                            name = "x",
                            size = 20.dp,
                            contentDescription = stringResource(R.string.cd_close),
                        )
                    }
                },
            )
            MochiSheetContent(
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.search_filter_difficulty),
                    style = MochiTheme.textStyles.subhead,
                    color = MochiTheme.colorScheme.onSurfaceVariant,
                )
                MochiChipGroup(
                    wrap = true,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    for (difficulty in 0..3) {
                        MochiChip(
                            label = difficultyLabel(difficulty),
                            selected = difficulty in draftDifficulties,
                            onClick = {
                                draftDifficulties = if (difficulty in draftDifficulties) {
                                    draftDifficulties - difficulty
                                } else {
                                    draftDifficulties + difficulty
                                }
                            },
                            showCheck = true,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.search_filter_tags),
                    style = MochiTheme.textStyles.subhead,
                    color = MochiTheme.colorScheme.onSurfaceVariant,
                )
                if (tagCandidates.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_filter_no_tags),
                        style = MochiTheme.textStyles.footnote,
                        color = MochiTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    MochiChipGroup(
                        wrap = true,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        tagCandidates.forEach { tag ->
                            MochiChip(
                                label = tagLabel(tag),
                                selected = tag in draftTags,
                                onClick = {
                                    draftTags = if (tag in draftTags) {
                                        draftTags - tag
                                    } else {
                                        draftTags + tag
                                    }
                                },
                                showCheck = true,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MochiButton(
                        onClick = {
                            draftDifficulties = emptySet()
                            draftTags = emptyList()
                        },
                        modifier = Modifier.weight(1f),
                        style = MochiButtonStyle.Tonal,
                    ) {
                        Text(stringResource(R.string.search_filter_reset))
                    }
                    MochiButton(
                        onClick = {
                            viewModel.applyFilters(draftDifficulties, draftTags)
                            sheetState.hide()
                        },
                        modifier = Modifier.weight(1f),
                        style = MochiButtonStyle.Filled,
                    ) {
                        Text(stringResource(R.string.search_filter_apply))
                    }
                }
            }
        }
    }
}

@Composable
fun MochiLevelDetailPage(
    levelId: String,
    onBack: () -> Unit,
    onSearchTag: (String) -> Unit,
) {
    MochiLevelDetailContent(
        levelId = levelId,
        onBack = onBack,
        embedded = false,
        onSearchTag = onSearchTag,
    )
}

@Composable
fun MochiLevelDetailPane(
    levelId: String,
    onSearchTag: (String) -> Unit,
) {
    MochiLevelDetailContent(
        levelId = levelId,
        onBack = null,
        embedded = true,
        onSearchTag = onSearchTag,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MochiLevelDetailContent(
    levelId: String,
    onBack: (() -> Unit)?,
    embedded: Boolean,
    onSearchTag: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: LevelDetailViewModel = viewModel(
        key = "level_$levelId",
        factory = remember(container, levelId) {
            SimpleViewModelFactory {
                LevelDetailViewModel(container.client, levelId)
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toast = rememberMochiToastState()
    val uriHandler = LocalUriHandler.current

    val title = when (val current = state) {
        is LevelDetailUiState.Ready -> current.props.rdlevel.song
        else -> stringResource(R.string.level_detail_title)
    }

    Box(Modifier.fillMaxSize()) {
        MochiLazyCompactTitleScaffold(
            title = title,
            navigationIcon = if (onBack != null) {
                { MochiBackButton(onBack = onBack) }
            } else {
                null
            },
            actions = {
                MochiBarIconButton(onClick = viewModel::load) {
                    MochiLucideIcon(
                        name = "refresh-cw",
                        size = 20.dp,
                        contentDescription = stringResource(R.string.cd_refresh),
                    )
                }
            },
            contentSpacing = 16.dp,
        ) {
            when (val current = state) {
                LevelDetailUiState.Loading -> {
                    item(key = "loading") { MochiLoadingState() }
                }

                is LevelDetailUiState.Error -> {
                    item(key = "error") {
                        MochiErrorState(
                            error = current.error,
                            onRetry = viewModel::load,
                            title = if (current.error == LoadError.NotFound) {
                                stringResource(R.string.level_not_found)
                            } else {
                                stringResource(R.string.level_load_failed)
                            },
                        )
                    }
                }

                is LevelDetailUiState.Ready -> {
                    val level = current.props.rdlevel
                    item(key = "hero") {
                        MochiListCard {
                            Box(
                                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                            ) {
                                io.github.cyf112233.rdcafe.ui.component.NetworkImage(
                                    url = level.imageUrl.ifBlank { level.thumbUrl },
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                    item(key = "title_block") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = level.song,
                                style = MochiTheme.textStyles.titleLarge,
                                color = MochiTheme.colorScheme.onSurface,
                            )
                            if (level.songAlt.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = level.songAlt,
                                    style = MochiTheme.textStyles.body,
                                    color = MochiTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = buildString {
                                    append(stringResource(R.string.level_credit_artist))
                                    append("：")
                                    append(level.artist)
                                },
                                style = MochiTheme.textStyles.body,
                                color = MochiTheme.colorScheme.onSurfaceVariant,
                            )
                            if (level.authors.isNotEmpty()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = buildString {
                                        append(stringResource(R.string.level_credit_authors))
                                        append("：")
                                        append(level.authors.joinToString(", "))
                                    },
                                    style = MochiTheme.textStyles.body,
                                    color = MochiTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                    if (level.tags.isNotEmpty()) {
                        item(key = "tags") {
                            MochiListSection(
                                header = stringResource(R.string.level_tags_title),
                            ) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    level.tags.forEach { tag ->
                                        val label = tagLabel(tag)
                                        MochiMetaPill(
                                            text = label,
                                            onClick = { onSearchTag(tag) },
                                            onClickLabel = stringResource(
                                                R.string.level_tag_search_action,
                                                label,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (level.description.isNotBlank()) {
                        item(key = "description") {
                            MochiListSection(
                                header = stringResource(R.string.level_description_title),
                            ) {
                                Text(
                                    text = level.description,
                                    style = MochiTheme.textStyles.body,
                                    color = MochiTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                )
                            }
                        }
                    }
                    item(key = "info") {
                        MochiListSection(
                            header = stringResource(R.string.level_info_title),
                        ) {
                            val infoRows = listOf(
                                stringResource(R.string.level_info_difficulty) to difficultyLabel(level.difficulty),
                                stringResource(R.string.level_info_bpm) to bpmLabel(level),
                                stringResource(R.string.level_info_players) to (playersLabel(level) ?: "-"),
                                stringResource(R.string.level_info_hits) to level.totalHitsApprox.toString(),
                                stringResource(R.string.level_info_submitter) to level.submitter.displayName,
                                stringResource(R.string.level_info_club) to level.club.name,
                                stringResource(R.string.level_info_approval) to io.github.cyf112233.rdcafe.ui.component.approvalLabel(level.approvalStatus),
                                stringResource(R.string.level_info_updated) to formatUpdated(level.lastUpdated),
                                stringResource(R.string.level_info_id) to level.id,
                            )
                            infoRows.forEachIndexed { index, (infoTitle, value) ->
                                MochiListRow(
                                    title = infoTitle,
                                    value = value,
                                )
                            }
                        }
                    }
                    item(key = "actions") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MochiButton(
                                onClick = {
                                    try {
                                        uriHandler.openUri(portImportUri(level))
                                    } catch (_: ActivityNotFoundException) {
                                        toast.show(context.getString(R.string.level_import_unavailable))
                                    } catch (_: IllegalArgumentException) {
                                        toast.show(context.getString(R.string.level_import_unavailable))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                style = MochiButtonStyle.Filled,
                            ) {
                                MochiLucideIcon(
                                    name = "download",
                                    size = 20.dp,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.level_import_port))
                            }
                            MochiButton(
                                onClick = {
                                    uriHandler.openUri("https://rhythm.cafe/levels/${level.id}/")
                                },
                                modifier = Modifier.fillMaxWidth(),
                                style = MochiButtonStyle.Text,
                            ) {
                                Text(stringResource(R.string.level_open_web))
                            }
                        }
                    }
                }
            }
        }
        MochiToastHost(toast)
    }
}

private fun formatUpdated(value: String): String =
    if (value.length >= 16) value.take(16).replace('T', ' ') else value
