package io.github.cyf112233.rdcafe.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import cafe.rdcafe.core.RhythmCafeClient
import cafe.rdcafe.core.api.BridgeResult
import cafe.rdcafe.core.api.DiscordLoginStart
import cafe.rdcafe.core.model.BridgeUser
import cafe.rdcafe.core.model.ClubMembership
import cafe.rdcafe.core.model.ClubRole
import cafe.rdcafe.core.model.LevelViewProps
import cafe.rdcafe.core.model.MembershipEntry
import cafe.rdcafe.core.model.PeerReviewLevelProps
import cafe.rdcafe.core.model.RDLevel
import cafe.rdcafe.core.state.LevelSearchController
import cafe.rdcafe.core.state.SearchFilters
import cafe.rdcafe.core.state.SearchState
import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.LoadError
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

class SimpleViewModelFactory(
    private val create: () -> ViewModel,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = create() as T
}

// ---------------------------------------------------------------------------
// Home
// ---------------------------------------------------------------------------

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Error(val error: LoadError) : HomeUiState
    data class Ready(val blend: RDLevel?) : HomeUiState
}

class HomeViewModel(
    private val client: RhythmCafeClient,
) : ViewModel() {
    private val _state = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = HomeUiState.Loading
            try {
                _state.value = HomeUiState.Ready(client.levels.todaysBlend())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.value = HomeUiState.Error(e.toLoadError())
            }
        }
    }

    fun refresh() {
        if (_refreshing.value) return
        viewModelScope.launch {
            _refreshing.value = true
            try {
                val blend = client.levels.todaysBlend()
                _state.value = HomeUiState.Ready(blend)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                if (_state.value is HomeUiState.Ready) {
                    _events.trySend(UiEvent.Error(error = e.toLoadError()))
                } else {
                    _state.value = HomeUiState.Error(e.toLoadError())
                }
            } finally {
                _refreshing.value = false
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Search
// ---------------------------------------------------------------------------

class SearchViewModel(
    private val client: RhythmCafeClient,
) : ViewModel() {
    private val controller = LevelSearchController(client.levels, viewModelScope, perPage = 20)
    val state: StateFlow<SearchState> = controller.state

    init {
        controller.search()
    }

    fun updateQuery(query: String) {
        controller.updateQuery(query)
    }

    fun search() {
        controller.search()
    }

    fun applyFilters(difficulties: Set<Int>, tags: List<String>) {
        controller.updateFilters {
            SearchFilters(
                difficulty = difficulties,
                tagsAll = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
            )
        }
        controller.search()
    }

    fun clearFilterSelection() {
        controller.updateFilters {
            it.copy(difficulty = emptySet(), tagsAll = emptyList(), tagsAny = emptyList())
        }
        controller.search()
    }

    fun refresh() {
        controller.refresh()
    }

    fun loadMore() {
        controller.loadMore()
    }

    fun searchByTag(tag: String) {
        if (tag.isBlank()) return
        controller.updateQuery("")
        controller.updateFilters { SearchFilters(tagsAll = listOf(tag)) }
        controller.search()
    }

    fun clearFilters() {
        controller.updateQuery("")
        controller.updateFilters { SearchFilters() }
        controller.search()
    }

    override fun onCleared() {
        controller.close()
        super.onCleared()
    }
}

// ---------------------------------------------------------------------------
// Level detail
// ---------------------------------------------------------------------------

sealed interface LevelDetailUiState {
    data object Loading : LevelDetailUiState
    data class Error(val error: LoadError) : LevelDetailUiState
    data class Ready(val props: LevelViewProps) : LevelDetailUiState
}

class LevelDetailViewModel(
    private val client: RhythmCafeClient,
    private val levelId: String,
) : ViewModel() {
    private val _state = MutableStateFlow<LevelDetailUiState>(LevelDetailUiState.Loading)
    val state: StateFlow<LevelDetailUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = LevelDetailUiState.Loading
            try {
                when (val result = client.levels.levelView(levelId)) {
                    is BridgeResult.Render -> _state.value = LevelDetailUiState.Ready(result.props)
                    is BridgeResult.Redirect -> _state.value = LevelDetailUiState.Error(LoadError.NotFound)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.value = LevelDetailUiState.Error(e.toLoadError())
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Account
// ---------------------------------------------------------------------------

sealed interface AccountUiState {
    data object Loading : AccountUiState
    data object Anonymous : AccountUiState
    data class Error(val error: LoadError) : AccountUiState
    data class Authenticated(val user: BridgeUser) : AccountUiState
}

sealed interface GroupsUiState {
    data object Loading : GroupsUiState
    data class Error(val error: LoadError) : GroupsUiState
    data class Ready(val clubs: List<ClubMembership>) : GroupsUiState
}

class AccountViewModel(
    private val client: RhythmCafeClient,
) : ViewModel() {
    private val _state = MutableStateFlow<AccountUiState>(AccountUiState.Loading)
    val state: StateFlow<AccountUiState> = _state.asStateFlow()

    private val _groups = MutableStateFlow<GroupsUiState>(GroupsUiState.Loading)
    val groups: StateFlow<GroupsUiState> = _groups.asStateFlow()

    private var groupsJob: Job? = null

    init {
        viewModelScope.launch {
            client.account.user.collect { user ->
                if (user?.authenticated == true) {
                    val alreadySame = (_state.value as? AccountUiState.Authenticated)?.user?.id == user.id
                    _state.value = AccountUiState.Authenticated(user)
                    if (!alreadySame) loadGroups()
                }
            }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = AccountUiState.Loading
            _groups.value = GroupsUiState.Loading
            try {
                when (val result = client.account.refreshProfile()) {
                    is BridgeResult.Render -> {
                        val user = result.context?.user
                        if (user?.authenticated == true) {
                            val alreadySame =
                                (_state.value as? AccountUiState.Authenticated)?.user?.id == user.id
                            _state.value = AccountUiState.Authenticated(user)
                            if (!alreadySame) loadGroups()
                        } else {
                            _state.value = AccountUiState.Anonymous
                            _groups.value = GroupsUiState.Ready(emptyList())
                        }
                    }

                    is BridgeResult.Redirect -> {
                        _state.value = AccountUiState.Anonymous
                        _groups.value = GroupsUiState.Ready(emptyList())
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.value = AccountUiState.Error(e.toLoadError())
            }
        }
    }

    private fun loadGroups() {
        groupsJob?.cancel()
        groupsJob = viewModelScope.launch {
            _groups.value = GroupsUiState.Loading
            try {
                when (val result = client.account.myGroups()) {
                    is BridgeResult.Render -> _groups.value = GroupsUiState.Ready(result.props.clubs)
                    is BridgeResult.Redirect -> _groups.value = GroupsUiState.Ready(emptyList())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _groups.value = GroupsUiState.Error(e.toLoadError())
            }
        }
    }

    fun retryGroups() {
        loadGroups()
    }

    fun logout() {
        viewModelScope.launch {
            try {
                client.account.logout()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // Local credentials are cleared in AccountRepository.logout regardless.
            } finally {
                _state.value = AccountUiState.Anonymous
                _groups.value = GroupsUiState.Ready(emptyList())
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Login
// ---------------------------------------------------------------------------

sealed interface LoginUiState {
    data object Preparing : LoginUiState
    data class Error(val error: LoadError? = null) : LoginUiState
    data class Authorize(val url: String, val cookieHeader: String?) : LoginUiState
    data class PageError(val message: String) : LoginUiState
    data object Success : LoginUiState
}

class LoginViewModel(
    private val client: RhythmCafeClient,
) : ViewModel() {
    private val _state = MutableStateFlow<LoginUiState>(LoginUiState.Preparing)
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    private var completing = false

    init {
        start()
    }

    fun start() {
        viewModelScope.launch {
            completing = false
            _state.value = LoginUiState.Preparing
            try {
                when (val result = client.account.startDiscordLogin(null)) {
                    is DiscordLoginStart.Authorize -> _state.value = LoginUiState.Authorize(
                        result.url,
                        client.account.loginCookieHeader(),
                    )
                    is DiscordLoginStart.AlreadyAuthenticated -> completeWithCookies(null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.value = LoginUiState.Error(e.toLoadError())
            }
        }
    }

    fun onWebPageError(message: String) {
        if (_state.value is LoginUiState.Success || completing) return
        _state.value = LoginUiState.PageError(message)
    }

    fun onWebPageFinished(url: String, cookieHeader: String?) {
        if (_state.value is LoginUiState.Success || completing) return
        if (url.startsWith("https://rhythm.cafe") && cookieHeader?.contains("sessionid=") == true) {
            completing = true
            completeWithCookies(cookieHeader)
        }
    }

    private fun completeWithCookies(cookieHeader: String?) {
        viewModelScope.launch {
            completing = true
            try {
                if (cookieHeader != null) {
                    val cookies = cookieHeader.split("; ")
                        .filter { it.contains('=') }
                        .map { "$it; Path=/" }
                    client.account.captureCookies(cookies)
                }
                val result = client.account.refreshProfile()
                val user = (result as? BridgeResult.Render)?.context?.user
                if (user?.authenticated == true) {
                    _state.value = LoginUiState.Success
                    _events.send(UiEvent.Message(R.string.login_success))
                } else {
                    completing = false
                    _state.value = LoginUiState.Error()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                completing = false
                _state.value = LoginUiState.Error(e.toLoadError())
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Groups
// ---------------------------------------------------------------------------

data class GroupMembersUiState(
    val loading: Boolean = true,
    val error: LoadError? = null,
    val clubName: String = "",
    val canEdit: Boolean = false,
    val members: List<MembershipEntry> = emptyList(),
    val canAdd: Boolean = false,
)

class GroupMembersViewModel(
    private val client: RhythmCafeClient,
    private val clubId: String,
) : ViewModel() {
    private val _state = MutableStateFlow(GroupMembersUiState())
    val state: StateFlow<GroupMembersUiState> = _state.asStateFlow()

    private val _inviteCode = MutableStateFlow<String?>(null)
    val inviteCode: StateFlow<String?> = _inviteCode.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val settings = client.groups.settings(clubId)
                val members = client.groups.members(clubId)
                if (settings is BridgeResult.Render && members is BridgeResult.Render) {
                    _state.value = GroupMembersUiState(
                        loading = false,
                        clubName = settings.props.club.name,
                        canEdit = settings.props.canEdit,
                        members = members.props.memberships,
                        canAdd = members.props.canAdd,
                    )
                } else {
                    _state.update { it.copy(loading = false, error = LoadError.Forbidden) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.update { it.copy(loading = false, error = e.toLoadError()) }
            }
        }
    }

    fun createInvite(role: ClubRole) {
        viewModelScope.launch {
            try {
                when (val result = client.groups.createInvite(clubId, role)) {
                    is BridgeResult.Redirect -> {
                        val code = client.groups.inviteCodeFromRedirect(result.path)
                        if (code != null) {
                            _inviteCode.value = code
                        } else {
                            _events.send(UiEvent.Error(R.string.group_invite_failed, LoadError.Other("")))
                        }
                    }

                    is BridgeResult.Render -> {
                        _events.send(UiEvent.Error(R.string.group_invite_failed, LoadError.Other("")))
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _events.send(UiEvent.Error(R.string.group_invite_failed, e.toLoadError()))
            }
        }
    }

    fun clearInvite() {
        _inviteCode.value = null
    }
}

// ---------------------------------------------------------------------------
// Peer review
// ---------------------------------------------------------------------------

sealed interface PeerReviewUiState {
    data object Loading : PeerReviewUiState
    data class Error(val error: LoadError) : PeerReviewUiState
    data class Ready(val levels: List<RDLevel>) : PeerReviewUiState
}

class PeerReviewViewModel(
    private val client: RhythmCafeClient,
) : ViewModel() {
    private val _state = MutableStateFlow<PeerReviewUiState>(PeerReviewUiState.Loading)
    val state: StateFlow<PeerReviewUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = PeerReviewUiState.Loading
            try {
                when (val result = client.peerReview.pendingLevels()) {
                    is BridgeResult.Render -> _state.value = PeerReviewUiState.Ready(result.props.levels)
                    is BridgeResult.Redirect -> _state.value = PeerReviewUiState.Error(LoadError.Forbidden)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.value = PeerReviewUiState.Error(e.toLoadError())
            }
        }
    }
}

sealed interface PeerReviewDetailUiState {
    data object Loading : PeerReviewDetailUiState
    data class Error(val error: LoadError) : PeerReviewDetailUiState
    data class Ready(val props: PeerReviewLevelProps) : PeerReviewDetailUiState
}

class PeerReviewDetailViewModel(
    private val client: RhythmCafeClient,
    private val levelId: String,
) : ViewModel() {
    private val _state = MutableStateFlow<PeerReviewDetailUiState>(PeerReviewDetailUiState.Loading)
    val state: StateFlow<PeerReviewDetailUiState> = _state.asStateFlow()

    private val _submitting = MutableStateFlow(false)
    val submitting: StateFlow<Boolean> = _submitting.asStateFlow()

    private val _events = Channel<UiEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.value = PeerReviewDetailUiState.Loading
            try {
                when (val result = client.peerReview.level(levelId)) {
                    is BridgeResult.Render -> _state.value = PeerReviewDetailUiState.Ready(result.props)
                    is BridgeResult.Redirect -> _state.value = PeerReviewDetailUiState.Error(LoadError.Forbidden)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _state.value = PeerReviewDetailUiState.Error(e.toLoadError())
            }
        }
    }

    fun submit(approvalIntent: Int, publicComment: String, privateComment: String) {
        if (_submitting.value) return
        viewModelScope.launch {
            _submitting.value = true
            try {
                when (val result = client.peerReview.submit(levelId, approvalIntent, publicComment, privateComment)) {
                    is BridgeResult.Render -> {
                        _state.value = PeerReviewDetailUiState.Ready(result.props)
                        _events.send(UiEvent.Message(R.string.peer_review_submitted))
                    }

                    is BridgeResult.Redirect -> {
                        _events.send(UiEvent.Message(R.string.peer_review_submitted))
                        load()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                _events.send(UiEvent.Error(R.string.peer_review_submit_failed, e.toLoadError()))
            } finally {
                _submitting.value = false
            }
        }
    }
}
