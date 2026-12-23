package io.github.cyf112233.rdcafe.ui.mochi

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import io.github.cyf112233.rdcafe.data.AppAppearance
import io.github.cyf112233.rdcafe.data.AppearancePreferences
import io.github.cyf112233.rdcafe.ui.navigation.LocalNavigator
import io.github.cyf112233.rdcafe.ui.navigation.Navigator
import io.github.cyf112233.rdcafe.ui.navigation.Route
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import io.github.cyf112233.rdcafe.ui.theme.isInDarkTheme
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import ui.feice.mochi.effect.overscroll.ProvideMochiOverscroll
import ui.feice.mochi.ios.MochiIosTheme
import ui.feice.mochi.theme.ColorSchemeMode
import ui.feice.mochi.theme.MochiDefaults
import ui.feice.mochi.theme.MochiTheme
import ui.feice.mochi.theme.ThemeController

@Composable
fun MochiApp(
    appearance: AppearancePreferences,
    ios: Boolean,
) {
    val container = LocalAppContainer.current
    val dark = isInDarkTheme(appearance.appearance)

    val content: @Composable () -> Unit = {
        val backStack = rememberNavBackStack<Route>(Route.Main)
        val navigator = remember(backStack) { Navigator(backStack) }
        CompositionLocalProvider(LocalNavigator provides navigator) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MochiDefaults.groupedBackground()),
            ) {
                ProvideMochiOverscroll {
                    NavDisplay(
                        backStack = backStack,
                        onBack = { navigator.pop() },
                    ) {
                        entry<Route.Main> { MochiMainShell() }
                        entry<Route.LevelDetail> { route ->
                            MochiLevelDetailPage(
                                levelId = route.id,
                                onBack = { navigator.pop() },
                                onSearchTag = { tag ->
                                    container.searchRequests.requestTag(tag)
                                    navigator.popToMain()
                                },
                            )
                        }
                        entry<Route.Login> {
                            MochiLoginPage(
                                onBack = { navigator.pop() },
                                onLoggedIn = { navigator.pop() },
                            )
                        }
                        entry<Route.GroupMembers> { route ->
                            MochiGroupMembersPage(
                                clubId = route.clubId,
                                clubName = route.clubName,
                                onBack = { navigator.pop() },
                            )
                        }
                        entry<Route.PeerReview> {
                            MochiPeerReviewPage(
                                onBack = { navigator.pop() },
                                onOpenLevel = { id -> navigator.push(Route.PeerReviewDetail(id)) },
                            )
                        }
                        entry<Route.PeerReviewDetail> { route ->
                            MochiPeerReviewDetailPage(
                                levelId = route.id,
                                onBack = { navigator.pop() },
                            )
                        }
                        entry<Route.MyLevels> {
                            MochiMyLevelsPage(
                                onBack = { navigator.pop() },
                                onOpenLevel = { id -> navigator.push(Route.LevelDetail(id)) },
                                onEditLevel = { id -> navigator.push(Route.LevelEdit(id)) },
                            )
                        }
                        entry<Route.LevelEdit> { route ->
                            MochiLevelEditPage(
                                levelId = route.id,
                                onBack = { navigator.pop() },
                                onSaved = { navigator.pop() },
                            )
                        }
                    }
                }
            }
        }
    }

    if (ios) {
        MochiIosTheme(
            isDark = dark,
            content = content,
        )
    } else {
        val mode = mochiColorSchemeMode(appearance)
        val controller = remember(mode) { ThemeController(colorSchemeMode = mode) }
        MochiTheme(
            controller = controller,
            content = content,
        )
    }
}

private fun mochiColorSchemeMode(appearance: AppearancePreferences): ColorSchemeMode {
    if (appearance.monet) {
        return when (appearance.appearance) {
            AppAppearance.SYSTEM -> ColorSchemeMode.MonetSystem
            AppAppearance.LIGHT -> ColorSchemeMode.MonetLight
            AppAppearance.DARK -> ColorSchemeMode.MonetDark
        }
    }
    return when (appearance.appearance) {
        AppAppearance.SYSTEM -> ColorSchemeMode.System
        AppAppearance.LIGHT -> ColorSchemeMode.Light
        AppAppearance.DARK -> ColorSchemeMode.Dark
    }
}
