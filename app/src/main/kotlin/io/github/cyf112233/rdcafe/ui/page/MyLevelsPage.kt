package io.github.cyf112233.rdcafe.ui.page

import android.content.ActivityNotFoundException
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cafe.rdcafe.core.model.ApprovalStatus
import cafe.rdcafe.core.model.RDLevel
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.asString
import io.github.cyf112233.rdcafe.ui.component.InfiniteProgressIndicatorCompat
import io.github.cyf112233.rdcafe.ui.component.NetworkImage
import io.github.cyf112233.rdcafe.ui.component.approvalLabel
import io.github.cyf112233.rdcafe.ui.component.bpmLabel
import io.github.cyf112233.rdcafe.ui.component.difficultyLabel
import io.github.cyf112233.rdcafe.ui.component.playersLabel
import io.github.cyf112233.rdcafe.ui.component.portEditorUri
import io.github.cyf112233.rdcafe.ui.resolve
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import io.github.cyf112233.rdcafe.ui.viewmodel.MyLevelsViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.SimpleViewModelFactory
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Music
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun MyLevelsPage(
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
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = MiuixScrollBehavior()
    val listState = rememberLazyListState()
    var pendingDelete by remember { mutableStateOf<RDLevel?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            scope.launch { snackbarHostState.showSnackbar(event.resolve(context)) }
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

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = stringResource(R.string.my_levels_title),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(MiuixIcons.Back, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::load) {
                        Icon(MiuixIcons.Refresh, contentDescription = stringResource(R.string.cd_refresh))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            when {
                state.loading && state.levels.isEmpty() -> {
                    CenteredState {
                        InfiniteProgressIndicatorCompat(size = 28.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.my_levels_loading),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onBackgroundVariant,
                        )
                    }
                }

                state.error != null && state.levels.isEmpty() -> {
                    CenteredState {
                        val error = state.error
                        Text(
                            text = stringResource(R.string.my_levels_error),
                            style = MiuixTheme.textStyles.headline1,
                            color = MiuixTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = error?.asString().orEmpty(),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onBackgroundVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        TextButton(
                            text = stringResource(R.string.common_retry),
                            onClick = viewModel::load,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                }

                state.levels.isEmpty() -> {
                    CenteredState {
                        Icon(
                            imageVector = MiuixIcons.Music,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = MiuixTheme.colorScheme.onBackgroundVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.my_levels_empty_title),
                            style = MiuixTheme.textStyles.body1,
                            color = MiuixTheme.colorScheme.onBackgroundVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.my_levels_empty_desc),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onBackgroundVariant,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .overScrollVertical()
                            .nestedScroll(scrollBehavior.nestedScrollConnection)
                            .scrollEndHaptic(),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
                        overscrollEffect = null,
                    ) {
                        item(key = "hint") {
                            Text(
                                text = stringResource(R.string.my_levels_hint),
                                style = MiuixTheme.textStyles.footnote1,
                                color = MiuixTheme.colorScheme.onBackgroundVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 8.dp),
                            )
                        }
                        items(state.levels, key = { it.id }) { level ->
                            MyLevelCard(
                                level = level,
                                deleting = state.deletingId == level.id,
                                onClick = { onOpenLevel(level.id) },
                                onEdit = { onEditLevel(level.id) },
                                onDelete = { pendingDelete = level },
                                onOpenInEditor = {
                                    try {
                                        uriHandler.openUri(portEditorUri(level))
                                    } catch (_: ActivityNotFoundException) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                context.getString(R.string.level_import_unavailable),
                                            )
                                        }
                                    } catch (_: IllegalArgumentException) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                context.getString(R.string.level_import_unavailable),
                                            )
                                        }
                                    }
                                },
                            )
                        }
                        if (state.hasMore) {
                            item(key = "load_more") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (state.loadingMore) {
                                        InfiniteProgressIndicatorCompat(size = 24.dp)
                                    } else {
                                        TextButton(
                                            text = stringResource(R.string.my_levels_load_more),
                                            onClick = viewModel::loadMore,
                                        )
                                    }
                                }
                            }
                        } else {
                            item(key = "no_more") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(R.string.my_levels_no_more),
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onBackgroundVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val deleting = pendingDelete
    OverlayDialog(
        show = deleting != null,
        title = stringResource(R.string.my_levels_delete_title),
        summary = deleting?.let {
            stringResource(R.string.my_levels_delete_summary, it.song)
        }.orEmpty(),
        onDismissRequest = { pendingDelete = null },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = stringResource(R.string.common_cancel),
                onClick = { pendingDelete = null },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = stringResource(R.string.my_levels_delete_confirm),
                onClick = {
                    deleting?.let { level ->
                        pendingDelete = null
                        viewModel.deleteLevel(level.id)
                    }
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColors(color = MiuixTheme.colorScheme.error),
            )
        }
    }
}

@Composable
private fun CenteredState(content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MyLevelCard(
    level: RDLevel,
    deleting: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onOpenInEditor: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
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
                        .squircleClip(12.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = level.song,
                        style = MiuixTheme.textStyles.headline1,
                        fontWeight = FontWeight.Medium,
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
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = difficultyLabel(level.difficulty),
                            style = MiuixTheme.textStyles.footnote1,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                        )
                        Text(
                            text = bpmLabel(level),
                            style = MiuixTheme.textStyles.footnote1,
                            color = colors.onSurfaceVariantSummary,
                        )
                        playersLabel(level)?.let { players ->
                            Text(
                                text = players,
                                style = MiuixTheme.textStyles.footnote1,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        MetaPill(
                            text = approvalLabel(level.approvalStatus),
                            emphasized = level.approvalStatus == ApprovalStatus.APPROVED,
                        )
                        if (level.isHidden) {
                            MetaPill(text = stringResource(R.string.my_levels_status_hidden))
                        }
                        if (level.isPrivate) {
                            MetaPill(text = stringResource(R.string.my_levels_status_private))
                        }
                    }
                }
            }
            HorizontalDivider(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            )
            TextButton(
                text = stringResource(R.string.level_open_in_editor),
                onClick = onOpenInEditor,
                enabled = !deleting,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    text = stringResource(R.string.my_levels_edit),
                    onClick = onEdit,
                    enabled = !deleting,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                TextButton(
                    text = if (deleting) {
                        stringResource(R.string.my_levels_deleting)
                    } else {
                        stringResource(R.string.my_levels_delete)
                    },
                    onClick = onDelete,
                    enabled = !deleting,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColors(color = colors.error),
                )
            }
        }
    }
}
