package io.github.cyf112233.rdcafe.ui.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cafe.rdcafe.core.model.ApprovalStatus
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.component.CenteredSection
import io.github.cyf112233.rdcafe.ui.component.EmptyState
import io.github.cyf112233.rdcafe.ui.component.ErrorState
import io.github.cyf112233.rdcafe.ui.component.InfiniteProgressIndicatorCompat
import io.github.cyf112233.rdcafe.ui.component.LevelCard
import io.github.cyf112233.rdcafe.ui.component.LoadingState
import io.github.cyf112233.rdcafe.ui.component.StateBox
import io.github.cyf112233.rdcafe.ui.resolve
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import io.github.cyf112233.rdcafe.ui.viewmodel.PeerReviewDetailUiState
import io.github.cyf112233.rdcafe.ui.viewmodel.PeerReviewDetailViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.PeerReviewUiState
import io.github.cyf112233.rdcafe.ui.viewmodel.PeerReviewViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.SimpleViewModelFactory
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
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
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun PeerReviewPage(
    onBack: () -> Unit,
    onOpenLevel: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: PeerReviewViewModel = viewModel(
        factory = remember(container) { SimpleViewModelFactory { PeerReviewViewModel(container.client) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scrollBehavior = MiuixScrollBehavior()

    Scaffold(
        topBar = {
            TopAppBar(
                title = stringResource(R.string.peer_review_title),
                largeTitle = stringResource(R.string.peer_review_title),
                subtitle = stringResource(R.string.peer_review_queue_summary),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(MiuixIcons.Back, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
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
                PeerReviewUiState.Loading -> {
                    item(key = "loading") {
                        StateBox { LoadingState() }
                    }
                }

                is PeerReviewUiState.Error -> {
                    item(key = "error") {
                        StateBox {
                            ErrorState(
                                error = current.error,
                                onRetry = viewModel::load,
                                title = stringResource(R.string.peer_review_error),
                            )
                        }
                    }
                }

                is PeerReviewUiState.Ready -> {
                    if (current.levels.isEmpty()) {
                        item(key = "empty") {
                            StateBox {
                                EmptyState(
                                    icon = MiuixIcons.Info,
                                    title = stringResource(R.string.peer_review_empty),
                                )
                            }
                        }
                    } else {
                        items(
                            items = current.levels,
                            key = { it.id },
                        ) { level ->
                            CenteredSection {
                                LevelCard(
                                    level = level,
                                    onClick = { onOpenLevel(level.id) },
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
fun PeerReviewDetailPage(
    levelId: String,
    onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: PeerReviewDetailViewModel = viewModel(
        key = "review_$levelId",
        factory = remember(container, levelId) {
            SimpleViewModelFactory { PeerReviewDetailViewModel(container.client, levelId) }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val submitting by viewModel.submitting.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = MiuixScrollBehavior()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            snackbarHostState.showSnackbar(event.resolve(context))
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
        topBar = {
            SmallTopAppBar(
                title = stringResource(R.string.peer_review_detail_title),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(MiuixIcons.Back, contentDescription = stringResource(R.string.cd_back))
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
                PeerReviewDetailUiState.Loading -> {
                    item(key = "loading") {
                        StateBox { LoadingState() }
                    }
                }

                is PeerReviewDetailUiState.Error -> {
                    item(key = "error") {
                        StateBox {
                            ErrorState(
                                error = current.error,
                                onRetry = viewModel::load,
                                title = stringResource(R.string.peer_review_detail_error),
                            )
                        }
                    }
                }

                is PeerReviewDetailUiState.Ready -> {
                    val props = current.props
                    val level = props.rdlevel
                    val prevNotes = props.prevNotes.orEmpty()
                    val discordId = props.discordId
                    val isFirstLevel = props.isFirstLevel
                    item(key = "summary") {
                        CenteredSection {
                            Spacer(Modifier.size(12.dp))
                            LevelCard(level = level)
                            val firstLevelBadge = if (isFirstLevel) {
                                stringResource(R.string.peer_review_first_level)
                            } else {
                                null
                            }
                            val discordBadge = if (!discordId.isNullOrBlank()) {
                                stringResource(R.string.peer_review_discord_id, discordId)
                            } else {
                                null
                            }
                            val badges = listOfNotNull(firstLevelBadge, discordBadge)
                            if (badges.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .padding(bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    badges.forEach { badge ->
                                        MetaPill(text = badge)
                                    }
                                }
                            }
                        }
                    }
                    if (prevNotes.isNotBlank()) {
                        item(key = "prev_notes") {
                            CenteredSection {
                                SmallTitle(stringResource(R.string.peer_review_prev_notes_title))
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .padding(bottom = 12.dp),
                                    colors = CardDefaults.defaultColors(
                                        color = MiuixTheme.colorScheme.tertiaryContainer,
                                        contentColor = MiuixTheme.colorScheme.onSurface,
                                    ),
                                ) {
                                    Text(
                                        text = prevNotes,
                                        style = MiuixTheme.textStyles.paragraph,
                                        color = MiuixTheme.colorScheme.onSurface,
                                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    )
                                }
                            }
                        }
                    }
                    item(key = "review_form") {
                        var publicComment by rememberSaveable(level.id) {
                            mutableStateOf(level.approvalNotesPublic)
                        }
                        var privateComment by rememberSaveable(level.id) {
                            mutableStateOf(prevNotes)
                        }
                        CenteredSection {
                            SmallTitle(stringResource(R.string.peer_review_notes_title))
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 12.dp),
                            ) {
                                TextField(
                                    value = publicComment,
                                    onValueChange = { publicComment = it },
                                    label = stringResource(R.string.peer_review_public_comment),
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    enabled = !submitting,
                                )
                                HorizontalDivider(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                )
                                TextField(
                                    value = privateComment,
                                    onValueChange = { privateComment = it },
                                    label = stringResource(R.string.peer_review_private_comment),
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    enabled = !submitting,
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.submit(
                                            ApprovalStatus.APPROVED_VALUE,
                                            publicComment,
                                            privateComment,
                                        )
                                    },
                                    enabled = !submitting,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(
                                        color = MiuixTheme.colorScheme.primary,
                                        contentColor = MiuixTheme.colorScheme.onPrimary,
                                    ),
                                ) {
                                    if (submitting) {
                                        InfiniteProgressIndicatorCompat(
                                            size = 20.dp,
                                            color = MiuixTheme.colorScheme.onPrimary,
                                        )
                                        Spacer(Modifier.size(8.dp))
                                        Text(stringResource(R.string.peer_review_submitting))
                                    } else {
                                        Text(
                                            text = stringResource(R.string.peer_review_approve),
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    TextButton(
                                        text = stringResource(R.string.peer_review_reject),
                                        onClick = {
                                            viewModel.submit(-1, publicComment, privateComment)
                                        },
                                        enabled = !submitting,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        text = stringResource(R.string.peer_review_keep_pending),
                                        onClick = {
                                            viewModel.submit(0, publicComment, privateComment)
                                        },
                                        enabled = !submitting,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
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

