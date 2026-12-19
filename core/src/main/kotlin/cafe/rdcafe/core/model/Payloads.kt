package cafe.rdcafe.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class LevelPayload(
    val artist: String,
    @SerialName("artist_tokens") val artistTokens: List<String>,
    val song: String,
    val description: String,
    val hue: Double,
    val authors: List<String>,
    @SerialName("max_bpm") val maxBpm: Int,
    @SerialName("min_bpm") val minBpm: Int,
    val difficulty: Int,
    @SerialName("single_player") val singlePlayer: Boolean,
    @SerialName("two_player") val twoPlayer: Boolean,
    val tags: List<String>,
    @SerialName("has_classics") val hasClassics: Boolean,
    @SerialName("has_oneshots") val hasOneshots: Boolean,
    @SerialName("has_squareshots") val hasSquareshots: Boolean,
    @SerialName("has_freezeshots") val hasFreezeshots: Boolean,
    @SerialName("has_burnshots") val hasBurnshots: Boolean,
    @SerialName("has_holdshots") val hasHoldshots: Boolean,
    @SerialName("has_triangleshots") val hasTriangleshots: Boolean,
    @SerialName("has_skipshots") val hasSkipshots: Boolean,
    @SerialName("has_subdivs") val hasSubdivs: Boolean,
    @SerialName("has_synco") val hasSynco: Boolean,
    @SerialName("has_freetimes") val hasFreetimes: Boolean,
    @SerialName("has_holds") val hasHolds: Boolean,
    @SerialName("has_window_dance") val hasWindowDance: Boolean,
    @SerialName("has_rdcode") val hasRdcode: Boolean,
    @SerialName("has_cpu_rows") val hasCpuRows: Boolean,
    @SerialName("total_hits_approx") val totalHitsApprox: Int,
    @SerialName("song_alt") val songAlt: String,
    @SerialName("is_private") val isPrivate: Boolean = false,
) {
    /** Client-side mirror of the msgspec validation described in API.md §8.1. */
    fun validate(): List<String> {
        val errors = mutableListOf<String>()
        if (artist.isBlank()) errors += "artist is required"
        if (artistTokens.isEmpty()) errors += "artist_tokens must contain at least one entry"
        if (song.isEmpty()) errors += "song must contain at least one character"
        if (description.isBlank()) errors += "description is required"
        if (!hue.isFinite() || hue < 0.0 || hue > 1.0) errors += "hue must be between 0.0 and 1.0"
        if (authors.isEmpty()) errors += "authors must contain at least one entry"
        if (minBpm < 0) errors += "min_bpm must not be negative"
        if (maxBpm < 0) errors += "max_bpm must not be negative"
        if (maxBpm < minBpm) errors += "max_bpm must be greater than or equal to min_bpm"
        if (difficulty !in 0..3) errors += "difficulty must be between 0 and 3"
        if (totalHitsApprox < 0) errors += "total_hits_approx must not be negative"
        return errors
    }

    fun toFormFields(json: Json): List<Pair<String, String>> =
        listOf("prefill" to json.encodeToString(serializer(), this))

    companion object {
        fun fromLevel(level: RDLevel): LevelPayload = level.toPayload()
    }
}

data class SettingsForm(
    val displayName: String = "",
    val themePreference: ThemePreference = ThemePreference.LIGHT,
    val defaultPrPreference: DefaultPrPreference = DefaultPrPreference.APPROVED,
    val showRdDirect: Boolean = false,
    val rdLaunchUrl: String = "",
) {
    fun validate(): List<String> {
        val errors = mutableListOf<String>()
        if (displayName.length > 150) errors += "display_name must be at most 150 characters"
        if (rdLaunchUrl.length > 200) errors += "rd_launch_url must be at most 200 characters"
        return errors
    }

    /**
     * The endpoint uses a full ModelForm: fields that are absent are reset, so every
     * text/enum field is always sent. The checkbox is only sent when true.
     */
    fun toFormFields(): List<Pair<String, String>> = buildList {
        add("display_name" to displayName)
        add("theme_preference" to themePreference.param)
        add("default_pr_preference" to defaultPrPreference.param)
        if (showRdDirect) add("show_rddirect" to "on")
        add("rd_launch_url" to rdLaunchUrl)
    }

    companion object {
        fun fromUser(user: BridgeUser): SettingsForm = SettingsForm(
            displayName = user.displayName.orEmpty(),
            themePreference = ThemePreference.entries.firstOrNull { it.param == user.themePreference }
                ?: ThemePreference.LIGHT,
            defaultPrPreference = DefaultPrPreference.entries.firstOrNull { it.param == user.defaultPrPreference }
                ?: DefaultPrPreference.APPROVED,
            showRdDirect = user.showRdDirect,
            rdLaunchUrl = user.rdLaunchUrl,
        )
    }
}

data class BlendConfigForm(
    val webhookUrls: String = "",
    val jsonataScript: String = "",
    val paused: Boolean = false,
    val reportingWebhookUrl: String = "",
) {
    fun toFormFields(): List<Pair<String, String>> = buildList {
        add("webhook_urls" to webhookUrls)
        add("jsonata_script" to jsonataScript)
        if (paused) add("paused" to "on")
        add("reporting_webhook_url" to reportingWebhookUrl)
    }

    companion object {
        fun fromConfig(config: BlendConfiguration): BlendConfigForm = BlendConfigForm(
            webhookUrls = config.webhookUrls,
            jsonataScript = config.jsonataScript,
            paused = config.paused,
            reportingWebhookUrl = config.reportingWebhookUrl,
        )
    }
}
