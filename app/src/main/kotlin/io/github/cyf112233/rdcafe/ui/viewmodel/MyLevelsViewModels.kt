package io.github.cyf112233.rdcafe.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cafe.rdcafe.core.RhythmCafeClient
import cafe.rdcafe.core.api.BridgeResult
import cafe.rdcafe.core.model.BridgeMessage
import cafe.rdcafe.core.model.LevelPayload
import cafe.rdcafe.core.model.RDLevel
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.LoadError
import io.github.cyf112233.rdcafe.ui.MyLevelsRefreshBus
import io.github.cyf112233.rdcafe.ui.UiEvent
import io.github.cyf112233.rdcafe.ui.toLoadError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class MyLevelsUiState(
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: LoadError? = null,
    val levels: List<RDLevel> = emptyList(),
    val hasMore: Boolean = false,
    val deletingId: String? = null,
)

class MyLevelsViewModel(
    private val client: RhythmCafeClient,
    refreshVersion: StateFlow<Int>,
) : ViewModel() {
    private val _state = MutableStateFlow(MyLevelsUiState())
    val state: StateFlow<MyLevelsUiState> = _state.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var loadJob: Job? = null
    private var page = 1
    private var userId: String? = null

    init {
        viewModelScope.launch {
            refreshVersion.collect { load() }
        }
    }

    fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, loadingMore = false) }
            try {
                val id = resolveUserId()
                if (id == null) {
                    _state.update { it.copy(loading = false, error = LoadError.Forbidden) }
                    return@launch
                }
                userId = id
                page = 1
                val result = client.levels.myLevels(id, page = 1)
                _state.value = MyLevelsUiState(
                    loading = false,
                    levels = result.items,
                    hasMore = result.hasMore,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(loading = false, error = e.toLoadError()) }
            }
        }
    }

    private suspend fun resolveUserId(): String? {
        val current = client.account.user.value
        if (current?.authenticated == true && !current.id.isNullOrBlank()) return current.id
        client.account.refreshProfile()
        val refreshed = client.account.user.value
        return if (refreshed?.authenticated == true) refreshed.id else null
    }

    fun loadMore() {
        val current = _state.value
        if (current.loading || current.loadingMore || !current.hasMore) return
        val id = userId ?: return
        viewModelScope.launch {
            _state.update { it.copy(loadingMore = true) }
            try {
                val next = page + 1
                val result = client.levels.myLevels(id, page = next)
                page = next
                _state.update { state ->
                    val existing = state.levels.mapTo(HashSet()) { it.id }
                    state.copy(
                        loadingMore = false,
                        levels = state.levels + result.items.filter { it.id !in existing },
                        hasMore = result.hasMore,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(loadingMore = false) }
                _events.send(UiEvent.Error(R.string.my_levels_load_more_failed, e.toLoadError()))
            }
        }
    }

    fun deleteLevel(levelId: String) {
        if (_state.value.deletingId != null) return
        viewModelScope.launch {
            _state.update { it.copy(deletingId = levelId) }
            try {
                when (val result = client.levels.deleteLevel(levelId)) {
                    is BridgeResult.Redirect -> {
                        _state.update { state ->
                            state.copy(
                                deletingId = null,
                                levels = state.levels.filterNot { it.id == levelId },
                            )
                        }
                        _events.send(UiEvent.Message(R.string.my_levels_deleted))
                    }

                    is BridgeResult.Render -> {
                        val message = serverErrorMessage(result.messages)
                        _state.update { it.copy(deletingId = null) }
                        _events.send(
                            UiEvent.Error(
                                prefixResId = R.string.my_levels_delete_failed,
                                error = LoadError.Other(message.orEmpty()),
                            ),
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(deletingId = null) }
                _events.send(UiEvent.Error(R.string.my_levels_delete_failed, e.toLoadError()))
            }
        }
    }
}

data class LevelEditForm(
    val song: String,
    val songAlt: String,
    val artist: String,
    val artistTokens: String,
    val authors: String,
    val description: String,
    val tags: String,
    val hue: String,
    val minBpm: String,
    val maxBpm: String,
    val totalHitsApprox: String,
    val difficulty: Int,
    val singlePlayer: Boolean,
    val twoPlayer: Boolean,
    val isPrivate: Boolean,
    val hasClassics: Boolean,
    val hasOneshots: Boolean,
    val hasSquareshots: Boolean,
    val hasFreezeshots: Boolean,
    val hasBurnshots: Boolean,
    val hasHoldshots: Boolean,
    val hasTriangleshots: Boolean,
    val hasSkipshots: Boolean,
    val hasSubdivs: Boolean,
    val hasSynco: Boolean,
    val hasFreetimes: Boolean,
    val hasHolds: Boolean,
    val hasWindowDance: Boolean,
    val hasRdcode: Boolean,
    val hasCpuRows: Boolean,
) {
    fun toPayloadOrErrors(): Pair<LevelPayload?, List<Int>> {
        val errors = mutableListOf<Int>()
        val artistTokenList = splitList(artistTokens)
        val authorList = splitList(authors)
        val tagList = splitList(tags)

        if (song.isBlank()) errors += R.string.level_edit_error_song
        if (artist.isBlank()) errors += R.string.level_edit_error_artist
        if (artistTokenList.isEmpty()) errors += R.string.level_edit_error_artist_tokens
        if (authorList.isEmpty()) errors += R.string.level_edit_error_authors
        if (description.isBlank()) errors += R.string.level_edit_error_description

        val hueValue = hue.trim().toDoubleOrNull()
        if (hueValue == null || !hueValue.isFinite() || hueValue < 0.0 || hueValue > 1.0) {
            errors += R.string.level_edit_error_hue
        }
        val minBpmValue = minBpm.trim().toIntOrNull()
        val maxBpmValue = maxBpm.trim().toIntOrNull()
        if (minBpmValue == null || minBpmValue < 0 || maxBpmValue == null || maxBpmValue < 0) {
            errors += R.string.level_edit_error_bpm
        } else if (maxBpmValue < minBpmValue) {
            errors += R.string.level_edit_error_bpm_range
        }
        val hitsValue = totalHitsApprox.trim().toIntOrNull()
        if (hitsValue == null || hitsValue < 0) errors += R.string.level_edit_error_hits

        if (errors.isNotEmpty()) return null to errors.distinct()

        val payload = LevelPayload(
            artist = artist.trim(),
            artistTokens = artistTokenList,
            song = song.trim(),
            description = description.trim(),
            hue = hueValue!!,
            authors = authorList,
            maxBpm = maxBpmValue!!,
            minBpm = minBpmValue!!,
            difficulty = difficulty.coerceIn(0, 3),
            singlePlayer = singlePlayer,
            twoPlayer = twoPlayer,
            tags = tagList,
            hasClassics = hasClassics,
            hasOneshots = hasOneshots,
            hasSquareshots = hasSquareshots,
            hasFreezeshots = hasFreezeshots,
            hasBurnshots = hasBurnshots,
            hasHoldshots = hasHoldshots,
            hasTriangleshots = hasTriangleshots,
            hasSkipshots = hasSkipshots,
            hasSubdivs = hasSubdivs,
            hasSynco = hasSynco,
            hasFreetimes = hasFreetimes,
            hasHolds = hasHolds,
            hasWindowDance = hasWindowDance,
            hasRdcode = hasRdcode,
            hasCpuRows = hasCpuRows,
            totalHitsApprox = hitsValue!!,
            songAlt = songAlt.trim(),
            isPrivate = isPrivate,
        )
        if (payload.validate().isNotEmpty()) {
            return null to listOf(R.string.level_edit_error_generic)
        }
        return payload to emptyList()
    }

    companion object {
        fun from(level: RDLevel): LevelEditForm = LevelEditForm(
            song = level.song,
            songAlt = level.songAlt,
            artist = level.artist,
            artistTokens = level.artistTokens.joinToString(", "),
            authors = level.authors.joinToString(", "),
            description = level.description,
            tags = level.tags.joinToString(", "),
            hue = formatHue(level.hue),
            minBpm = level.minBpm.toString(),
            maxBpm = level.maxBpm.toString(),
            totalHitsApprox = level.totalHitsApprox.toString(),
            difficulty = level.difficulty.coerceIn(0, 3),
            singlePlayer = level.singlePlayer,
            twoPlayer = level.twoPlayer,
            isPrivate = level.isPrivate,
            hasClassics = level.hasClassics,
            hasOneshots = level.hasOneshots,
            hasSquareshots = level.hasSquareshots,
            hasFreezeshots = level.hasFreezeshots,
            hasBurnshots = level.hasBurnshots,
            hasHoldshots = level.hasHoldshots,
            hasTriangleshots = level.hasTriangleshots,
            hasSkipshots = level.hasSkipshots,
            hasSubdivs = level.hasSubdivs,
            hasSynco = level.hasSynco,
            hasFreetimes = level.hasFreetimes,
            hasHolds = level.hasHolds,
            hasWindowDance = level.hasWindowDance,
            hasRdcode = level.hasRdcode,
            hasCpuRows = level.hasCpuRows,
        )

        private fun formatHue(value: Double): String =
            if (value.isFinite()) {
                String.format(Locale.ROOT, "%.4f", value).trimEnd('0').trimEnd('.')
            } else {
                "0"
            }
    }
}

private fun splitList(value: String): List<String> =
    value.split(',', '，', '\n').map { it.trim() }.filter { it.isNotEmpty() }

private fun serverErrorMessage(messages: List<BridgeMessage>): String? {
    val raw = messages.firstOrNull { it.level == "error" && it.html.isNotBlank() }?.html
        ?: messages.firstOrNull { it.html.isNotBlank() }?.html
        ?: return null
    val cleaned = raw
        .replace(Regex("<[^>]*>"), " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace(Regex("\\s+"), " ")
        .trim()
    return cleaned.ifBlank { null }
}

data class LevelEditUiState(
    val loading: Boolean = true,
    val error: LoadError? = null,
    val form: LevelEditForm? = null,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val validationErrors: List<Int> = emptyList(),
    val serverError: String? = null,
)

class LevelEditViewModel(
    private val client: RhythmCafeClient,
    private val levelId: String,
    private val refreshBus: MyLevelsRefreshBus? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(LevelEditUiState())
    val state: StateFlow<LevelEditUiState> = _state.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    loading = true,
                    error = null,
                    validationErrors = emptyList(),
                    serverError = null,
                    saved = false,
                )
            }
            try {
                when (val result = client.levels.editLevel(levelId)) {
                    is BridgeResult.Render -> _state.update {
                        it.copy(loading = false, form = LevelEditForm.from(result.props.rdlevel))
                    }

                    is BridgeResult.Redirect -> _state.update {
                        it.copy(loading = false, error = LoadError.Forbidden)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(loading = false, error = e.toLoadError()) }
            }
        }
    }

    fun updateForm(transform: (LevelEditForm) -> LevelEditForm) {
        _state.update { current ->
            val form = current.form ?: return@update current
            current.copy(
                form = transform(form),
                validationErrors = emptyList(),
                serverError = null,
            )
        }
    }

    fun save() {
        val current = _state.value
        if (current.saving) return
        val form = current.form ?: return
        val (payload, errors) = form.toPayloadOrErrors()
        if (payload == null) {
            _state.update { it.copy(validationErrors = errors) }
            return
        }
        viewModelScope.launch {
            _state.update {
                it.copy(saving = true, validationErrors = emptyList(), serverError = null)
            }
            try {
                when (val result = client.levels.updateLevel(levelId, payload)) {
                    is BridgeResult.Redirect -> {
                        refreshBus?.notifyChanged()
                        _state.update { it.copy(saving = false, saved = true) }
                    }

                    is BridgeResult.Render -> {
                        val message = serverErrorMessage(result.messages)
                        _state.update {
                            it.copy(
                                saving = false,
                                serverError = message,
                                validationErrors = if (message == null) {
                                    listOf(R.string.level_edit_error_generic)
                                } else {
                                    emptyList()
                                },
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(saving = false) }
                _events.send(UiEvent.Error(R.string.level_edit_failed, e.toLoadError()))
            }
        }
    }
}
