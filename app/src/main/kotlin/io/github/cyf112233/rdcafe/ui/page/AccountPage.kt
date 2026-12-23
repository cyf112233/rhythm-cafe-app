package io.github.cyf112233.rdcafe.ui.page

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cafe.rdcafe.core.model.BridgeUser
import cafe.rdcafe.core.model.ClubMembership
import cafe.rdcafe.core.model.ClubRole
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.component.CenteredSection
import io.github.cyf112233.rdcafe.ui.component.ErrorState
import io.github.cyf112233.rdcafe.ui.component.InfiniteProgressIndicatorCompat
import io.github.cyf112233.rdcafe.ui.component.LoadingState
import io.github.cyf112233.rdcafe.ui.component.NetworkImage
import io.github.cyf112233.rdcafe.ui.component.StateBox
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import io.github.cyf112233.rdcafe.ui.viewmodel.AccountUiState
import io.github.cyf112233.rdcafe.ui.viewmodel.AccountViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.GroupsUiState
import io.github.cyf112233.rdcafe.ui.viewmodel.SimpleViewModelFactory
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Community
import top.yukonga.miuix.kmp.icon.extended.Contacts
import top.yukonga.miuix.kmp.icon.extended.Music
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun AccountTab(
    onOpenLogin: () -> Unit,
    onOpenGroup: (String, String) -> Unit,
    onOpenPeerReview: () -> Unit,
    onOpenMyLevels: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: AccountViewModel = viewModel(
        factory = remember(container) { SimpleViewModelFactory { AccountViewModel(container.client) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val scrollBehavior = MiuixScrollBehavior()
    var showLogoutDialog by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = stringResource(R.string.account_title),
                largeTitle = stringResource(R.string.account_large_title),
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
            contentPadding = PaddingValues(top = paddingValues.calculateTopPadding()),
            horizontalAlignment = Alignment.CenterHorizontally,
            overscrollEffect = null,
        ) {
            when (val current = state) {
                AccountUiState.Loading -> {
                    item(key = "loading") {
                        StateBox {
                            LoadingState()
                        }
                    }
                }

                is AccountUiState.Error -> {
                    item(key = "error") {
                        StateBox {
                            ErrorState(
                                error = current.error,
                                onRetry = viewModel::load,
                                title = stringResource(R.string.account_error),
                            )
                        }
                    }
                }

                AccountUiState.Anonymous -> {
                    item(key = "login_card") {
                        CenteredSection {
                            LoginCard(onOpenLogin = onOpenLogin)
                        }
                    }
                }

                is AccountUiState.Authenticated -> {
                    item(key = "profile") {
                        CenteredSection {
                            ProfileCard(user = current.user)
                        }
                    }
                    item(key = "my_levels_header") {
                        CenteredSection {
                            SmallTitle(stringResource(R.string.account_section_content))
                        }
                    }
                    item(key = "my_levels_card") {
                        CenteredSection {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 12.dp),
                            ) {
                                ArrowPreference(
                                    title = stringResource(R.string.account_my_levels_title),
                                    summary = stringResource(R.string.account_my_levels_summary),
                                    startAction = { Icon(MiuixIcons.Music, contentDescription = null) },
                                    onClick = onOpenMyLevels,
                                )
                            }
                        }
                    }
                    item(key = "groups_header") {
                        CenteredSection {
                            SmallTitle(stringResource(R.string.account_groups_title))
                        }
                    }
                    item(key = "groups_content") {
                        CenteredSection {
                            GroupsCard(
                                groups = groups,
                                onRetry = viewModel::retryGroups,
                                onOpenGroup = onOpenGroup,
                            )
                        }
                    }
                    if (current.user.isPeerReviewer || current.user.isSuperuser) {
                        item(key = "manage_header") {
                            CenteredSection {
                                SmallTitle(stringResource(R.string.account_section_manage))
                            }
                        }
                        item(key = "manage_card") {
                            CenteredSection {
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .padding(bottom = 12.dp),
                                ) {
                                    ArrowPreference(
                                        title = stringResource(R.string.account_peer_review_title),
                                        summary = stringResource(R.string.account_peer_review_summary),
                                        startAction = { Icon(MiuixIcons.Tune, contentDescription = null) },
                                        onClick = onOpenPeerReview,
                                    )
                                }
                            }
                        }
                    }
                    item(key = "general_header") {
                        CenteredSection {
                            SmallTitle(stringResource(R.string.account_section_general))
                        }
                    }
                    item(key = "general_card") {
                        CenteredSection {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 12.dp),
                            ) {
                                BasicComponent(
                                    title = stringResource(R.string.account_logout),
                                    titleColor = BasicComponentDefaults.titleColor(
                                        color = MiuixTheme.colorScheme.error,
                                    ),
                                    startAction = {
                                        Icon(
                                            imageVector = MiuixIcons.Close,
                                            contentDescription = null,
                                            tint = MiuixTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = { showLogoutDialog = true },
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

        OverlayDialog(
            show = showLogoutDialog,
            title = stringResource(R.string.account_logout_confirm_title),
            summary = stringResource(R.string.account_logout_confirm_summary),
            onDismissRequest = { showLogoutDialog = false },
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    text = stringResource(R.string.common_cancel),
                    onClick = { showLogoutDialog = false },
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = stringResource(R.string.account_logout_confirm),
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logout()
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
private fun LoginCard(onOpenLogin: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .squircleSurface(color = colors.primary, cornerRadius = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MiuixIcons.Contacts,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.account_login_title),
                style = MiuixTheme.textStyles.title3,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.account_login_desc),
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onOpenLogin,
                colors = ButtonDefaults.buttonColors(
                    color = colors.primary,
                    contentColor = colors.onPrimary,
                ),
            ) {
                Text(stringResource(R.string.account_login_button))
            }
        }
    }
}

@Composable
private fun ProfileCard(user: BridgeUser) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .squircleClip(32.dp)
                    .background(colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                if (!user.avatarURL.isNullOrBlank()) {
                    NetworkImage(
                        url = user.avatarURL,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Text(
                        text = user.displayName?.firstOrNull()?.uppercase() ?: "?",
                        style = MiuixTheme.textStyles.title2,
                        color = colors.onPrimary,
                    )
                }
            }
            Spacer(Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.displayName.orEmpty(),
                    style = MiuixTheme.textStyles.title3,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.account_id, user.id.orEmpty()),
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
                val badges = buildList {
                    if (user.isPeerReviewer) add(stringResource(R.string.account_badge_reviewer))
                    if (user.isSuperuser) add(stringResource(R.string.account_badge_superuser))
                }
                if (badges.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        badges.forEach { badge -> MetaPill(text = badge, emphasized = true) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupsCard(
    groups: GroupsUiState,
    onRetry: () -> Unit,
    onOpenGroup: (String, String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(bottom = 12.dp),
    ) {
        when (groups) {
            GroupsUiState.Loading -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    InfiniteProgressIndicatorCompat()
                    Text(
                        text = stringResource(R.string.account_groups_loading),
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }

            is GroupsUiState.Error -> {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(R.string.account_groups_error),
                        style = MiuixTheme.textStyles.body2,
                        color = colors.error,
                    )
                    TextButton(
                        text = stringResource(R.string.common_retry),
                        onClick = onRetry,
                    )
                }
            }

            is GroupsUiState.Ready -> {
                if (groups.clubs.isEmpty()) {
                    Text(
                        text = stringResource(R.string.account_groups_empty),
                        style = MiuixTheme.textStyles.body2,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                    )
                } else {
                    groups.clubs.forEachIndexed { index, membership ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            )
                        }
                        ClubRow(
                            membership = membership,
                            onClick = { onOpenGroup(membership.club.id, membership.club.name) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClubRow(
    membership: ClubMembership,
    onClick: () -> Unit,
) {
    val roleLabel = when (membership.role) {
        ClubRole.OWNER -> stringResource(R.string.account_role_owner)
        ClubRole.ADMIN -> stringResource(R.string.account_role_admin)
    }
    ArrowPreference(
        title = membership.club.name,
        summary = roleLabel,
        startAction = { Icon(MiuixIcons.Community, contentDescription = null) },
        onClick = onClick,
    )
}
