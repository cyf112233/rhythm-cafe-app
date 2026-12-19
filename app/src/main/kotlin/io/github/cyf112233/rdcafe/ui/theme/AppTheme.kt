package io.github.cyf112233.rdcafe.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.cyf112233.rdcafe.data.AppAppearance
import io.github.cyf112233.rdcafe.data.AppContainer
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController

val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("AppContainer not provided")
}

@Composable
fun isInDarkTheme(appearance: AppAppearance): Boolean = when (appearance) {
    AppAppearance.LIGHT -> false
    AppAppearance.DARK -> true
    AppAppearance.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun AppTheme(
    appearance: AppAppearance,
    monet: Boolean,
    content: @Composable () -> Unit,
) {
    val mode = when (appearance) {
        AppAppearance.SYSTEM -> if (monet) ColorSchemeMode.MonetSystem else ColorSchemeMode.System
        AppAppearance.LIGHT -> if (monet) ColorSchemeMode.MonetLight else ColorSchemeMode.Light
        AppAppearance.DARK -> if (monet) ColorSchemeMode.MonetDark else ColorSchemeMode.Dark
    }
    val controller = remember(mode) {
        ThemeController(colorSchemeMode = mode, keyColor = null)
    }
    MiuixTheme(controller = controller, content = content)
}
