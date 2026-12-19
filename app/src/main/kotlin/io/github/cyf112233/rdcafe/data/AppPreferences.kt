package io.github.cyf112233.rdcafe.data

import android.content.SharedPreferences
import cafe.rdcafe.core.auth.KeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class AppAppearance(val storageValue: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    ;

    companion object {
        fun fromStorage(value: String?): AppAppearance =
            entries.firstOrNull { it.storageValue == value } ?: SYSTEM
    }
}

enum class DesignScheme(val storageValue: String) {
    MIUI("miui"),
    MOCHI("mochi"),
    IOS("ios"),
    ;

    companion object {
        fun fromStorage(value: String?): DesignScheme =
            entries.firstOrNull { it.storageValue == value } ?: MIUI
    }
}

data class AppearancePreferences(
    val appearance: AppAppearance = AppAppearance.SYSTEM,
    val monet: Boolean = false,
    val designScheme: DesignScheme = DesignScheme.MIUI,
)

class AppPreferences(
    private val prefs: SharedPreferences,
) {
    private val _appearance = MutableStateFlow(
        AppearancePreferences(
            appearance = AppAppearance.fromStorage(prefs.getString(KEY_APPEARANCE, null)),
            monet = prefs.getBoolean(KEY_MONET, false),
            designScheme = DesignScheme.fromStorage(prefs.getString(KEY_DESIGN_SCHEME, null)),
        ),
    )
    val appearance: StateFlow<AppearancePreferences> = _appearance.asStateFlow()

    fun setAppearance(value: AppAppearance) {
        prefs.edit().putString(KEY_APPEARANCE, value.storageValue).apply()
        _appearance.update { it.copy(appearance = value) }
    }

    fun setMonet(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MONET, enabled).apply()
        _appearance.update { it.copy(monet = enabled) }
    }

    fun setDesignScheme(value: DesignScheme) {
        prefs.edit().putString(KEY_DESIGN_SCHEME, value.storageValue).apply()
        _appearance.update { it.copy(designScheme = value) }
    }

    companion object {
        private const val KEY_APPEARANCE = "appearance"
        private const val KEY_MONET = "monet"
        private const val KEY_DESIGN_SCHEME = "design_scheme"
    }
}

class SharedPrefsKeyValueStore(
    private val prefs: SharedPreferences,
) : KeyValueStore {
    override fun getString(key: String): String? = prefs.getString(key, null)

    override fun putString(key: String, value: String?) {
        prefs.edit().apply {
            if (value == null) remove(key) else putString(key, value)
        }.apply()
    }
}
