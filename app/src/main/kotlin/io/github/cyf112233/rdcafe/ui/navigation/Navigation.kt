package io.github.cyf112233.rdcafe.ui.navigation

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.nav.core.NavBackStack
import top.yukonga.miuix.kmp.nav.core.NavKey

@Serializable
sealed interface Route : NavKey {
    @Serializable
    data object Main : Route

    @Serializable
    data class LevelDetail(val id: String) : Route

    @Serializable
    data object Login : Route

    @Serializable
    data class GroupMembers(val clubId: String, val clubName: String) : Route

    @Serializable
    data object PeerReview : Route

    @Serializable
    data class PeerReviewDetail(val id: String) : Route

    @Serializable
    data object MyLevels : Route

    @Serializable
    data class LevelEdit(val id: String) : Route
}

class Navigator(
    val backStack: NavBackStack,
) {
    fun push(key: NavKey) {
        if (key !in backStack) backStack.add(key)
    }

    fun replace(key: NavKey) {
        if (backStack.isNotEmpty()) backStack[backStack.lastIndex] = key else backStack.add(key)
    }

    fun pop() {
        if (backStack.size > 1) backStack.removeLastOrNull()
    }

    fun popToMain() {
        while (backStack.size > 1) backStack.removeLastOrNull()
    }

    fun current(): NavKey? = backStack.lastOrNull()

    fun backStackSize(): Int = backStack.size
}

val LocalNavigator = staticCompositionLocalOf<Navigator> {
    error("Navigator not provided")
}
