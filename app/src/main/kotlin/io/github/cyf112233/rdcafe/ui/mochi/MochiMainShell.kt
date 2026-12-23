package io.github.cyf112233.rdcafe.ui.mochi

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cafe.rdcafe.core.model.BridgeUser
import cafe.rdcafe.core.model.ClubMembership
import cafe.rdcafe.core.model.ClubRole
import cafe.rdcafe.core.model.RDLevel
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.data.AppAppearance
import io.github.cyf112233.rdcafe.data.DesignScheme
import io.github.cyf112233.rdcafe.ui.navigation.LocalNavigator
import io.github.cyf112233.rdcafe.ui.navigation.Route
import io.github.cyf112233.rdcafe.ui.component.NetworkImage
import io.github.cyf112233.rdcafe.ui.component.bpmLabel
import io.github.cyf112233.rdcafe.ui.component.difficultyLabel
import io.github.cyf112233.rdcafe.ui.component.playersLabel
import io.github.cyf112233.rdcafe.ui.resolve
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import io.github.cyf112233.rdcafe.ui.viewmodel.AccountUiState
import io.github.cyf112233.rdcafe.ui.viewmodel.AccountViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.GroupsUiState
import io.github.cyf112233.rdcafe.ui.viewmodel.HomeUiState
import io.github.cyf112233.rdcafe.ui.viewmodel.HomeViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.SearchViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.SimpleViewModelFactory
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.first
import ui.feice.mochi.basic.MochiActivityIndicator
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import ui.feice.mochi.basic.MochiEmptyState
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.basic.MochiTabItem
import ui.feice.mochi.basic.MochiToastHost
import ui.feice.mochi.basic.MochiDialog
import ui.feice.mochi.basic.Text
import ui.feice.mochi.basic.rememberMochiToastState
import ui.feice.mochi.icons.MochiLucideIcon
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListPickerRow
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.list.mochiListSection
import ui.feice.mochi.navigation.MochiLazyCompactTitleScaffold
import ui.feice.mochi.navigation.MochiLazyLargeTitleScaffold
import ui.feice.mochi.navigation.MochiTabScaffold
import ui.feice.mochi.navigation.rememberMochiTabScaffoldState
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme

@Composable
fun MochiMainShell() {
    val container = LocalAppContainer.current
    val navigator = LocalNavigator.current
    val searchViewModel: SearchViewModel = viewModel(
        factory = remember(container) { SimpleViewModelFactory { SearchViewModel(container.client) } },
    )
    val pendingTag by container.searchRequests.tag.collectAsStateWithLifecycle()
    val tabs = persistentListOf(
        MochiTabItem(
            label = stringResource(R.string.tab_home),
            icon = { tint -> MochiLucideIcon("house", tint = tint, size = 24.dp) },
        ),
        MochiTabItem(
            label = stringResource(R.string.tab_search),
            icon = { tint -> MochiLucideIcon("search", tint = tint, size = 24.dp) },
        ),
        MochiTabItem(
            label = stringResource(R.string.tab_account),
            icon = { tint -> MochiLucideIcon("circle-user-round", tint = tint, size = 24.dp) },
        ),
        MochiTabItem(
            label = stringResource(R.string.settings_title),
            icon = { tint -> MochiLucideIcon("settings", tint = tint, size = 24.dp) },
        ),
    )
    val state = rememberMochiTabScaffoldState()
    val isMainTop = navigator.current() == Route.Main
    BackHandler(enabled = state.selectedIndex != 0 && isMainTop) {
        state.select(0)
    }
    LaunchedEffect(pendingTag) {
        val tag = pendingTag ?: return@LaunchedEffect
        searchViewModel.searchByTag(tag)
        state.select(1)
        container.searchRequests.consume()
    }
    MochiTabScaffold(
        items = tabs,
        state = state,
        background = MochiDefaults.groupedBackground(),
    ) { page ->
        when (page) {
            0 -> MochiHomeTab(
                onOpenSearch = { state.select(1) },
                onOpenLevel = { id -> navigator.push(Route.LevelDetail(id)) },
            )

            1 -> MochiSearchTab(
                viewModel = searchViewModel,
                onOpenLevel = { id -> navigator.push(Route.LevelDetail(id)) },
            )

            2 -> MochiAccountTab(
                onOpenLogin = { navigator.push(Route.Login) },
                onOpenGroup = { clubId, clubName ->
                    navigator.push(Route.GroupMembers(clubId, clubName))
                },
                onOpenPeerReview = { navigator.push(Route.PeerReview) },
                onOpenMyLevels = { navigator.push(Route.MyLevels) },
            )

            else -> MochiSettingsTab()
        }
    }
}

@Composable
private fun MochiHomeTab(
    onOpenSearch: () -> Unit,
    onOpenLevel: (String) -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: HomeViewModel = viewModel(
        factory = remember(container) { SimpleViewModelFactory { HomeViewModel(container.client) } },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val toast = rememberMochiToastState()
    val dailyTitle = stringResource(R.string.home_daily_title)
    val exploreTitle = stringResource(R.string.home_explore_title)
    val searchEntry = stringResource(R.string.home_search_entry)
    val searchSummary = stringResource(R.string.home_search_summary)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            toast.show(event.resolve(context))
        }
    }

    Box(Modifier.fillMaxSize()) {
        MochiLazyLargeTitleScaffold(
            title = stringResource(R.string.home_title),
            subtitle = stringResource(R.string.home_subtitle),
            onRefresh = {
                viewModel.refresh()
                viewModel.refreshing.first { !it }
            },
        ) {
            when (val current = state) {
                HomeUiState.Loading -> {
                    item(key = "loading") { MochiLoadingState() }
                }

                is HomeUiState.Error -> {
                    item(key = "error") {
                        MochiErrorState(
                            error = current.error,
                            onRetry = viewModel::load,
                            title = stringResource(R.string.home_error_title),
                        )
                    }
                }

                is HomeUiState.Ready -> {
                    val blend = current.blend
                    if (blend == null) {
                        item(key = "empty") {
                            MochiStateBox {
                                MochiEmptyState(
                                    title = stringResource(R.string.home_empty_title),
                                    message = stringResource(R.string.home_empty_desc),
                                    icon = { MochiLucideIcon("search", size = 32.dp) },
                                )
                            }
                        }
                    } else {
                        mochiListSection(
                            key = "daily",
                            header = dailyTitle,
                        ) {
                            row(key = "blend") {
                                MochiDailyBlendCard(
                                    level = blend,
                                    onClick = { onOpenLevel(blend.id) },
                                )
                            }
                        }
                    }
                    mochiListSection(
                        key = "explore",
                        header = exploreTitle,
                    ) {
                        row(key = "search") {
                            MochiListRow(
                                title = searchEntry,
                                subtitle = searchSummary,
                                leading = { MochiLucideIcon("search", size = 22.dp) },
                                chevron = true,
                                onClick = onOpenSearch,
                            )
                        }
                    }
                }
            }
        }
        MochiToastHost(toast)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MochiDailyBlendCard(
    level: RDLevel,
    onClick: () -> Unit,
) {
    val colors = MochiTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(colors.surfaceContainer)
            .clickable(onClick = onClick),
    ) {
        NetworkImage(
            url = level.imageUrl.ifBlank { level.thumbUrl },
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
        )
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                text = level.song,
                style = MochiTheme.textStyles.titleLarge,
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
                style = MochiTheme.textStyles.body,
                color = colors.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                MochiMetaPill(
                    text = difficultyLabel(level.difficulty),
                    emphasized = true,
                )
                MochiMetaPill(text = bpmLabel(level))
                playersLabel(level)?.let { MochiMetaPill(text = it) }
            }
            if (level.description.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = level.description,
                    style = MochiTheme.textStyles.body,
                    color = colors.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MochiAccountTab(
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
    var showLogoutDialog by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        MochiLazyLargeTitleScaffold(
            title = stringResource(R.string.account_title),
        ) {
            when (val current = state) {
                AccountUiState.Loading -> {
                    item(key = "loading") { MochiLoadingState() }
                }

                is AccountUiState.Error -> {
                    item(key = "error") {
                        MochiErrorState(
                            error = current.error,
                            onRetry = viewModel::load,
                            title = stringResource(R.string.account_error),
                        )
                    }
                }

                AccountUiState.Anonymous -> {
                    item(key = "login") {
                        MochiStateBox {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(MochiTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                MochiLucideIcon(
                                    name = "circle-user-round",
                                    size = 32.dp,
                                    tint = MochiTheme.colorScheme.onPrimary,
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.account_login_title),
                                style = MochiTheme.textStyles.titleLarge.copy(textAlign = TextAlign.Center),
                                color = MochiTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.account_login_desc),
                                style = MochiTheme.textStyles.body.copy(textAlign = TextAlign.Center),
                                color = MochiTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(20.dp))
                            MochiButton(
                                onClick = onOpenLogin,
                                style = MochiButtonStyle.Filled,
                            ) {
                                Text(stringResource(R.string.account_login_button))
                            }
                        }
                    }
                }

                is AccountUiState.Authenticated -> {
                    item(key = "profile") {
                        MochiListSection {
                            MochiProfileRow(current.user)
                        }
                    }
                    item(key = "my_levels") {
                        MochiListSection(
                            header = stringResource(R.string.account_section_content),
                        ) {
                            MochiListRow(
                                title = stringResource(R.string.account_my_levels_title),
                                subtitle = stringResource(R.string.account_my_levels_summary),
                                leading = { MochiLucideIcon("list-music", size = 22.dp) },
                                chevron = true,
                                onClick = onOpenMyLevels,
                            )
                        }
                    }
                    item(key = "groups") {
                        MochiListSection(
                            header = stringResource(R.string.account_groups_title),
                        ) {
                            MochiGroupsContent(
                                groups = groups,
                                onRetry = viewModel::retryGroups,
                                onOpenGroup = onOpenGroup,
                            )
                        }
                    }
                    if (current.user.isPeerReviewer || current.user.isSuperuser) {
                        item(key = "manage") {
                            MochiListSection(
                                header = stringResource(R.string.account_section_manage),
                            ) {
                                MochiListRow(
                                    title = stringResource(R.string.account_peer_review_title),
                                    subtitle = stringResource(R.string.account_peer_review_summary),
                                    leading = { MochiLucideIcon("sliders-horizontal", size = 22.dp) },
                                    chevron = true,
                                    onClick = onOpenPeerReview,
                                )
                            }
                        }
                    }
                    item(key = "general") {
                        MochiListSection(
                            header = stringResource(R.string.account_section_general),
                        ) {
                            MochiListRow(
                                title = stringResource(R.string.account_logout),
                                leading = {
                                    MochiLucideIcon(
                                        name = "log-out",
                                        size = 22.dp,
                                        tint = MochiTheme.colorScheme.error,
                                    )
                                },
                                destructive = true,
                                onClick = { showLogoutDialog = true },
                            )
                        }
                    }
                }
            }
        }

        MochiDialog(
            visible = showLogoutDialog,
            onDismissRequest = { showLogoutDialog = false },
            title = stringResource(R.string.account_logout_confirm_title),
            message = stringResource(R.string.account_logout_confirm_summary),
            actions = persistentListOf(
                MochiDialogAction(
                    label = stringResource(R.string.common_cancel),
                    role = MochiDialogActionRole.Cancel,
                    onClick = { showLogoutDialog = false },
                ),
                MochiDialogAction(
                    label = stringResource(R.string.account_logout_confirm),
                    role = MochiDialogActionRole.Destructive,
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logout()
                    },
                ),
            ),
        )
    }
}

@Composable
private fun MochiProfileRow(user: BridgeUser) {
    val colors = MochiTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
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
                    style = MochiTheme.textStyles.titleLarge,
                    color = colors.onPrimary,
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = user.displayName.orEmpty(),
                style = MochiTheme.textStyles.titleMedium,
                color = colors.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.account_id, user.id.orEmpty()),
                style = MochiTheme.textStyles.footnote,
                color = colors.onSurfaceVariant,
            )
            val badges = buildList {
                if (user.isPeerReviewer) add(stringResource(R.string.account_badge_reviewer))
                if (user.isSuperuser) add(stringResource(R.string.account_badge_superuser))
            }
            if (badges.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    badges.forEach { badge ->
                        MochiMetaPill(text = badge, emphasized = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun MochiGroupsContent(
    groups: GroupsUiState,
    onRetry: () -> Unit,
    onOpenGroup: (String, String) -> Unit,
) {
    val colors = MochiTheme.colorScheme
    when (groups) {
        GroupsUiState.Loading -> {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MochiActivityIndicator(size = 20.dp)
                Text(
                    text = stringResource(R.string.account_groups_loading),
                    style = MochiTheme.textStyles.body,
                    color = colors.onSurfaceVariant,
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
                    style = MochiTheme.textStyles.body,
                    color = colors.error,
                )
                Spacer(Modifier.height(8.dp))
                MochiButton(onClick = onRetry, style = MochiButtonStyle.Tonal) {
                    Text(stringResource(R.string.common_retry))
                }
            }
        }

        is GroupsUiState.Ready -> {
            if (groups.clubs.isEmpty()) {
                Text(
                    text = stringResource(R.string.account_groups_empty),
                    style = MochiTheme.textStyles.body,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                )
            } else {
                groups.clubs.forEach { membership ->
                    MochiClubRow(
                        membership = membership,
                        onClick = { onOpenGroup(membership.club.id, membership.club.name) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MochiClubRow(
    membership: ClubMembership,
    onClick: () -> Unit,
) {
    val roleLabel = when (membership.role) {
        ClubRole.OWNER -> stringResource(R.string.account_role_owner)
        ClubRole.ADMIN -> stringResource(R.string.account_role_admin)
    }
    MochiListRow(
        title = membership.club.name,
        subtitle = roleLabel,
        leading = { MochiLucideIcon("users", size = 22.dp) },
        chevron = true,
        onClick = onClick,
    )
}

@Composable
private fun MochiSettingsTab() {
    val container = LocalAppContainer.current
    val appearance by container.preferences.appearance.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current

    val versionText = remember(context) {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode.toInt()
        } else {
            @Suppress("DEPRECATION")
            info.versionCode
        }
        context.getString(R.string.settings_version_value, info.versionName.orEmpty(), versionCode)
    }

    val schemes = DesignScheme.entries
    val schemeLabels = listOf(
        stringResource(R.string.design_miui),
        stringResource(R.string.design_mochi),
        stringResource(R.string.design_ios),
    )
    val schemeOptions = remember(schemeLabels) { schemeLabels.toImmutableList() }

    val modes = listOf(AppAppearance.SYSTEM, AppAppearance.LIGHT, AppAppearance.DARK)
    val modeLabels = listOf(
        stringResource(R.string.settings_follow_system),
        stringResource(R.string.settings_light),
        stringResource(R.string.settings_dark),
    )
    val modeOptions = remember(modeLabels) { modeLabels.toImmutableList() }

    val designTitle = stringResource(R.string.settings_design_title)
    val designSummary = stringResource(R.string.settings_design_mode_summary)
    val designModeTitle = stringResource(R.string.settings_design_mode)
    val appearanceTitle = stringResource(R.string.settings_appearance_title)
    val appearanceModeTitle = stringResource(R.string.settings_appearance_mode)
    val monetTitle = stringResource(R.string.settings_monet_title)
    val monetSummary = stringResource(R.string.settings_monet_summary)
    val aboutTitle = stringResource(R.string.settings_about_title)
    val versionTitle = stringResource(R.string.settings_version_title)
    val websiteTitle = stringResource(R.string.settings_website_title)
    val websiteSummary = stringResource(R.string.settings_website_summary)

    MochiLazyCompactTitleScaffold(
        title = stringResource(R.string.settings_title),
    ) {
        mochiListSection(
            key = "design",
            header = designTitle,
            footer = designSummary,
        ) {
            row(key = "scheme") {
                MochiListPickerRow(
                    title = designModeTitle,
                    options = schemeOptions,
                    selectedIndex = schemes.indexOf(appearance.designScheme),
                    onSelect = { index ->
                        container.preferences.setDesignScheme(schemes[index])
                    },
                )
            }
        }
        mochiListSection(
            key = "appearance",
            header = appearanceTitle,
        ) {
            row(key = "mode") {
                MochiListPickerRow(
                    title = appearanceModeTitle,
                    options = modeOptions,
                    selectedIndex = modes.indexOf(appearance.appearance),
                    onSelect = { index ->
                        container.preferences.setAppearance(modes[index])
                    },
                )
            }
            if (appearance.designScheme != DesignScheme.IOS) {
                row(key = "monet") {
                    MochiListRow(
                        title = monetTitle,
                        subtitle = monetSummary,
                        trailing = {
                            MochiSwitch(
                                checked = appearance.monet,
                                onCheckedChange = container.preferences::setMonet,
                            )
                        },
                    )
                }
            }
        }
        mochiListSection(
            key = "about",
            header = aboutTitle,
        ) {
            row(key = "version") {
                MochiListRow(
                    title = versionTitle,
                    value = versionText,
                    leading = { MochiLucideIcon("info", size = 22.dp) },
                )
            }
            row(key = "website") {
                MochiListRow(
                    title = websiteTitle,
                    subtitle = websiteSummary,
                    leading = { MochiLucideIcon("globe", size = 22.dp) },
                    chevron = true,
                    onClick = { uriHandler.openUri("https://rhythm.cafe") },
                )
            }
        }
    }
}
