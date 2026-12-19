package cafe.rdcafe.core.repo

import cafe.rdcafe.core.api.BridgeResult
import cafe.rdcafe.core.api.RhythmCafeApi
import cafe.rdcafe.core.model.ApprovalStatus
import cafe.rdcafe.core.model.EmptyProps
import cafe.rdcafe.core.model.MakeWebhookProps
import cafe.rdcafe.core.model.PeerReviewLevelProps
import cafe.rdcafe.core.model.PeerReviewListProps

class PeerReviewRepository(
    private val api: RhythmCafeApi,
) {
    suspend fun pendingLevels(): BridgeResult<PeerReviewListProps> = api.peerReviewLevels()

    suspend fun config(): BridgeResult<PeerReviewListProps> = api.peerReviewConfig()

    suspend fun level(levelId: String): BridgeResult<PeerReviewLevelProps> = api.peerReviewLevel(levelId)

    suspend fun submit(
        levelId: String,
        approvalIntent: Int,
        publicComment: String? = null,
        privateComment: String? = null,
    ): BridgeResult<PeerReviewLevelProps> =
        api.submitPeerReview(levelId, approvalIntent, publicComment, privateComment)

    suspend fun approve(levelId: String, publicComment: String? = null, privateComment: String? = null) =
        submit(levelId, ApprovalStatus.APPROVED_VALUE, publicComment, privateComment)

    suspend fun reject(levelId: String, publicComment: String? = null, privateComment: String? = null) =
        submit(levelId, -1, publicComment, privateComment)

    suspend fun leavePending(levelId: String, publicComment: String? = null, privateComment: String? = null) =
        submit(levelId, 0, publicComment, privateComment)

    suspend fun webhookInfo(): BridgeResult<MakeWebhookProps> = api.makeWebhookInfo()

    suspend fun makeEncryptedWebhook(webhookUrl: String): BridgeResult<MakeWebhookProps> =
        api.makeEncryptedWebhook(webhookUrl)

    suspend fun pharmacy(): BridgeResult<EmptyProps> = api.pharmacy()

    suspend fun bulkTransfer(levelIds: List<String>, userId: String): BridgeResult<EmptyProps> =
        api.bulkTransfer(levelIds, userId)

    suspend fun bulkTransferRaw(levelIdsText: String, userId: String): BridgeResult<EmptyProps> =
        api.bulkTransferRaw(levelIdsText, userId)
}
