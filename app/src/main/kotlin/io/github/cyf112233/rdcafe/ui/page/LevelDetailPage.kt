package io.github.cyf112233.rdcafe.ui.page

import android.content.ActivityNotFoundException
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import cafe.rdcafe.core.model.RDLevel
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.LoadError
import io.github.cyf112233.rdcafe.ui.component.CenteredSection
import io.github.cyf112233.rdcafe.ui.component.ErrorState
import io.github.cyf112233.rdcafe.ui.component.LoadingState
import io.github.cyf112233.rdcafe.ui.component.NetworkImage
import io.github.cyf112233.rdcafe.ui.component.StateBox
import io.github.cyf112233.rdcafe.ui.component.approvalLabel
import io.github.cyf112233.rdcafe.ui.component.bpmLabel
import io.github.cyf112233.rdcafe.ui.component.difficultyLabel
import io.github.cyf112233.rdcafe.ui.component.playersLabel
import io.github.cyf112233.rdcafe.ui.component.portImportUri
import io.github.cyf112233.rdcafe.ui.component.tagLabel
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import io.github.cyf112233.rdcafe.ui.viewmodel.LevelDetailUiState
import io.github.cyf112233.rdcafe.ui.viewmodel.LevelDetailViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.SimpleViewModelFactory
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Download
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun LevelDetailPage(
    levelId: String,
    onBack: () -> Unit,
    onSearchTag: (String) -> Unit,
) {
    LevelDetailContent(
        levelId = levelId,
        onBack = onBack,
        embedded = false,
        onSearchTag = onSearchTag,
    )
}

@Composable
fun LevelDetailPane(
    levelId: String,
    onSearchTag: (String) -> Unit,
) {
    LevelDetailContent(
        levelId = levelId,
        onBack = null,
        embedded = true,
        onSearchTag = onSearchTag,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LevelDetailContent(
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
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = MiuixScrollBehavior()
    val uriHandler = LocalUriHandler.current

    val title = when (val current = state) {
        is LevelDetailUiState.Ready -> current.props.rdlevel.song
        else -> stringResource(R.string.level_detail_title)
    }

    Scaffold(
        contentWindowInsets = if (embedded) {
            WindowInsets(0)
        } else {
            WindowInsets.systemBars.union(WindowInsets.displayCutout)
        },
        topBar = {
            SmallTopAppBar(
                title = title,
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(MiuixIcons.Back, contentDescription = stringResource(R.string.cd_back))
                        }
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .overScrollVertical()
                .scrollEndHaptic()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding(),
                bottom = paddingValues.calculateBottomPadding() + 12.dp,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            overscrollEffect = null,
        ) {
            when (val current = state) {
                LevelDetailUiState.Loading -> {
                    item(key = "loading") {
                        StateBox { LoadingState() }
                    }
                }

                is LevelDetailUiState.Error -> {
                    item(key = "error") {
                        StateBox {
                            ErrorState(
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
                }

                is LevelDetailUiState.Ready -> {
                    val level = current.props.rdlevel
                    item(key = "hero") {
                        CenteredSection {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 12.dp),
                            ) {
                                NetworkImage(
                                    url = level.imageUrl.ifBlank { level.thumbUrl },
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                                )
                            }
                        }
                    }
                    item(key = "title_block") {
                        CenteredSection {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                            ) {
                                Text(
                                    text = level.song,
                                    style = MiuixTheme.textStyles.title2,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MiuixTheme.colorScheme.onBackground,
                                )
                                if (level.songAlt.isNotBlank()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = level.songAlt,
                                        style = MiuixTheme.textStyles.body1,
                                        color = MiuixTheme.colorScheme.onBackgroundVariant,
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = buildString {
                                        append(stringResource(R.string.level_credit_artist))
                                        append("：")
                                        append(level.artist)
                                    },
                                    style = MiuixTheme.textStyles.body1,
                                    color = MiuixTheme.colorScheme.onBackgroundVariant,
                                )
                                if (level.authors.isNotEmpty()) {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = buildString {
                                            append(stringResource(R.string.level_credit_authors))
                                            append("：")
                                            append(level.authors.joinToString(", "))
                                        },
                                        style = MiuixTheme.textStyles.body1,
                                        color = MiuixTheme.colorScheme.onBackgroundVariant,
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    MetaPill(text = difficultyLabel(level.difficulty), emphasized = true)
                                    MetaPill(text = bpmLabel(level))
                                    playersLabel(level)?.let { MetaPill(text = it) }
                                }
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                    if (level.tags.isNotEmpty()) {
                        item(key = "tags") {
                            CenteredSection {
                                SmallTitle(stringResource(R.string.level_tags_title))
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .padding(bottom = 12.dp),
                                ) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        level.tags.forEach { tag ->
                                            val label = tagLabel(tag)
                                            MetaPill(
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
                    }
                    if (level.description.isNotBlank()) {
                        item(key = "description") {
                            CenteredSection {
                                SmallTitle(stringResource(R.string.level_description_title))
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .padding(bottom = 12.dp),
                                ) {
                                    Text(
                                        text = level.description,
                                        style = MiuixTheme.textStyles.paragraph,
                                        color = MiuixTheme.colorScheme.onSurface,
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    )
                                }
                            }
                        }
                    }
                    item(key = "info") {
                        CenteredSection {
                            SmallTitle(stringResource(R.string.level_info_title))
                            LevelInfoCard(level)
                        }
                    }
                    item(key = "actions") {
                        CenteredSection {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                            ) {
                                Button(
                                    onClick = {
                                        try {
                                            uriHandler.openUri(portImportUri(level))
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
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        color = MiuixTheme.colorScheme.primary,
                                        contentColor = MiuixTheme.colorScheme.onPrimary,
                                    ),
                                ) {
                                    Icon(
                                        imageVector = MiuixIcons.Download,
                                        contentDescription = null,
                                        tint = MiuixTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.level_import_port))
                                }
                                Spacer(Modifier.height(8.dp))
                                TextButton(
                                    text = stringResource(R.string.level_open_web),
                                    onClick = {
                                        uriHandler.openUri("https://rhythm.cafe/levels/${level.id}/")
                                    },
                                    modifier = Modifier.fillMaxWidth(),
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
    }
}

@Composable
private fun LevelInfoCard(level: RDLevel) {
    val rows = buildList {
        add(stringResource(R.string.level_info_difficulty) to difficultyLabel(level.difficulty))
        add(stringResource(R.string.level_info_bpm) to bpmLabel(level))
        add(stringResource(R.string.level_info_players) to (playersLabel(level) ?: "-"))
        add(stringResource(R.string.level_info_hits) to level.totalHitsApprox.toString())
        add(stringResource(R.string.level_info_submitter) to level.submitter.displayName)
        add(stringResource(R.string.level_info_club) to level.club.name)
        add(stringResource(R.string.level_info_approval) to approvalLabel(level.approvalStatus))
        add(stringResource(R.string.level_info_updated) to formatUpdated(level.lastUpdated))
        add(stringResource(R.string.level_info_id) to level.id)
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
    ) {
        rows.forEachIndexed { index, (title, value) ->
            if (index > 0) {
                HorizontalDivider(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
            }
            BasicComponent(
                title = title,
                endActions = {
                    Text(
                        text = value,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

private fun formatUpdated(value: String): String =
    if (value.length >= 16) value.take(16).replace('T', ' ') else value

