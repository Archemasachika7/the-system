package com.thesystem.core.data.repository

import com.thesystem.core.data.local.dao.*
import com.thesystem.core.data.local.entities.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID
import javax.inject.Inject

// ─────────────────────────────────────────────────────────────────────────────
// RESULT WRAPPER — every repo call returns this, never throws to ViewModel
// ─────────────────────────────────────────────────────────────────────────────

sealed class SystemResult<out T> {
    data class Success<T>(val data: T) : SystemResult<T>()
    data class Error(val message: String, val cause: Throwable? = null) : SystemResult<Nothing>()
    object Loading : SystemResult<Nothing>()
}

// ─────────────────────────────────────────────────────────────────────────────
// HUNTER REPOSITORY
// ─────────────────────────────────────────────────────────────────────────────

interface HunterRepository {
    fun observeHunter(id: String): Flow<HunterEntity?>
    suspend fun getByFirebaseUid(uid: String): HunterEntity?
    suspend fun createHunter(hunter: HunterEntity): SystemResult<Unit>
    suspend fun updateProfile(
        id: String,
        displayName: String,
        bio: String,
        avatarUrl: String?,
        title: String
    ): SystemResult<Unit>
    suspend fun updateAvatar(id: String, url: String): SystemResult<Unit>
    suspend fun addXp(id: String, amount: Int): SystemResult<Unit>
    suspend fun deductHp(id: String, amount: Int): SystemResult<Unit>
    suspend fun updateRank(id: String, rank: HunterRank): SystemResult<Unit>
}

class HunterRepositoryImpl @Inject constructor(
    private val hunterDao: HunterDao,
    private val syncQueueDao: SyncQueueDao
) : HunterRepository {

    override fun observeHunter(id: String): Flow<HunterEntity?> =
        hunterDao.observeHunter(id)

    override suspend fun getByFirebaseUid(uid: String): HunterEntity? =
        hunterDao.getByFirebaseUid(uid)

    override suspend fun createHunter(hunter: HunterEntity): SystemResult<Unit> =
        runCatching {
            hunterDao.upsert(hunter)
            syncQueueDao.enqueue(hunter.toSyncItem(SyncOperation.INSERT))
        }.fold(
            onSuccess = { SystemResult.Success(Unit) },
            onFailure = { SystemResult.Error("Failed to create hunter", it) }
        )

    override suspend fun updateProfile(
        id: String, displayName: String, bio: String,
        avatarUrl: String?, title: String
    ): SystemResult<Unit> = runCatching {
        val current = hunterDao.observeHunter(id)
        hunterDao.upsert(
            hunterDao.getByFirebaseUid(id)!!.copy(
                displayName = displayName,
                bio = bio.take(160),
                avatarUrl = avatarUrl,
                title = title,
                updatedAt = System.currentTimeMillis()
            )
        )
        syncQueueDao.enqueue(
            SyncQueueEntity(
                id = UUID.randomUUID().toString(),
                entityType = "hunter",
                entityId = id,
                operation = SyncOperation.UPDATE,
                payloadJson = """{"displayName":"$displayName","bio":"${bio.take(160)}"}"""
            )
        )
    }.fold(
        onSuccess = { SystemResult.Success(Unit) },
        onFailure = { SystemResult.Error("Failed to update profile", it) }
    )

    override suspend fun updateAvatar(id: String, url: String): SystemResult<Unit> =
        runCatching { hunterDao.updateAvatar(id, url) }
            .fold(
                onSuccess = { SystemResult.Success(Unit) },
                onFailure = { SystemResult.Error("Failed to update avatar", it) }
            )

    override suspend fun addXp(id: String, amount: Int): SystemResult<Unit> =
        runCatching { hunterDao.addXp(id, amount) }
            .fold(
                onSuccess = { SystemResult.Success(Unit) },
                onFailure = { SystemResult.Error("Failed to add XP", it) }
            )

    override suspend fun deductHp(id: String, amount: Int): SystemResult<Unit> =
        runCatching {
            val hunter = hunterDao.getByFirebaseUid(id) ?: return SystemResult.Error("Hunter not found")
            val newHp = maxOf(1, hunter.hp - amount) // HP floor = 1
            hunterDao.updateHp(id, newHp)
        }.fold(
            onSuccess = { SystemResult.Success(Unit) },
            onFailure = { SystemResult.Error("Failed to deduct HP", it) }
        )

    override suspend fun updateRank(id: String, rank: HunterRank): SystemResult<Unit> =
        runCatching { hunterDao.updateRank(id, rank) }
            .fold(
                onSuccess = { SystemResult.Success(Unit) },
                onFailure = { SystemResult.Error("Failed to update rank", it) }
            )
}

// ─────────────────────────────────────────────────────────────────────────────
// QUEST REPOSITORY
// ─────────────────────────────────────────────────────────────────────────────

interface QuestRepository {
    fun observeByStatus(hunterId: String, status: QuestStatus): Flow<List<QuestEntity>>
    fun observeAll(hunterId: String): Flow<List<QuestEntity>>
    suspend fun createQuest(quest: QuestEntity): SystemResult<String>
    suspend fun getById(id: String): QuestEntity?
    suspend fun cancelQuest(id: String): SystemResult<Unit>
}

class QuestRepositoryImpl @Inject constructor(
    private val questDao: QuestDao,
    private val verificationDao: VerificationDao,
    private val syncQueueDao: SyncQueueDao
) : QuestRepository {

    override fun observeByStatus(hunterId: String, status: QuestStatus) =
        questDao.observeByStatus(hunterId, status)

    override fun observeAll(hunterId: String) = questDao.observeAll(hunterId)

    override suspend fun createQuest(quest: QuestEntity): SystemResult<String> =
        runCatching {
            // 1. Insert quest
            questDao.insert(quest)

            // 2. Create linked verification record immediately
            verificationDao.upsert(
                VerificationEntity(
                    id = UUID.randomUUID().toString(),
                    questId = quest.id,
                    method = quest.verificationMethod,
                    status = VerificationStatus.PENDING
                )
            )

            // 3. Enqueue sync
            syncQueueDao.enqueue(quest.toSyncItem(SyncOperation.INSERT))

            quest.id
        }.fold(
            onSuccess = { SystemResult.Success(it) },
            onFailure = { SystemResult.Error("Failed to create quest: ${it.message}", it) }
        )

    override suspend fun getById(id: String) = questDao.getById(id)

    override suspend fun cancelQuest(id: String): SystemResult<Unit> =
        runCatching {
            questDao.updateStatus(id, QuestStatus.FAILED)
            syncQueueDao.enqueue(
                SyncQueueEntity(
                    id = UUID.randomUUID().toString(),
                    entityType = "quest",
                    entityId = id,
                    operation = SyncOperation.UPDATE,
                    payloadJson = """{"status":"FAILED"}"""
                )
            )
        }.fold(
            onSuccess = { SystemResult.Success(Unit) },
            onFailure = { SystemResult.Error("Failed to cancel quest", it) }
        )
}

// ─────────────────────────────────────────────────────────────────────────────
// SKILL TRACK REPOSITORY
// ─────────────────────────────────────────────────────────────────────────────

interface SkillTrackRepository {
    fun observeAll(hunterId: String): Flow<List<SkillTrackEntity>>
    suspend fun initDefaultTracks(hunterId: String): SystemResult<Unit>
    suspend fun addXp(trackId: String, xp: Int, newPct: Float): SystemResult<Unit>
}

class SkillTrackRepositoryImpl @Inject constructor(
    private val skillTrackDao: SkillTrackDao
) : SkillTrackRepository {

    override fun observeAll(hunterId: String) = skillTrackDao.observeAll(hunterId)

    override suspend fun initDefaultTracks(hunterId: String): SystemResult<Unit> =
        runCatching {
            DEFAULT_TRACKS.forEach { (type, name, color, icon) ->
                skillTrackDao.upsert(
                    SkillTrackEntity(
                        id = UUID.randomUUID().toString(),
                        hunterId = hunterId,
                        name = name,
                        type = type,
                        colorHex = color,
                        iconSlug = icon
                    )
                )
            }
        }.fold(
            onSuccess = { SystemResult.Success(Unit) },
            onFailure = { SystemResult.Error("Failed to init tracks", it) }
        )

    override suspend fun addXp(trackId: String, xp: Int, newPct: Float): SystemResult<Unit> =
        runCatching { skillTrackDao.addXp(trackId, xp, newPct) }
            .fold(
                onSuccess = { SystemResult.Success(Unit) },
                onFailure = { SystemResult.Error("Failed to add track XP", it) }
            )

    companion object {
        // (type, display name, color hex, icon slug)
        private val DEFAULT_TRACKS = listOf(
            Track(SkillTrackType.DSA,     "DSA / Codeforces",     "#00D4FF", "code"),
            Track(SkillTrackType.ML,      "Machine Learning",     "#A855F7", "psychology"),
            Track(SkillTrackType.CIVIL,   "Civil Engineering",    "#FBBF24", "engineering"),
            Track(SkillTrackType.YT,      "YT Lectures",          "#F97316", "play_circle"),
            Track(SkillTrackType.PROJECT, "Projects",             "#00FF88", "map")
        )
    }

    private data class Track(
        val type: SkillTrackType,
        val name: String,
        val color: String,
        val icon: String
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// ROADMAP REPOSITORY
// ─────────────────────────────────────────────────────────────────────────────

interface RoadmapRepository {
    fun observeActive(hunterId: String): Flow<List<RoadmapEntity>>
    suspend fun createRoadmap(roadmap: RoadmapEntity): SystemResult<Unit>
}

class RoadmapRepositoryImpl @Inject constructor(
    private val roadmapDao: RoadmapDao
) : RoadmapRepository {
    override fun observeActive(hunterId: String) = roadmapDao.observeActive(hunterId)
    override suspend fun createRoadmap(roadmap: RoadmapEntity): SystemResult<Unit> =
        runCatching { roadmapDao.upsert(roadmap) }
            .fold(
                onSuccess = { SystemResult.Success(Unit) },
                onFailure = { SystemResult.Error("Failed to create roadmap", it) }
            )
}

// ─────────────────────────────────────────────────────────────────────────────
// SEASON REPOSITORY
// ─────────────────────────────────────────────────────────────────────────────

interface SeasonRepository {
    fun observeAll(hunterId: String): Flow<List<SeasonEntity>>
    suspend fun createSeason(season: SeasonEntity): SystemResult<Unit>
    suspend fun closeSeason(id: String, rank: HunterRank, report: String): SystemResult<Unit>
}

class SeasonRepositoryImpl @Inject constructor(
    private val seasonDao: SeasonDao
) : SeasonRepository {
    override fun observeAll(hunterId: String) = seasonDao.observeAll(hunterId)
    override suspend fun createSeason(season: SeasonEntity): SystemResult<Unit> =
        runCatching { seasonDao.upsert(season) }
            .fold({ SystemResult.Success(Unit) }, { SystemResult.Error("Failed", it) })

    override suspend fun closeSeason(id: String, rank: HunterRank, report: String): SystemResult<Unit> =
        runCatching { seasonDao.closeseason(id, rank, report) }
            .fold({ SystemResult.Success(Unit) }, { SystemResult.Error("Failed to close season", it) })
}

// ─────────────────────────────────────────────────────────────────────────────
// VERIFICATION REPOSITORY
// ─────────────────────────────────────────────────────────────────────────────

interface VerificationRepository {
    suspend fun getPending(): List<VerificationEntity>
    suspend fun markVerified(questId: String, extId: String, raw: String): SystemResult<Unit>
    suspend fun recordAttempt(questId: String, status: VerificationStatus): SystemResult<Unit>
}

class VerificationRepositoryImpl @Inject constructor(
    private val verificationDao: VerificationDao
) : VerificationRepository {
    override suspend fun getPending() = verificationDao.getPendingVerifications()

    override suspend fun markVerified(questId: String, extId: String, raw: String): SystemResult<Unit> =
        runCatching { verificationDao.markVerified(questId, extId, raw) }
            .fold({ SystemResult.Success(Unit) }, { SystemResult.Error("Failed", it) })

    override suspend fun recordAttempt(questId: String, status: VerificationStatus): SystemResult<Unit> =
        runCatching { verificationDao.updateStatus(questId, status) }
            .fold({ SystemResult.Success(Unit) }, { SystemResult.Error("Failed", it) })
}

// ─────────────────────────────────────────────────────────────────────────────
// AI EVAL REPOSITORY
// ─────────────────────────────────────────────────────────────────────────────

interface AiEvalRepository {
    fun observeForQuest(questId: String): Flow<List<AiEvalEntity>>
    suspend fun countFailedAttempts(questId: String): Int
    suspend fun saveEval(eval: AiEvalEntity): SystemResult<Unit>
}

class AiEvalRepositoryImpl @Inject constructor(
    private val aiEvalDao: AiEvalDao
) : AiEvalRepository {
    override fun observeForQuest(questId: String) = aiEvalDao.observeByQuest(questId)
    override suspend fun countFailedAttempts(questId: String) = aiEvalDao.countFailedAttempts(questId)
    override suspend fun saveEval(eval: AiEvalEntity): SystemResult<Unit> =
        runCatching { aiEvalDao.insert(eval) }
            .fold({ SystemResult.Success(Unit) }, { SystemResult.Error("Failed to save eval", it) })
}

// ─────────────────────────────────────────────────────────────────────────────
// SESSION REPOSITORY
// ─────────────────────────────────────────────────────────────────────────────

interface SessionRepository {
    suspend fun startSession(session: SessionLogEntity): SystemResult<Unit>
    suspend fun closeSession(id: String, endedAt: Long, durationMs: Long): SystemResult<Unit>
    suspend fun getActiveSession(hunterId: String): SessionLogEntity?
    suspend fun getTotalDurationToday(hunterId: String, dayStartMs: Long): Long
}

class SessionRepositoryImpl @Inject constructor(
    private val sessionLogDao: SessionLogDao,
    private val hunterDao: HunterDao
) : SessionRepository {
    override suspend fun startSession(session: SessionLogEntity): SystemResult<Unit> =
        runCatching { sessionLogDao.insert(session) }
            .fold({ SystemResult.Success(Unit) }, { SystemResult.Error("Failed to start session", it) })

    override suspend fun closeSession(id: String, endedAt: Long, durationMs: Long): SystemResult<Unit> =
        runCatching {
            sessionLogDao.closeSession(id, endedAt, durationMs)
            // Update total playtime on hunter
            val session = sessionLogDao.getActiveSession(id)
            session?.hunterId?.let { hunterDao.addPlaytime(it, durationMs) }
        }.fold({ SystemResult.Success(Unit) }, { SystemResult.Error("Failed to close session", it) })

    override suspend fun getActiveSession(hunterId: String) = sessionLogDao.getActiveSession(hunterId)

    override suspend fun getTotalDurationToday(hunterId: String, dayStartMs: Long): Long =
        sessionLogDao.totalDurationSince(hunterId, dayStartMs) ?: 0L
}

// ─────────────────────────────────────────────────────────────────────────────
// STATS REPOSITORY
// ─────────────────────────────────────────────────────────────────────────────

interface StatsRepository {
    fun observeYearStats(hunterId: String): Flow<List<DailyStatsEntity>>
    suspend fun getForDate(hunterId: String, date: String): DailyStatsEntity?
    suspend fun upsert(stats: DailyStatsEntity): SystemResult<Unit>
    fun observeRecentDebriefs(hunterId: String): Flow<List<DailyDebriefEntity>>
    suspend fun saveDebrief(debrief: DailyDebriefEntity): SystemResult<Unit>
}

class StatsRepositoryImpl @Inject constructor(
    private val dailyStatsDao: DailyStatsDao,
    private val dailyDebriefDao: DailyDebriefDao
) : StatsRepository {
    override fun observeYearStats(hunterId: String) = dailyStatsDao.observeYearStats(hunterId)
    override suspend fun getForDate(hunterId: String, date: String) = dailyStatsDao.getForDate(hunterId, date)
    override suspend fun upsert(stats: DailyStatsEntity): SystemResult<Unit> =
        runCatching { dailyStatsDao.upsert(stats) }
            .fold({ SystemResult.Success(Unit) }, { SystemResult.Error("Failed", it) })

    override fun observeRecentDebriefs(hunterId: String) = dailyDebriefDao.observeRecent(hunterId)
    override suspend fun saveDebrief(debrief: DailyDebriefEntity): SystemResult<Unit> =
        runCatching { dailyDebriefDao.insert(debrief) }
            .fold({ SystemResult.Success(Unit) }, { SystemResult.Error("Failed", it) })
}

// ─────────────────────────────────────────────────────────────────────────────
// NOTIFICATION REPOSITORY
// ─────────────────────────────────────────────────────────────────────────────

interface NotificationRepository {
    fun observeUnread(hunterId: String): Flow<List<NotificationEntity>>
    suspend fun schedule(notification: NotificationEntity): SystemResult<Unit>
    suspend fun markRead(id: String): SystemResult<Unit>
    suspend fun cancelForQuest(questId: String): SystemResult<Unit>
}

class NotificationRepositoryImpl @Inject constructor(
    private val notificationDao: NotificationDao
) : NotificationRepository {
    override fun observeUnread(hunterId: String) = notificationDao.observeUnread(hunterId)
    override suspend fun schedule(notification: NotificationEntity): SystemResult<Unit> =
        runCatching { notificationDao.insert(notification) }
            .fold({ SystemResult.Success(Unit) }, { SystemResult.Error("Failed to schedule notification", it) })

    override suspend fun markRead(id: String): SystemResult<Unit> =
        runCatching { notificationDao.markRead(id) }
            .fold({ SystemResult.Success(Unit) }, { SystemResult.Error("Failed", it) })

    override suspend fun cancelForQuest(questId: String): SystemResult<Unit> =
        runCatching { notificationDao.cancelForQuest(questId) }
            .fold({ SystemResult.Success(Unit) }, { SystemResult.Error("Failed", it) })
}

// ─────────────────────────────────────────────────────────────────────────────
// SYNC REPOSITORY
// ─────────────────────────────────────────────────────────────────────────────

interface SyncRepository {
    suspend fun enqueue(item: SyncQueueEntity): SystemResult<Unit>
    suspend fun getPendingBatch(): List<SyncQueueEntity>
    suspend fun markDone(id: String): SystemResult<Unit>
    suspend fun markFailed(id: String): SystemResult<Unit>
}

class SyncRepositoryImpl @Inject constructor(
    private val syncQueueDao: SyncQueueDao
) : SyncRepository {
    override suspend fun enqueue(item: SyncQueueEntity): SystemResult<Unit> =
        runCatching { syncQueueDao.enqueue(item) }
            .fold({ SystemResult.Success(Unit) }, { SystemResult.Error("Failed to enqueue", it) })

    override suspend fun getPendingBatch() = syncQueueDao.getPendingBatch()

    override suspend fun markDone(id: String): SystemResult<Unit> =
        runCatching { syncQueueDao.updateStatus(id, SyncStatus.DONE) }
            .fold({ SystemResult.Success(Unit) }, { SystemResult.Error("Failed", it) })

    override suspend fun markFailed(id: String): SystemResult<Unit> =
        runCatching { syncQueueDao.updateStatus(id, SyncStatus.FAILED) }
            .fold({ SystemResult.Success(Unit) }, { SystemResult.Error("Failed", it) })
}

// ─────────────────────────────────────────────────────────────────────────────
// EXTENSION: entity → SyncQueueEntity helper
// ─────────────────────────────────────────────────────────────────────────────

private fun HunterEntity.toSyncItem(op: SyncOperation) = SyncQueueEntity(
    id = UUID.randomUUID().toString(),
    entityType = "hunter",
    entityId = id,
    operation = op,
    payloadJson = """{"id":"$id","username":"$username","displayName":"$displayName"}"""
)

private fun QuestEntity.toSyncItem(op: SyncOperation) = SyncQueueEntity(
    id = UUID.randomUUID().toString(),
    entityType = "quest",
    entityId = id,
    operation = op,
    payloadJson = """{"id":"$id","title":"$title","status":"${status.name}","type":"${type.name}"}"""
)
