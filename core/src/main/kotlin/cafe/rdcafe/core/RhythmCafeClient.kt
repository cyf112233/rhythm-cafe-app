package cafe.rdcafe.core

import cafe.rdcafe.core.api.BridgeClient
import cafe.rdcafe.core.api.DefaultJson
import cafe.rdcafe.core.api.RhythmCafeApi
import cafe.rdcafe.core.auth.AuthStore
import cafe.rdcafe.core.auth.InMemoryAuthStore
import cafe.rdcafe.core.http.HttpEngine
import cafe.rdcafe.core.http.OkHttpEngine
import cafe.rdcafe.core.repo.AccountRepository
import cafe.rdcafe.core.repo.DailyBlendRepository
import cafe.rdcafe.core.repo.GroupRepository
import cafe.rdcafe.core.repo.LevelRepository
import cafe.rdcafe.core.repo.PeerReviewRepository
import kotlinx.serialization.json.Json

/** Convenience composition root wiring the API and repositories together. */
class RhythmCafeClient(
    val api: RhythmCafeApi,
    val levels: LevelRepository,
    val account: AccountRepository,
    val groups: GroupRepository,
    val peerReview: PeerReviewRepository,
    val dailyBlend: DailyBlendRepository,
) {
    companion object {
        fun create(
            baseUrl: String = BridgeClient.DEFAULT_BASE_URL,
            engine: HttpEngine = OkHttpEngine(),
            authStore: AuthStore = InMemoryAuthStore(),
            json: Json = DefaultJson,
        ): RhythmCafeClient {
            val bridge = BridgeClient(
                baseUrl = baseUrl,
                engine = engine,
                authStore = authStore,
                json = json,
            )
            val api = RhythmCafeApi(bridge = bridge, engine = engine, baseUrl = baseUrl, json = json)
            return RhythmCafeClient(
                api = api,
                levels = LevelRepository(api),
                account = AccountRepository(api, authStore),
                groups = GroupRepository(api),
                peerReview = PeerReviewRepository(api),
                dailyBlend = DailyBlendRepository(api),
            )
        }
    }
}
