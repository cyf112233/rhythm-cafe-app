package cafe.rdcafe.core.repo

import cafe.rdcafe.core.api.BridgeResult
import cafe.rdcafe.core.api.RhythmCafeApi
import cafe.rdcafe.core.model.BlendConfigForm
import cafe.rdcafe.core.model.BlendConfigProps
import cafe.rdcafe.core.model.BlendPoolProps
import cafe.rdcafe.core.model.BlendPoolsProps
import cafe.rdcafe.core.model.BlendScheduleProps
import cafe.rdcafe.core.model.EmptyProps
import cafe.rdcafe.core.model.WeightingSystem

class DailyBlendRepository(
    private val api: RhythmCafeApi,
) {
    suspend fun home(): BridgeResult<EmptyProps> = api.blendHome()

    suspend fun config(): BridgeResult<BlendConfigProps> = api.blendConfig()

    suspend fun updateConfig(form: BlendConfigForm): BridgeResult<EmptyProps> =
        api.updateBlendConfig(form)

    suspend fun pools(): BridgeResult<BlendPoolsProps> = api.randomPools()

    suspend fun createPool(name: String): BridgeResult<BlendPoolsProps> = api.createRandomPool(name)

    suspend fun pool(poolId: String): BridgeResult<BlendPoolProps> = api.randomPool(poolId)

    suspend fun addLevel(poolId: String, levelId: String): BridgeResult<BlendPoolProps> =
        api.addLevelToPool(poolId, levelId)

    suspend fun removeLevel(poolId: String, levelId: String): BridgeResult<BlendPoolProps> =
        api.removeLevelFromPool(poolId, levelId)

    suspend fun setTickets(poolId: String, levelId: String, tickets: Int): BridgeResult<BlendPoolProps> =
        api.setPoolTickets(poolId, levelId, tickets)

    suspend fun editPool(
        poolId: String,
        name: String,
        weightingSystem: WeightingSystem,
    ): BridgeResult<EmptyProps> = api.editRandomPool(poolId, name, weightingSystem)

    suspend fun deletePool(poolId: String): BridgeResult<EmptyProps> = api.deleteRandomPool(poolId)

    suspend fun schedule(year: Int? = null, month: Int? = null): BridgeResult<BlendScheduleProps> =
        api.blendSchedule(year, month)

    suspend fun setSchedule(
        featuredDate: String,
        levelOrPoolId: String,
        year: Int? = null,
        month: Int? = null,
    ): BridgeResult<BlendScheduleProps> =
        api.setBlendSchedule(featuredDate, levelOrPoolId, year, month)

    suspend fun blendNow(): BridgeResult<EmptyProps> = api.blendNow()
}
