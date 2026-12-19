package io.github.cyf112233.rdcafe.ui.mochi

import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cafe.rdcafe.core.model.ApprovalStatus
import cafe.rdcafe.core.model.ClubRole
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.asString
import io.github.cyf112233.rdcafe.ui.resolve
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import io.github.cyf112233.rdcafe.ui.viewmodel.GroupMembersViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.LoginUiState
import io.github.cyf112233.rdcafe.ui.viewmodel.LoginViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.PeerReviewDetailUiState
import io.github.cyf112233.rdcafe.ui.viewmodel.PeerReviewDetailViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.PeerReviewUiState
import io.github.cyf112233.rdcafe.ui.viewmodel.PeerReviewViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.SimpleViewModelFactory
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import ui.feice.mochi.basic.MochiActivityIndicator
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiDialog
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import ui.feice.mochi.basic.MochiEmptyState
import ui.feice.mochi.basic.MochiTextField
import ui.feice.mochi.basic.MochiToastHost
import ui.feice.mochi.basic.Text
import ui.feice.mochi.basic.rememberMochiToastState
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.list.mochiListSection
import ui.feice.mochi.navigation.MochiLazyCompactTitleScaffold
import ui.feice.mochi.navigation.MochiLazyLargeTitleScaffold
import ui.feice.mochi.navigation.MochiTitleBar
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

@Composable
fun MochiLoginPage(
    onBack: () -> Unit,
    onLoggedIn: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: LoginViewModel = viewModel(
        factory = remember(container) { SimpleViewModelFactory { LoginViewModel(container.client) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toast = rememberMochiToastState()

    LaunchedEffect(state) {
        if (state is LoginUiState.Success) {
            onLoggedIn()
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            toast.show(event.resolve(context))
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MochiDefaults.groupedBackground()),
        ) {
            MochiTitleBar(
                title = stringResource(R.string.login_title),
                navigationIcon = {
                    MochiBackButton(
                        onBack = onBack,
                        contentDescription = stringResource(R.string.cd_close),
                    )
                },
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .navigationBarsPadding(),
            ) {
                when (val current = state) {
                    LoginUiState.Preparing -> {
                        MochiStateBox(Modifier.align(Alignment.Center)) {
                            MochiActivityIndicator(size = 28.dp)
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = stringResource(R.string.login_preparing),
                                style = MochiTheme.textStyles.body,
                                color = MochiTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    is LoginUiState.Error -> {
                        MochiLoginError(
                            message = if (current.error != null) {
                                stringResource(R.string.login_prepare_failed, current.error.asString())
                            } else {
                                stringResource(R.string.login_complete_failed)
                            },
                            onRetry = viewModel::start,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    is LoginUiState.PageError -> {
                        MochiLoginError(
                            message = stringResource(R.string.login_page_failed, current.message),
                            onRetry = viewModel::start,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }

                    LoginUiState.Success -> {
                        MochiStateBox(Modifier.align(Alignment.Center)) {
                            MochiActivityIndicator(size = 28.dp)
                        }
                    }

                    is LoginUiState.Authorize -> {
                        val url = current.url
                        Column(modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = stringResource(R.string.login_hint),
                                style = MochiTheme.textStyles.footnote,
                                color = MochiTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                            key(url) {
                                AndroidView(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    factory = { viewContext ->
                                        WebView(viewContext).apply {
                                            settings.javaScriptEnabled = true
                                            settings.domStorageEnabled = true
                                            settings.allowFileAccess = false
                                            settings.allowContentAccess = false
                                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                            webViewClient = object : WebViewClient() {
                                                override fun onPageFinished(view: WebView?, pageUrl: String?) {
                                                    val cookies = CookieManager.getInstance()
                                                        .getCookie("https://rhythm.cafe")
                                                    viewModel.onWebPageFinished(pageUrl.orEmpty(), cookies)
                                                }

                                                override fun onReceivedError(
                                                    view: WebView?,
                                                    request: WebResourceRequest?,
                                                    error: WebResourceError?,
                                                ) {
                                                    if (request?.isForMainFrame == true) {
                                                        viewModel.onWebPageError(
                                                            error?.description?.toString().orEmpty(),
                                                        )
                                                    }
                                                }
                                            }
                                            loadUrl(url)
                                        }
                                    },
                                    onRelease = { webView ->
                                        webView.stopLoading()
                                        webView.destroy()
                                    },
                                )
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
private fun MochiLoginError(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MochiStateBox(modifier) {
        MochiLucideIcon(
            name = "circle-alert",
            size = 44.dp,
            tint = MochiTheme.colorScheme.error,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = message,
            style = MochiTheme.textStyles.body.copy(textAlign = TextAlign.Center),
            color = MochiTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        MochiButton(
            onClick = onRetry,
            style = MochiButtonStyle.Filled,
        ) {
            Text(stringResource(R.string.login_retry))
        }
    }
}

@Composable
fun MochiGroupMembersPage(
    clubId: String,
    clubName: String,
    onBack: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: GroupMembersViewModel = viewModel(
        key = "group_$clubId",
        factory = remember(container, clubId) {
            SimpleViewModelFactory { GroupMembersViewModel(container.client, clubId) }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val inviteCode by viewModel.inviteCode.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val toast = rememberMochiToastState()
    val scope = rememberCoroutineScope()
    var showInviteRoleDialog by remember { mutableStateOf(false) }
    val copiedText = stringResource(R.string.group_invite_copied)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            toast.show(event.resolve(context))
        }
    }

    val title = state.clubName.ifBlank {
        clubName.ifBlank { stringResource(R.string.group_title) }
    }

    Box(Modifier.fillMaxSize()) {
        MochiLazyCompactTitleScaffold(
            title = title,
            navigationIcon = { MochiBackButton(onBack = onBack) },
            contentSpacing = 16.dp,
        ) {
            when {
                state.loading -> {
                    item(key = "loading") { MochiLoadingState() }
                }

                state.error != null -> {
                    item(key = "error") {
                        MochiErrorState(
                            error = state.error!!,
                            onRetry = viewModel::load,
                            title = stringResource(R.string.group_error),
                        )
                    }
                }

                else -> {
                    item(key = "members") {
                        MochiListSection(
                            header = stringResource(R.string.group_members_title),
                        ) {
                            if (state.members.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.group_members_empty),
                                    style = MochiTheme.textStyles.body,
                                    color = MochiTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                )
                            } else {
                                state.members.forEachIndexed { index, entry ->
                                    val role = when (entry.membership.role) {
                                        ClubRole.OWNER -> stringResource(R.string.group_role_owner)
                                        ClubRole.ADMIN -> stringResource(R.string.group_role_admin)
                                    }
                                    MochiListRow(
                                        title = entry.membership.user.displayName,
                                        subtitle = role,
                                        leading = { MochiLucideIcon("user-round", size = 22.dp) },
                                    )
                                }
                            }
                        }
                    }
                    if (state.canAdd) {
                        mochiListSection(key = "invite") {
                            row(key = "invite") {
                                MochiListRow(
                                    title = stringResource(R.string.group_invite_entry),
                                    subtitle = stringResource(R.string.group_invite_entry_summary),
                                    leading = { MochiLucideIcon("user-plus", size = 22.dp) },
                                    chevron = true,
                                    onClick = { showInviteRoleDialog = true },
                                )
                            }
                        }
                    }
                }
            }
        }

        MochiDialog(
            visible = showInviteRoleDialog,
            onDismissRequest = { showInviteRoleDialog = false },
            title = stringResource(R.string.group_invite_dialog_title),
            message = stringResource(R.string.group_invite_dialog_summary),
            actions = persistentListOf(
                MochiDialogAction(
                    label = stringResource(R.string.group_invite_as_admin),
                    role = MochiDialogActionRole.Primary,
                    onClick = {
                        showInviteRoleDialog = false
                        viewModel.createInvite(ClubRole.ADMIN)
                    },
                ),
                MochiDialogAction(
                    label = stringResource(R.string.group_invite_as_owner),
                    role = MochiDialogActionRole.Default,
                    onClick = {
                        showInviteRoleDialog = false
                        viewModel.createInvite(ClubRole.OWNER)
                    },
                ),
                MochiDialogAction(
                    label = stringResource(R.string.common_cancel),
                    role = MochiDialogActionRole.Cancel,
                    onClick = { showInviteRoleDialog = false },
                ),
            ),
        )

        val code = inviteCode
        MochiDialog(
            visible = code != null,
            onDismissRequest = viewModel::clearInvite,
            title = stringResource(R.string.group_invite_created_title),
            message = stringResource(R.string.group_invite_created_summary),
            actions = persistentListOf(
                MochiDialogAction(
                    label = stringResource(R.string.group_invite_done),
                    role = MochiDialogActionRole.Cancel,
                    onClick = viewModel::clearInvite,
                ),
            ),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MochiTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = code.orEmpty(),
                        style = MochiTheme.textStyles.body,
                        color = MochiTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.height(12.dp))
                MochiButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(code.orEmpty()))
                        scope.launch { toast.show(copiedText) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    style = MochiButtonStyle.Tonal,
                ) {
                    Text(stringResource(R.string.group_invite_copy))
                }
            }
        }
        MochiToastHost(toast)
    }
}

@Composable
fun MochiPeerReviewPage(
    onBack: () -> Unit,
    onOpenLevel: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: PeerReviewViewModel = viewModel(
        factory = remember(container) { SimpleViewModelFactory { PeerReviewViewModel(container.client) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    MochiLazyLargeTitleScaffold(
        title = stringResource(R.string.peer_review_title),
        subtitle = stringResource(R.string.peer_review_queue_summary),
        navigationIcon = { MochiBackButton(onBack = onBack) },
        contentSpacing = 12.dp,
    ) {
        when (val current = state) {
            PeerReviewUiState.Loading -> {
                item(key = "loading") { MochiLoadingState() }
            }

            is PeerReviewUiState.Error -> {
                item(key = "error") {
                    MochiErrorState(
                        error = current.error,
                        onRetry = viewModel::load,
                        title = stringResource(R.string.peer_review_error),
                    )
                }
            }

            is PeerReviewUiState.Ready -> {
                if (current.levels.isEmpty()) {
                    item(key = "empty") {
                        MochiStateBox {
                            MochiEmptyState(
                                title = stringResource(R.string.peer_review_empty),
                                icon = { MochiLucideIcon("info", size = 32.dp) },
                            )
                        }
                    }
                } else {
                    items(
                        items = current.levels,
                        key = { it.id },
                    ) { level ->
                        MochiLevelCard(
                            level = level,
                            onClick = { onOpenLevel(level.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MochiPeerReviewDetailPage(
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
    val toast = rememberMochiToastState()
    var publicComment by rememberSaveable(levelId) { mutableStateOf("") }
    var privateComment by rememberSaveable(levelId) { mutableStateOf("") }
    var initializedFor by rememberSaveable(levelId) { mutableStateOf<String?>(null) }

    val readyState = state as? PeerReviewDetailUiState.Ready
    LaunchedEffect(readyState?.props?.rdlevel?.id) {
        val ready = readyState ?: return@LaunchedEffect
        val level = ready.props.rdlevel
        if (initializedFor != level.id) {
            publicComment = level.approvalNotesPublic
            privateComment = ready.props.prevNotes.orEmpty()
            initializedFor = level.id
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            toast.show(event.resolve(context))
        }
    }

    Box(Modifier.fillMaxSize()) {
        MochiLazyCompactTitleScaffold(
            title = stringResource(R.string.peer_review_detail_title),
            navigationIcon = { MochiBackButton(onBack = onBack) },
            contentSpacing = 16.dp,
        ) {
            when (val current = state) {
                PeerReviewDetailUiState.Loading -> {
                    item(key = "loading") { MochiLoadingState() }
                }

                is PeerReviewDetailUiState.Error -> {
                    item(key = "error") {
                        MochiErrorState(
                            error = current.error,
                            onRetry = viewModel::load,
                            title = stringResource(R.string.peer_review_detail_error),
                        )
                    }
                }

                is PeerReviewDetailUiState.Ready -> {
                    val props = current.props
                    val level = props.rdlevel
                    val prevNotes = props.prevNotes.orEmpty()
                    val discordId = props.discordId
                    val isFirstLevel = props.isFirstLevel
                    item(key = "summary") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            MochiLevelCard(level = level)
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
                                Spacer(Modifier.height(8.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    badges.forEach { badge ->
                                        MochiMetaPill(text = badge)
                                    }
                                }
                            }
                        }
                    }
                    if (prevNotes.isNotBlank()) {
                        item(key = "prev_notes") {
                            MochiListSection(
                                header = stringResource(R.string.peer_review_prev_notes_title),
                            ) {
                                Text(
                                    text = prevNotes,
                                    style = MochiTheme.textStyles.body,
                                    color = MochiTheme.colorScheme.onSurface,
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                )
                            }
                        }
                    }
                    item(key = "review_form") {
                        MochiListSection(
                            header = stringResource(R.string.peer_review_notes_title),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                MochiTextField(
                                    value = publicComment,
                                    onValueChange = { publicComment = it },
                                    placeholder = stringResource(R.string.peer_review_public_comment),
                                    enabled = !submitting,
                                    singleLine = false,
                                    clearButton = false,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                MochiTextField(
                                    value = privateComment,
                                    onValueChange = { privateComment = it },
                                    placeholder = stringResource(R.string.peer_review_private_comment),
                                    enabled = !submitting,
                                    singleLine = false,
                                    clearButton = false,
                                    modifier = Modifier.fillMaxWidth(),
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
                                    viewModel.submit(
                                        ApprovalStatus.APPROVED_VALUE,
                                        publicComment,
                                        privateComment,
                                    )
                                },
                                enabled = !submitting,
                                modifier = Modifier.fillMaxWidth(),
                                style = MochiButtonStyle.Filled,
                            ) {
                                if (submitting) {
                                    MochiActivityIndicator(
                                        size = 20.dp,
                                        color = MochiTheme.colorScheme.onPrimary,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.peer_review_submitting))
                                } else {
                                    Text(stringResource(R.string.peer_review_approve))
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                MochiButton(
                                    onClick = {
                                        viewModel.submit(-1, publicComment, privateComment)
                                    },
                                    enabled = !submitting,
                                    modifier = Modifier.weight(1f),
                                    style = MochiButtonStyle.Tonal,
                                ) {
                                    Text(stringResource(R.string.peer_review_reject))
                                }
                                MochiButton(
                                    onClick = {
                                        viewModel.submit(0, publicComment, privateComment)
                                    },
                                    enabled = !submitting,
                                    modifier = Modifier.weight(1f),
                                    style = MochiButtonStyle.Tonal,
                                ) {
                                    Text(stringResource(R.string.peer_review_keep_pending))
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
