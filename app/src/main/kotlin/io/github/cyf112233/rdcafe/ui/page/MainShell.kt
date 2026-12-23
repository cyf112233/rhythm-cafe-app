package io.github.cyf112233.rdcafe.ui.page

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.navigation.LocalNavigator
import io.github.cyf112233.rdcafe.ui.navigation.Route
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import io.github.cyf112233.rdcafe.ui.viewmodel.SearchViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.SimpleViewModelFactory
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Contacts
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Settings

private data class TabItem(
    val label: String,
    val icon: ImageVector,
)

@Composable
fun isWideLayout(): Boolean {
    val windowInfo = LocalWindowInfo.current
    val density = LocalDensity.current
    return with(density) {
        val widthDp = windowInfo.containerSize.width.toDp()
        val heightDp = windowInfo.containerSize.height.toDp()
        widthDp >= 840.dp || (widthDp >= 600.dp && heightDp / widthDp < 1.2f)
    }
}

@Composable
fun isExpandedRail(): Boolean = with(LocalDensity.current) {
    LocalWindowInfo.current.containerSize.width.toDp() >= 1200.dp
}

@Composable
fun MainShell() {
    val navigator = LocalNavigator.current
    val container = LocalAppContainer.current
    val searchViewModel: SearchViewModel = viewModel(
        factory = remember(container) { SimpleViewModelFactory { SearchViewModel(container.client) } },
    )
    val pendingTag by container.searchRequests.tag.collectAsStateWithLifecycle()
    val tabs = listOf(
        TabItem(stringResource(R.string.tab_home), MiuixIcons.Home),
        TabItem(stringResource(R.string.tab_search), MiuixIcons.Search),
        TabItem(stringResource(R.string.tab_account), MiuixIcons.Contacts),
        TabItem(stringResource(R.string.settings_title), MiuixIcons.Settings),
    )
    val isWide = isWideLayout()

    val onOpenLevel: (String) -> Unit = { id -> navigator.push(Route.LevelDetail(id)) }
    val onOpenLogin: () -> Unit = { navigator.push(Route.Login) }
    val onOpenGroup: (String, String) -> Unit = { clubId, clubName ->
        navigator.push(Route.GroupMembers(clubId, clubName))
    }
    val onOpenPeerReview: () -> Unit = { navigator.push(Route.PeerReview) }
    val onOpenMyLevels: () -> Unit = { navigator.push(Route.MyLevels) }

    if (isWide) {
        val railState = rememberNavigationRailState(
            initialValue = if (isExpandedRail()) NavigationRailValue.Expanded else NavigationRailValue.Collapsed,
        )
        var selectedTab by rememberSaveable { mutableIntStateOf(0) }
        LaunchedEffect(pendingTag) {
            val tag = pendingTag ?: return@LaunchedEffect
            searchViewModel.searchByTag(tag)
            selectedTab = 1
            container.searchRequests.consume()
        }
        Row(modifier = Modifier.fillMaxSize()) {
            NavigationRail(state = railState) {
                tabs.forEachIndexed { index, tab ->
                    NavigationRailItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = tab.icon,
                        label = tab.label,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.End))
                    .clipToBounds(),
            ) {
                TabContent(
                    index = selectedTab,
                    searchViewModel = searchViewModel,
                    onSelectTab = { selectedTab = it },
                    onOpenLevel = onOpenLevel,
                    onOpenLogin = onOpenLogin,
                    onOpenGroup = onOpenGroup,
                    onOpenPeerReview = onOpenPeerReview,
                    onOpenMyLevels = onOpenMyLevels,
                )
            }
        }
    } else {
        val pagerState = rememberPagerState(pageCount = { tabs.size })
        val scope = rememberCoroutineScope()
        var selectedTab by rememberSaveable { mutableIntStateOf(0) }
        LaunchedEffect(pagerState.currentPage) {
            selectedTab = pagerState.currentPage
        }
        val selectTab: (Int) -> Unit = { index ->
            selectedTab = index
            scope.launch { pagerState.animateScrollToPage(index) }
        }
        LaunchedEffect(pendingTag) {
            val tag = pendingTag ?: return@LaunchedEffect
            searchViewModel.searchByTag(tag)
            selectTab(1)
            container.searchRequests.consume()
        }
        val isMainTop = navigator.current() == Route.Main
        BackHandler(enabled = selectedTab != 0 && isMainTop) {
            selectTab(0)
        }
        Scaffold(
            bottomBar = {
                NavigationBar {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectTab(index) },
                            icon = tab.icon,
                            label = tab.label,
                        )
                    }
                }
            },
        ) { paddingValues ->
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = paddingValues.calculateBottomPadding()),
                verticalAlignment = Alignment.Top,
            ) { page ->
                TabContent(
                    index = page,
                    searchViewModel = searchViewModel,
                    onSelectTab = selectTab,
                    onOpenLevel = onOpenLevel,
                    onOpenLogin = onOpenLogin,
                    onOpenGroup = onOpenGroup,
                    onOpenPeerReview = onOpenPeerReview,
                    onOpenMyLevels = onOpenMyLevels,
                )
            }
        }
    }
}

@Composable
private fun TabContent(
    index: Int,
    searchViewModel: SearchViewModel,
    onSelectTab: (Int) -> Unit,
    onOpenLevel: (String) -> Unit,
    onOpenLogin: () -> Unit,
    onOpenGroup: (String, String) -> Unit,
    onOpenPeerReview: () -> Unit,
    onOpenMyLevels: () -> Unit,
) {
    when (index) {
        0 -> HomeTab(
            onOpenSearch = { onSelectTab(1) },
            onOpenLevel = onOpenLevel,
        )

        1 -> SearchTab(
            viewModel = searchViewModel,
            onOpenLevel = onOpenLevel,
        )

        2 -> AccountTab(
            onOpenLogin = onOpenLogin,
            onOpenGroup = onOpenGroup,
            onOpenPeerReview = onOpenPeerReview,
            onOpenMyLevels = onOpenMyLevels,
        )

        else -> SettingsTab()
    }
}
