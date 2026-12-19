package io.github.cyf112233.rdcafe.ui.page

import android.os.Build
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.data.AppAppearance
import io.github.cyf112233.rdcafe.data.DesignScheme
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Link
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun SettingsTab() {
    val container = LocalAppContainer.current
    val appearance by container.preferences.appearance.collectAsStateWithLifecycle()
    val scrollBehavior = MiuixScrollBehavior()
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

    val modes = listOf(AppAppearance.SYSTEM, AppAppearance.LIGHT, AppAppearance.DARK)
    val modeLabels = listOf(
        stringResource(R.string.settings_follow_system),
        stringResource(R.string.settings_light),
        stringResource(R.string.settings_dark),
    )
    val schemes = DesignScheme.entries
    val schemeLabels = listOf(
        stringResource(R.string.design_miui),
        stringResource(R.string.design_mochi),
        stringResource(R.string.design_ios),
    )

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            TopAppBar(
                title = stringResource(R.string.settings_title),
                largeTitle = stringResource(R.string.settings_title),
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
            overscrollEffect = null,
        ) {
            item { Spacer(Modifier.size(12.dp)) }
            item { SmallTitle(stringResource(R.string.settings_design_title)) }
            item {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    OverlayDropdownPreference(
                        title = stringResource(R.string.settings_design_mode),
                        summary = stringResource(R.string.settings_design_mode_summary),
                        items = schemeLabels,
                        selectedIndex = schemes.indexOf(appearance.designScheme),
                        onSelectedIndexChange = { index ->
                            container.preferences.setDesignScheme(schemes[index])
                        },
                    )
                }
            }
            item { SmallTitle(stringResource(R.string.settings_appearance_title)) }
            item {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    OverlayDropdownPreference(
                        title = stringResource(R.string.settings_appearance_mode),
                        summary = stringResource(R.string.settings_appearance_mode_summary),
                        items = modeLabels,
                        selectedIndex = modes.indexOf(appearance.appearance),
                        onSelectedIndexChange = { index ->
                            container.preferences.setAppearance(modes[index])
                        },
                    )
                    if (appearance.designScheme != DesignScheme.IOS) {
                        HorizontalDivider(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        )
                        SwitchPreference(
                            title = stringResource(R.string.settings_monet_title),
                            summary = stringResource(R.string.settings_monet_summary),
                            checked = appearance.monet,
                            onCheckedChange = container.preferences::setMonet,
                        )
                    }
                }
            }
            item { SmallTitle(stringResource(R.string.settings_about_title)) }
            item {
                Card(
                    modifier = Modifier
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    BasicComponent(
                        title = stringResource(R.string.settings_version_title),
                        startAction = { Icon(MiuixIcons.Info, contentDescription = null) },
                        endActions = {
                            Text(
                                text = versionText,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                        },
                    )
                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    )
                    ArrowPreference(
                        title = stringResource(R.string.settings_website_title),
                        summary = stringResource(R.string.settings_website_summary),
                        startAction = { Icon(MiuixIcons.Link, contentDescription = null) },
                        onClick = { uriHandler.openUri("https://rhythm.cafe") },
                    )
                }
            }
            item { Spacer(Modifier.size(12.dp)) }
        }
    }
}
