package cafe.rdcafe.core.repo

import cafe.rdcafe.core.api.BridgeClient
import cafe.rdcafe.core.api.BridgeResult
import cafe.rdcafe.core.api.DiscordLoginStart
import cafe.rdcafe.core.api.RhythmCafeApi
import cafe.rdcafe.core.auth.AuthStore
import cafe.rdcafe.core.http.HttpUtil
import cafe.rdcafe.core.model.ApiKeyProps
import cafe.rdcafe.core.model.BridgeUser
import cafe.rdcafe.core.model.DeleteAccountProps
import cafe.rdcafe.core.model.DeleteLevelHandling
import cafe.rdcafe.core.model.EmptyProps
import cafe.rdcafe.core.model.GroupsProps
import cafe.rdcafe.core.model.SettingsForm
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AccountRepository(
    private val api: RhythmCafeApi,
    private val authStore: AuthStore = api.bridge.authStore,
) {
    private val _user = MutableStateFlow<BridgeUser?>(null)
    val user: StateFlow<BridgeUser?> = _user.asStateFlow()

    val isAuthenticated: Boolean
        get() = _user.value?.authenticated == true

    val hasApiKey: Boolean
        get() = !authStore.apiKey.isNullOrBlank()

    private fun <T> updateUser(result: BridgeResult<T>): BridgeResult<T> {
        if (result is BridgeResult.Render) {
            result.context?.user?.let { _user.value = it }
        }
        return result
    }

    suspend fun refreshProfile(): BridgeResult<EmptyProps> =
        updateUser(api.profile())

    suspend fun getSettings(): BridgeResult<EmptyProps> =
        updateUser(api.getSettings())

    suspend fun updateSettings(form: SettingsForm): BridgeResult<EmptyProps> =
        updateUser(api.updateSettings(form))

    suspend fun myGroups(): BridgeResult<GroupsProps> =
        updateUser(api.myGroups())

    suspend fun myLevels(): BridgeResult<EmptyProps> =
        updateUser(api.myLevels())

    suspend fun apiKeyStatus(): BridgeResult<ApiKeyProps> =
        updateUser(api.apiKeyStatus())

    suspend fun generateApiKey(): BridgeResult<ApiKeyProps> =
        updateUser(api.generateApiKey())

    suspend fun deleteAccountInfo(): BridgeResult<DeleteAccountProps> =
        updateUser(api.deleteAccountInfo())

    suspend fun deleteAccount(handling: DeleteLevelHandling): BridgeResult<DeleteAccountProps> {
        val result = updateUser(api.deleteAccount(handling))
        if (result is BridgeResult.Redirect) {
            authStore.clearAll()
            _user.value = null
        }
        return result
    }

    suspend fun startDiscordLogin(next: String? = null): DiscordLoginStart =
        api.startDiscordLogin(next)

    /** Cookie header for the pending OAuth session, used to seed the login WebView. */
    fun loginCookieHeader(): String? = HttpUtil.buildCookieHeader(
        mapOf(
            "sessionid" to authStore.sessionId.orEmpty(),
            "csrftoken" to authStore.csrfToken.orEmpty(),
        ),
    )

    /** Call with `Set-Cookie` values captured from the OAuth callback WebView redirect. */
    fun captureCookies(setCookieHeaders: List<String>) {
        api.bridge.captureCookies(setCookieHeaders)
    }

    suspend fun logout() {
        try {
            api.logout()
        } finally {
            authStore.clearAll()
            _user.value = null
        }
    }

    fun clearApiKey() {
        authStore.apiKey = null
    }

    fun setSession(sessionId: String?, csrfToken: String? = authStore.csrfToken) {
        authStore.sessionId = sessionId
        authStore.csrfToken = csrfToken
    }
}
