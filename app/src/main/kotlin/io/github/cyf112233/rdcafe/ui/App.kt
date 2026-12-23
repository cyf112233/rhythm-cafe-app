package io.github.cyf112233.rdcafe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import io.github.cyf112233.rdcafe.data.AppearancePreferences
import io.github.cyf112233.rdcafe.data.DesignScheme
import io.github.cyf112233.rdcafe.ui.mochi.MochiApp
import io.github.cyf112233.rdcafe.ui.navigation.LocalNavigator
import io.github.cyf112233.rdcafe.ui.navigation.Navigator
import io.github.cyf112233.rdcafe.ui.navigation.Route
import io.github.cyf112233.rdcafe.ui.page.GroupMembersPage
import io.github.cyf112233.rdcafe.ui.page.LevelDetailPage
import io.github.cyf112233.rdcafe.ui.page.LevelEditPage
import io.github.cyf112233.rdcafe.ui.page.LoginPage
import io.github.cyf112233.rdcafe.ui.page.MainShell
import io.github.cyf112233.rdcafe.ui.page.MyLevelsPage
import io.github.cyf112233.rdcafe.ui.page.PeerReviewDetailPage
import io.github.cyf112233.rdcafe.ui.page.PeerReviewPage
import io.github.cyf112233.rdcafe.ui.theme.AppTheme
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import io.github.cyf112233.rdcafe.ui.theme.isInDarkTheme
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.rememberNavBackStack
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun App() {
    val container = LocalAppContainer.current
    val appearance by container.preferences.appearance.collectAsState()
    when (appearance.designScheme) {
        DesignScheme.MIUI -> MiuixApp(appearance)
        DesignScheme.MOCHI -> MochiApp(appearance = appearance, ios = false)
        DesignScheme.IOS -> MochiApp(appearance = appearance, ios = true)
    }
}

@Composable
private fun MiuixApp(appearance: AppearancePreferences) {
    val container = LocalAppContainer.current
    val dark = isInDarkTheme(appearance.appearance)

    AppTheme(
        appearance = appearance.appearance,
        monet = appearance.monet,
    ) {
        val view = LocalView.current
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }

        val backStack = rememberNavBackStack<Route>(Route.Main)
        val navigator = remember(backStack) { Navigator(backStack) }

        androidx.compose.runtime.CompositionLocalProvider(LocalNavigator provides navigator) {
            Box(Modifier.fillMaxSize().background(MiuixTheme.colorScheme.background)) {
                NavDisplay(
                    backStack = backStack,
                    onBack = { navigator.pop() },
                ) {
                    entry<Route.Main> {
                        MainShell()
                    }
                    entry<Route.LevelDetail> { route ->
                        LevelDetailPage(
                            levelId = route.id,
                            onBack = { navigator.pop() },
                            onSearchTag = { tag ->
                                container.searchRequests.requestTag(tag)
                                navigator.popToMain()
                            },
                        )
                    }
                    entry<Route.Login> {
                        LoginPage(
                            onBack = { navigator.pop() },
                            onLoggedIn = { navigator.pop() },
                        )
                    }
                    entry<Route.GroupMembers> { route ->
                        GroupMembersPage(
                            clubId = route.clubId,
                            clubName = route.clubName,
                            onBack = { navigator.pop() },
                        )
                    }
                    entry<Route.PeerReview> {
                        PeerReviewPage(
                            onBack = { navigator.pop() },
                            onOpenLevel = { id -> navigator.push(Route.PeerReviewDetail(id)) },
                        )
                    }
                    entry<Route.PeerReviewDetail> { route ->
                        PeerReviewDetailPage(
                            levelId = route.id,
                            onBack = { navigator.pop() },
                        )
                    }
                    entry<Route.MyLevels> {
                        MyLevelsPage(
                            onBack = { navigator.pop() },
                            onOpenLevel = { id -> navigator.push(Route.LevelDetail(id)) },
                            onEditLevel = { id -> navigator.push(Route.LevelEdit(id)) },
                        )
                    }
                    entry<Route.LevelEdit> { route ->
                        LevelEditPage(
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
