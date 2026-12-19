package cafe.rdcafe.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
data class BridgeMessage(
    val level: String = "info",
    val html: String = "",
)

@Serializable
data class BridgeUser(
    val authenticated: Boolean = false,
    val id: String? = null,
    val displayName: String? = null,
    val avatarURL: String? = null,
    @SerialName("theme_preference") val themePreference: String = "light",
    @SerialName("default_pr_preference") val defaultPrPreference: String = "approved",
    @SerialName("is_superuser") val isSuperuser: Boolean = false,
    @SerialName("is_peer_reviewer") val isPeerReviewer: Boolean = false,
    @SerialName("show_rddirect") val showRdDirect: Boolean = false,
    @SerialName("rd_launch_url") val rdLaunchUrl: String = "",
)

@Serializable
data class BridgeContext(
    @SerialName("csrf_token") val csrfToken: String = "",
    val user: BridgeUser = BridgeUser(),
    val flags: Map<String, JsonElement> = emptyMap(),
)

@Serializable
data class BridgeMetadata(
    val title: String = "",
    val og: JsonObject? = null,
)

@Serializable
data class BridgeEnvelope(
    val action: String,
    val view: String? = null,
    val overlay: Boolean = false,
    val metadata: BridgeMetadata? = null,
    val props: JsonElement? = null,
    val path: String? = null,
    val context: BridgeContext? = null,
    val messages: List<BridgeMessage> = emptyList(),
)

@Serializable
class EmptyProps
