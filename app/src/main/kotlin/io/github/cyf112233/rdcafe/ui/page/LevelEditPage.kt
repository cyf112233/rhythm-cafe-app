package io.github.cyf112233.rdcafe.ui.page

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.asString
import io.github.cyf112233.rdcafe.ui.component.CenteredSection
import io.github.cyf112233.rdcafe.ui.component.InfiniteProgressIndicatorCompat
import io.github.cyf112233.rdcafe.ui.component.difficultyLabel
import io.github.cyf112233.rdcafe.ui.hitTypeToggles
import io.github.cyf112233.rdcafe.ui.resolve
import io.github.cyf112233.rdcafe.ui.theme.LocalAppContainer
import io.github.cyf112233.rdcafe.ui.viewmodel.LevelEditForm
import io.github.cyf112233.rdcafe.ui.viewmodel.LevelEditViewModel
import io.github.cyf112233.rdcafe.ui.viewmodel.SimpleViewModelFactory
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
fun LevelEditPage(
    levelId: String,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    val container = LocalAppContainer.current
    val viewModel: LevelEditViewModel = viewModel(
        key = levelId,
        factory = remember(container, levelId) {
            SimpleViewModelFactory {
                LevelEditViewModel(container.client, levelId, container.myLevelsRefresh)
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = MiuixScrollBehavior()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            scope.launch { snackbarHostState.showSnackbar(event.resolve(context)) }
        }
    }
    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = stringResource(R.string.level_edit_title),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(MiuixIcons.Back, contentDescription = stringResource(R.string.cd_back))
                    }
                },
                actions = {
                    TextButton(
                        text = if (state.saving) {
                            stringResource(R.string.level_edit_saving)
                        } else {
                            stringResource(R.string.level_edit_save)
                        },
                        onClick = viewModel::save,
                        enabled = !state.saving && state.form != null,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                },
                scrollBehavior = scrollBehavior,
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            val form = state.form
            when {
                state.loading && form == null -> {
                    CenteredState {
                        InfiniteProgressIndicatorCompat(size = 28.dp)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.level_edit_loading),
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onBackgroundVariant,
                        )
                    }
                }

                state.error != null && form == null -> {
                    CenteredState {
                        val error = state.error
                        Text(
                            text = stringResource(R.string.level_edit_error),
                            style = MiuixTheme.textStyles.headline1,
                            color = MiuixTheme.colorScheme.onBackground,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = error?.asString().orEmpty(),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onBackgroundVariant,
                        )
                        Spacer(Modifier.height(16.dp))
                        TextButton(
                            text = stringResource(R.string.common_retry),
                            onClick = viewModel::load,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                }

                form != null -> {
                    LevelEditFormContent(
                        form = form,
                        saving = state.saving,
                        validationErrors = state.validationErrors,
                        serverError = state.serverError,
                        onUpdate = viewModel::updateForm,
                        onSave = viewModel::save,
                        scrollBehavior = scrollBehavior,
                    )
                }
            }
        }
    }
}

@Composable
private fun CenteredState(content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LevelEditFormContent(
    form: LevelEditForm,
    saving: Boolean,
    validationErrors: List<Int>,
    serverError: String?,
    onUpdate: ((LevelEditForm) -> LevelEditForm) -> Unit,
    onSave: () -> Unit,
    scrollBehavior: ScrollBehavior,
) {
    val colors = MiuixTheme.colorScheme
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .overScrollVertical()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .scrollEndHaptic(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        overscrollEffect = null,
    ) {
        if (validationErrors.isNotEmpty() || !serverError.isNullOrBlank()) {
            item(key = "errors") {
                CenteredSection {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .padding(bottom = 12.dp),
                        colors = CardDefaults.defaultColors(
                            color = colors.tertiaryContainer,
                            contentColor = colors.onSurface,
                        ),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            validationErrors.forEach { resId ->
                                Text(
                                    text = stringResource(resId),
                                    style = MiuixTheme.textStyles.body2,
                                    color = colors.onSurface,
                                )
                            }
                            if (!serverError.isNullOrBlank()) {
                                Text(
                                    text = serverError,
                                    style = MiuixTheme.textStyles.body2,
                                    color = colors.error,
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "basic_header") {
            CenteredSection {
                SmallTitle(stringResource(R.string.level_edit_section_basic))
            }
        }
        item(key = "basic_card") {
            CenteredSection {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    ) {
                        EditField(
                            value = form.song,
                            onValueChange = { value -> onUpdate { it.copy(song = value) } },
                            label = stringResource(R.string.level_edit_song),
                            enabled = !saving,
                        )
                        EditField(
                            value = form.songAlt,
                            onValueChange = { value -> onUpdate { it.copy(songAlt = value) } },
                            label = stringResource(R.string.level_edit_song_alt),
                            enabled = !saving,
                        )
                        EditField(
                            value = form.artist,
                            onValueChange = { value -> onUpdate { it.copy(artist = value) } },
                            label = stringResource(R.string.level_edit_artist),
                            enabled = !saving,
                        )
                        EditField(
                            value = form.artistTokens,
                            onValueChange = { value -> onUpdate { it.copy(artistTokens = value) } },
                            label = stringResource(R.string.level_edit_artist_tokens),
                            enabled = !saving,
                        )
                        EditHint(stringResource(R.string.level_edit_artist_tokens_hint))
                        EditField(
                            value = form.authors,
                            onValueChange = { value -> onUpdate { it.copy(authors = value) } },
                            label = stringResource(R.string.level_edit_authors),
                            enabled = !saving,
                        )
                        EditHint(stringResource(R.string.level_edit_authors_hint))
                        EditField(
                            value = form.description,
                            onValueChange = { value -> onUpdate { it.copy(description = value) } },
                            label = stringResource(R.string.level_edit_description),
                            enabled = !saving,
                            singleLine = false,
                        )
                        EditField(
                            value = form.tags,
                            onValueChange = { value -> onUpdate { it.copy(tags = value) } },
                            label = stringResource(R.string.level_edit_tags),
                            enabled = !saving,
                        )
                        EditHint(stringResource(R.string.level_edit_tags_hint))
                    }
                }
            }
        }

        item(key = "meta_header") {
            CenteredSection {
                SmallTitle(stringResource(R.string.level_edit_section_meta))
            }
        }
        item(key = "meta_card") {
            CenteredSection {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.level_edit_difficulty),
                                style = MiuixTheme.textStyles.body2,
                                color = colors.onSurfaceVariantSummary,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                for (difficulty in 0..3) {
                                    MetaPill(
                                        text = difficultyLabel(difficulty),
                                        emphasized = form.difficulty == difficulty,
                                        onClick = {
                                            onUpdate { it.copy(difficulty = difficulty) }
                                        },
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            EditField(
                                value = form.minBpm,
                                onValueChange = { value -> onUpdate { it.copy(minBpm = value) } },
                                label = stringResource(R.string.level_edit_min_bpm),
                                enabled = !saving,
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f),
                            )
                            EditField(
                                value = form.maxBpm,
                                onValueChange = { value -> onUpdate { it.copy(maxBpm = value) } },
                                label = stringResource(R.string.level_edit_max_bpm),
                                enabled = !saving,
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            EditField(
                                value = form.hue,
                                onValueChange = { value -> onUpdate { it.copy(hue = value) } },
                                label = stringResource(R.string.level_edit_hue),
                                enabled = !saving,
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.weight(1f),
                            )
                            EditField(
                                value = form.totalHitsApprox,
                                onValueChange = { value -> onUpdate { it.copy(totalHitsApprox = value) } },
                                label = stringResource(R.string.level_edit_total_hits),
                                enabled = !saving,
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        SwitchPreference(
                            title = stringResource(R.string.level_edit_single_player),
                            checked = form.singlePlayer,
                            onCheckedChange = { value -> onUpdate { it.copy(singlePlayer = value) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.level_edit_two_player),
                            checked = form.twoPlayer,
                            onCheckedChange = { value -> onUpdate { it.copy(twoPlayer = value) } },
                        )
                        SwitchPreference(
                            title = stringResource(R.string.level_edit_private),
                            checked = form.isPrivate,
                            onCheckedChange = { value -> onUpdate { it.copy(isPrivate = value) } },
                        )
                    }
                }
            }
        }

        item(key = "hits_header") {
            CenteredSection {
                SmallTitle(stringResource(R.string.level_edit_section_hits))
            }
        }
        item(key = "hits_card") {
            CenteredSection {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(bottom = 12.dp),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        hitTypeToggles.forEach { toggle ->
                            SwitchPreference(
                                title = stringResource(toggle.labelRes),
                                checked = toggle.get(form),
                                onCheckedChange = { value ->
                                    onUpdate { toggle.set(it, value) }
                                },
                            )
                        }
                    }
                }
            }
        }

        item(key = "save") {
            Button(
                onClick = onSave,
                enabled = !saving,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(top = 4.dp),
                colors = ButtonDefaults.buttonColors(
                    color = colors.primary,
                    contentColor = colors.onPrimary,
                ),
            ) {
                Text(
                    text = if (saving) {
                        stringResource(R.string.level_edit_saving)
                    } else {
                        stringResource(R.string.level_edit_save)
                    },
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun EditField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        enabled = enabled,
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
    )
}

@Composable
private fun EditHint(text: String) {
    Text(
        text = text,
        style = MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onBackgroundVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 4.dp),
    )
}
