package cafe.rdcafe.core.auth

interface AuthStore {
    var sessionId: String?
    var csrfToken: String?
    var apiKey: String?

    fun clearSession() {
        sessionId = null
    }

    fun clearAll() {
        sessionId = null
        csrfToken = null
        apiKey = null
    }
}

class InMemoryAuthStore(
    sessionId: String? = null,
    csrfToken: String? = null,
    apiKey: String? = null,
) : AuthStore {
    override var sessionId: String? = sessionId
    override var csrfToken: String? = csrfToken
    override var apiKey: String? = apiKey
}

interface KeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String?)
}

class InMemoryKeyValueStore : KeyValueStore {
    private val values = mutableMapOf<String, String>()
    override fun getString(key: String): String? = values[key]
    override fun putString(key: String, value: String?) {
        if (value == null) values.remove(key) else values[key] = value
    }
}

/** Persistent [AuthStore] backed by a small key/value abstraction (e.g. SharedPreferences on Android). */
class PersistentAuthStore(private val store: KeyValueStore) : AuthStore {
    override var sessionId: String?
        get() = store.getString(KEY_SESSION_ID)
        set(value) = store.putString(KEY_SESSION_ID, value)

    override var csrfToken: String?
        get() = store.getString(KEY_CSRF_TOKEN)
        set(value) = store.putString(KEY_CSRF_TOKEN, value)

    override var apiKey: String?
        get() = store.getString(KEY_API_KEY)
        set(value) = store.putString(KEY_API_KEY, value)

    companion object {
        private const val KEY_SESSION_ID = "session_id"
        private const val KEY_CSRF_TOKEN = "csrf_token"
        private const val KEY_API_KEY = "api_key"
    }
}
