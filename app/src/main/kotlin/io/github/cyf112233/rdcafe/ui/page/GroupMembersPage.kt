package io.github.cyf112233.rdcafe.ui.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cafe.rdcafe.core.model.ClubRole
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.component.ErrorState
import io.github.cyf112233.rdcafe.ui.component.LoadingState
import io.github.cyf112233.rdcafe.ui.component.StateBox
import io.github.cyf112233.rdcafe.ui.resolve
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import io.github.cyf112233.rdcafe.ui.viewmodel.GroupMembersViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.SimpleViewModelFactory
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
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
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.Contacts
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun GroupMembersPage(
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
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = MiuixScrollBehavior()
    var showInviteRoleDialog by remember { mutableStateOf(false) }
    val copiedText = stringResource(R.string.group_invite_copied)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            snackbarHostState.showSnackbar(event.resolve(context))
        }
    }

    val title = state.clubName.ifBlank { clubName.ifBlank { stringResource(R.string.group_title) } }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = title,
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
            contentPadding = PaddingValues(top = paddingValues.calculateTopPadding()),
            overscrollEffect = null,
        ) {
            when {
                state.loading -> {
                    item(key = "loading") {
                        StateBox { LoadingState() }
                    }
                }

                state.error != null -> {
                    item(key = "error") {
                        StateBox {
                            ErrorState(
                                error = state.error!!,
                                onRetry = viewModel::load,
                                title = stringResource(R.string.group_error),
                            )
                        }
                    }
                }

                else -> {
                    item { Spacer(Modifier.size(12.dp)) }
                    item { SmallTitle(stringResource(R.string.group_members_title)) }
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .padding(bottom = 12.dp),
                        ) {
                            if (state.members.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.group_members_empty),
                                    style = MiuixTheme.textStyles.body2,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                )
                            } else {
                                state.members.forEachIndexed { index, entry ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                        )
                                    }
                                    val role = when (entry.membership.role) {
                                        ClubRole.OWNER -> stringResource(R.string.group_role_owner)
                                        ClubRole.ADMIN -> stringResource(R.string.group_role_admin)
                                    }
                                    BasicComponent(
                                        title = entry.membership.user.displayName,
                                        summary = role,
                                        startAction = { Icon(MiuixIcons.Contacts, contentDescription = null) },
                                    )
                                }
                            }
                        }
                    }
                    if (state.canAdd) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 12.dp),
                            ) {
                                ArrowPreference(
                                    title = stringResource(R.string.group_invite_entry),
                                    summary = stringResource(R.string.group_invite_entry_summary),
                                    startAction = { Icon(MiuixIcons.Add, contentDescription = null) },
                                    onClick = { showInviteRoleDialog = true },
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.size(12.dp)) }
                }
            }
        }

        OverlayDialog(
            show = showInviteRoleDialog,
            title = stringResource(R.string.group_invite_dialog_title),
            summary = stringResource(R.string.group_invite_dialog_summary),
            onDismissRequest = { showInviteRoleDialog = false },
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                TextButton(
                    text = stringResource(R.string.group_invite_as_admin),
                    onClick = {
                        showInviteRoleDialog = false
                        viewModel.createInvite(ClubRole.ADMIN)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    text = stringResource(R.string.group_invite_as_owner),
                    onClick = {
                        showInviteRoleDialog = false
                        viewModel.createInvite(ClubRole.OWNER)
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                TextButton(
                    text = stringResource(R.string.common_cancel),
                    onClick = { showInviteRoleDialog = false },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        OverlayDialog(
            show = inviteCode != null,
            title = stringResource(R.string.group_invite_created_title),
            summary = stringResource(R.string.group_invite_created_summary),
            onDismissRequest = viewModel::clearInvite,
        ) {
            val code = inviteCode.orEmpty()
            Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .squircleSurface(
                            color = MiuixTheme.colorScheme.surfaceContainerHigh,
                            cornerRadius = 12.dp,
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = code,
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TextButton(
                        text = stringResource(R.string.group_invite_copy),
                        onClick = {
                            clipboard.setText(AnnotatedString(code))
                            scope.launch { snackbarHostState.showSnackbar(copiedText) }
                        },
                        modifier = Modifier.weight(1f),
                        colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary(),
                    )
                    TextButton(
                        text = stringResource(R.string.group_invite_done),
                        onClick = viewModel::clearInvite,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
