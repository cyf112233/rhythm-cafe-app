package cafe.rdcafe.core.api

import kotlinx.serialization.json.Json

val DefaultJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
    encodeDefaults = true
}
