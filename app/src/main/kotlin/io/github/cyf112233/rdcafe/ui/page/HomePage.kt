package io.github.cyf112233.rdcafe.ui.page

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cafe.rdcafe.core.model.RDLevel
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.component.ErrorState
import io.github.cyf112233.rdcafe.ui.component.EmptyState
import io.github.cyf112233.rdcafe.ui.component.LoadingState
import io.github.cyf112233.rdcafe.ui.component.NetworkImage
import io.github.cyf112233.rdcafe.ui.component.StateBox
import io.github.cyf112233.rdcafe.ui.component.bpmLabel
import io.github.cyf112233.rdcafe.ui.component.difficultyLabel
import io.github.cyf112233.rdcafe.ui.component.playersLabel
import io.github.cyf112233.rdcafe.ui.resolve
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import io.github.cyf112233.rdcafe.ui.viewmodel.HomeUiState
import io.github.cyf112233.rdcafe.ui.viewmodel.HomeViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.SimpleViewModelFactory
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun HomeTab(
    onOpenSearch: () -> Unit,
    onOpenLevel: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: HomeViewModel = viewModel(
        factory = remember(container) { SimpleViewModelFactory { HomeViewModel(container.client) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = MiuixScrollBehavior()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            snackbarHostState.showSnackbar(event.resolve(context))
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = stringResource(R.string.home_title),
                largeTitle = stringResource(R.string.home_large_title),
                subtitle = stringResource(R.string.home_subtitle),
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { paddingValues ->
        PullToRefresh(
            isRefreshing = refreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
            topAppBarScrollBehavior = scrollBehavior,
            contentPadding = paddingValues,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .overScrollVertical()
                    .scrollEndHaptic()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(top = paddingValues.calculateTopPadding()),
                horizontalAlignment = Alignment.CenterHorizontally,
                overscrollEffect = null,
            ) {
                when (val current = state) {
                    HomeUiState.Loading -> {
                        item(key = "loading") {
                            StateBox { LoadingState() }
                        }
                    }

                    is HomeUiState.Error -> {
                        item(key = "error") {
                            StateBox {
                                ErrorState(
                                    error = current.error,
                                    onRetry = viewModel::load,
                                    title = stringResource(R.string.home_error_title),
                                )
                            }
                        }
                    }

                    is HomeUiState.Ready -> {
                        val blend = current.blend
                        if (blend == null) {
                            item(key = "empty") {
                                StateBox {
                                    EmptyState(
                                        icon = MiuixIcons.Search,
                                        title = stringResource(R.string.home_empty_title),
                                        description = stringResource(R.string.home_empty_desc),
                                    )
                                }
                            }
                        } else {
                            item(key = "blend_header") {
                                Column(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                                    SmallTitle(stringResource(R.string.home_daily_title))
                                    DailyBlendCard(level = blend, onClick = { onOpenLevel(blend.id) })
                                }
                            }
                        }
                        item(key = "explore_header") {
                            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                                SmallTitle(stringResource(R.string.home_explore_title))
                            }
                        }
                        item(key = "explore_card") {
                            Column(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .padding(bottom = 12.dp),
                                ) {
                                    ArrowPreference(
                                        title = stringResource(R.string.home_search_entry),
                                        summary = stringResource(R.string.home_search_summary),
                                        startAction = { Icon(MiuixIcons.Search, contentDescription = null) },
                                        onClick = onOpenSearch,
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
}

@Composable
private fun DailyBlendCard(
    level: RDLevel,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
        onClick = onClick,
        pressFeedbackType = PressFeedbackType.Tilt,
    ) {
        Column(Modifier.fillMaxWidth()) {
            NetworkImage(
                url = level.imageUrl.ifBlank { level.thumbUrl },
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
            )
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                    text = level.song,
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MetaPill(text = difficultyLabel(level.difficulty), emphasized = true)
                    MetaPill(text = bpmLabel(level))
                    playersLabel(level)?.let { MetaPill(text = it) }
                }
                if (level.description.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = level.description,
                        style = MiuixTheme.textStyles.paragraph,
                        color = colors.onSurfaceSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun MetaPill(
    text: String,
    emphasized: Boolean = false,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
) {
    val colors = MiuixTheme.colorScheme
    val clickable = if (onClick != null) {
        Modifier.clickable(onClickLabel = onClickLabel, onClick = onClick)
    } else {
        Modifier
    }
    val background = if (emphasized) colors.primary else colors.surfaceContainerHigh
    val foreground = when {
        emphasized -> colors.onPrimary
        onClick != null -> colors.primary
        else -> colors.onSurface
    }
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote1,
        color = foreground,
        fontWeight = if (emphasized) FontWeight.Medium else null,
        modifier = Modifier
            .squircleSurface(color = background, cornerRadius = 10.dp)
            .then(clickable)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    )
}
