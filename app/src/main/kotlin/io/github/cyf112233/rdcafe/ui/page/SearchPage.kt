package io.github.cyf112233.rdcafe.ui.page

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.LoadError
import io.github.cyf112233.rdcafe.ui.component.EmptyState
import io.github.cyf112233.rdcafe.ui.component.ErrorState
import io.github.cyf112233.rdcafe.ui.component.InfiniteProgressIndicatorCompat
import io.github.cyf112233.rdcafe.ui.component.LevelCard
import io.github.cyf112233.rdcafe.ui.component.LoadingState
import io.github.cyf112233.rdcafe.ui.component.StateBox
import io.github.cyf112233.rdcafe.ui.component.animateScrollToTop
import io.github.cyf112233.rdcafe.ui.component.difficultyLabel
import io.github.cyf112233.rdcafe.ui.component.tagLabel
import io.github.cyf112233.rdcafe.ui.toLoadError
import io.github.cyf112233.rdcafe.ui.viewmodel.SearchViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.ExpandLess
import top.yukonga.miuix.kmp.icon.extended.Filter
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun SearchTab(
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
                SearchListPane(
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
                    SearchPlaceholderPane()
                } else {
                    LevelDetailPane(
                        levelId = selected,
                        onSearchTag = viewModel::searchByTag,
                    )
                }
            }
        }
    } else {
        SearchListPane(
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
private fun SearchPlaceholderPane() {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = MiuixIcons.Search,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = colors.onBackgroundVariant,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.search_select_level),
                style = MiuixTheme.textStyles.body1,
                color = colors.onBackgroundVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.search_select_level_desc),
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onBackgroundVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SearchListPane(
    viewModel: SearchViewModel,
    state: cafe.rdcafe.core.state.SearchState,
    selectedLevelId: String?,
    isWide: Boolean,
    onSelect: (String) -> Unit,
    onOpenLevel: (String) -> Unit,
) {
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    val latestState by rememberUpdatedState(state)
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val showBackToTop by remember {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            first > 1 || (first == 1 && listState.firstVisibleItemScrollOffset > 160)
        }
    }

    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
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

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            SmallTopAppBar(
                title = stringResource(R.string.search_title),
                actions = {
                    IconButton(
                        onClick = {
                            draftDifficulties = activeDifficulties
                            draftTags = activeTags
                            showFilterSheet = true
                        },
                    ) {
                        Icon(
                            imageVector = MiuixIcons.Filter,
                            contentDescription = stringResource(R.string.search_filter_title),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            if (showBackToTop) {
                FloatingActionButton(
                    onClick = {
                        scope.launch { listState.animateScrollToTop() }
                    },
                ) {
                    Icon(
                        imageVector = MiuixIcons.ExpandLess,
                        contentDescription = stringResource(R.string.cd_back_to_top),
                        tint = MiuixTheme.colorScheme.onPrimary,
                    )
                }
            }
        },
    ) { paddingValues ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .overScrollVertical()
                .scrollEndHaptic()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding(),
                bottom = 80.dp,
            ),
            overscrollEffect = null,
        ) {
            item(key = "search_field") {
                TextField(
                    value = state.query,
                    onValueChange = viewModel::updateQuery,
                    label = stringResource(R.string.search_hint),
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                            viewModel.search()
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(top = 4.dp, bottom = 12.dp),
                    trailingIcon = if (state.query.isNotEmpty()) {
                        {
                            IconButton(onClick = {
                                viewModel.updateQuery("")
                                viewModel.search()
                            }) {
                                Icon(
                                    imageVector = MiuixIcons.Close,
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.search_active_filters, activeSummary),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = stringResource(R.string.common_clear),
                            onClick = viewModel::clearFilterSelection,
                        )
                    }
                }
            }

            when {
                state.items.isEmpty() && state.isLoading -> {
                    item(key = "loading") {
                        StateBox { LoadingState() }
                    }
                }

                state.items.isEmpty() && state.error != null -> {
                    val error = state.errorCause?.toLoadError()
                        ?: LoadError.Other(state.error.orEmpty())
                    item(key = "error") {
                        StateBox {
                            ErrorState(
                                error = error,
                                onRetry = viewModel::refresh,
                                title = stringResource(R.string.level_load_failed),
                            )
                        }
                    }
                }

                state.items.isEmpty() && !state.isLoading -> {
                    item(key = "empty") {
                        StateBox {
                            val query = state.query.trim()
                            val title = if (query.isNotEmpty()) {
                                stringResource(R.string.search_empty_query, query)
                            } else {
                                stringResource(R.string.search_empty_title)
                            }
                            EmptyState(
                                icon = MiuixIcons.Search,
                                title = title,
                                description = stringResource(R.string.search_empty_desc),
                                actionText = stringResource(R.string.search_clear_filters),
                                onAction = viewModel::clearFilters,
                            )
                        }
                    }
                }

                else -> {
                    items(
                        items = state.items,
                        key = { it.id },
                    ) { level ->
                        LevelCard(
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
                                InfiniteProgressIndicatorCompat()
                            }
                        }
                    }
                    if (state.error != null && !state.isLoadingMore) {
                        item(key = "load_more_error") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.search_load_more_failed),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.error,
                                )
                                TextButton(
                                    text = stringResource(R.string.common_retry),
                                    onClick = viewModel::loadMore,
                                )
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
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                                )
                            }
                        }
                    }
                }
            }
            item(key = "bottom_spacer") {
                Spacer(Modifier.size(12.dp))
            }
        }

        OverlayBottomSheet(
            show = showFilterSheet,
            title = stringResource(R.string.search_filter_title),
            onDismissRequest = { showFilterSheet = false },
        ) {
            FilterSheetContent(
                selectedDifficulties = draftDifficulties,
                selectedTags = draftTags,
                candidateTags = tagCandidates,
                onToggleDifficulty = { difficulty ->
                    draftDifficulties = if (difficulty in draftDifficulties) {
                        draftDifficulties - difficulty
                    } else {
                        draftDifficulties + difficulty
                    }
                },
                onToggleTag = { tag ->
                    draftTags = if (tag in draftTags) draftTags - tag else draftTags + tag
                },
                onReset = {
                    draftDifficulties = emptySet()
                    draftTags = emptyList()
                },
                onApply = {
                    viewModel.applyFilters(draftDifficulties, draftTags)
                    showFilterSheet = false
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSheetContent(
    selectedDifficulties: Set<Int>,
    selectedTags: List<String>,
    candidateTags: List<String>,
    onToggleDifficulty: (Int) -> Unit,
    onToggleTag: (String) -> Unit,
    onReset: () -> Unit,
    onApply: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 16.dp),
    ) {
        FilterSectionTitle(stringResource(R.string.search_filter_difficulty))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (difficulty in 0..3) {
                FilterChip(
                    text = difficultyLabel(difficulty),
                    selected = difficulty in selectedDifficulties,
                    onClick = { onToggleDifficulty(difficulty) },
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        FilterSectionTitle(stringResource(R.string.search_filter_tags))
        if (candidateTags.isEmpty()) {
            Text(
                text = stringResource(R.string.search_filter_no_tags),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(vertical = 4.dp),
            )
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                candidateTags.forEach { tag ->
                    val label = tagLabel(tag)
                    FilterChip(
                        text = label,
                        selected = tag in selectedTags,
                        onClick = { onToggleTag(tag) },
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = stringResource(R.string.search_filter_reset),
                onClick = onReset,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = onApply,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    color = MiuixTheme.colorScheme.primary,
                    contentColor = MiuixTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(stringResource(R.string.search_filter_apply), fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun FilterSectionTitle(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.headline1,
        fontWeight = FontWeight.Medium,
        color = MiuixTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
    )
}

@Composable
private fun FilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote1,
        color = if (selected) colors.onPrimary else colors.onSurface,
        fontWeight = if (selected) FontWeight.Medium else null,
        modifier = Modifier
            .squircleSurface(
                color = if (selected) colors.primary else colors.surfaceContainerHigh,
                cornerRadius = 10.dp,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}
