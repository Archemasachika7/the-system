package com.thesystem.core.data.local.dao

import androidx.room.*
import com.thesystem.core.data.local.entities.*
import kotlinx.coroutines.flow.Flow

// ─────────────────────────────────────────────
// HUNTER DAO
// ─────────────────────────────────────────────

@Dao
interface HunterDao {
    @Query("SELECT * FROM hunter WHERE id = :id")
    fun observeHunter(id: String): Flow<HunterEntity?>

    @Query("SELECT * FROM hunter WHERE firebaseUid = :uid LIMIT 1")
    suspend fun getByFirebaseUid(uid: String): HunterEntity?

    @Upsert
    suspend fun upsert(hunter: HunterEntity)

    @Query("UPDATE hunter SET hp = :hp, updatedAt = :now WHERE id = :id")
    suspend fun updateHp(id: String, hp: Int, now: Long = System.currentTimeMillis())

    @Query("UPDATE hunter SET xp = xp + :amount, updatedAt = :now WHERE id = :id")
    suspend fun addXp(id: String, amount: Int, now: Long = System.currentTimeMillis())

    @Query("UPDATE hunter SET streak = :streak, bestStreak = :best, updatedAt = :now WHERE id = :id")
    suspend fun updateStreak(id: String, streak: Int, best: Int, now: Long = System.currentTimeMillis())

    @Query("UPDATE hunter SET totalPlaytimeMs = totalPlaytimeMs + :ms WHERE id = :id")
    suspend fun addPlaytime(id: String, ms: Long)

    @Query("UPDATE hunter SET rank = :rank, updatedAt = :now WHERE id = :id")
    suspend fun updateRank(id: String, rank: HunterRank, now: Long = System.currentTimeMillis())

    @Query("UPDATE hunter SET avatarUrl = :url, updatedAt = :now WHERE id = :id")
    suspend fun updateAvatar(id: String, url: String, now: Long = System.currentTimeMillis())
}

// ─────────────────────────────────────────────
// QUEST DAO
// ─────────────────────────────────────────────

@Dao
interface QuestDao {
    @Query("SELECT * FROM quest WHERE hunterId = :hunterId AND status = :status ORDER BY deadlineAt ASC")
    fun observeByStatus(hunterId: String, status: QuestStatus): Flow<List<QuestEntity>>

    @Query("SELECT * FROM quest WHERE hunterId = :hunterId ORDER BY deadlineAt ASC")
    fun observeAll(hunterId: String): Flow<List<QuestEntity>>

    @Query("SELECT * FROM quest WHERE id = :id")
    suspend fun getById(id: String): QuestEntity?

    @Query("SELECT * FROM quest WHERE status = 'ACTIVE' AND deadlineAt < :now")
    suspend fun getBreachedQuests(now: Long = System.currentTimeMillis()): List<QuestEntity>

    @Query("SELECT * FROM quest WHERE status = 'ACTIVE' AND verificationMethod = :method")
    suspend fun getActiveByMethod(method: VerificationMethod): List<QuestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(quest: QuestEntity)

    // Status transitions — ONLY called by workers
    @Query("UPDATE quest SET status = :status, updatedAt = :now WHERE id = :id")
    suspend fun updateStatus(id: String, status: QuestStatus, now: Long = System.currentTimeMillis())

    @Query("UPDATE quest SET status = 'VERIFIED', completedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun markVerified(id: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE quest SET status = 'EXPIRED', updatedAt = :now WHERE id = :id")
    suspend fun markExpired(id: String, now: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM quest WHERE hunterId = :hunterId AND status = 'VERIFIED' AND completedAt >= :since")
    suspend fun countCompletedSince(hunterId: String, since: Long): Int
}

// ─────────────────────────────────────────────
// SKILL_TRACK DAO
// ─────────────────────────────────────────────

@Dao
interface SkillTrackDao {
    @Query("SELECT * FROM skill_track WHERE hunterId = :hunterId")
    fun observeAll(hunterId: String): Flow<List<SkillTrackEntity>>

    @Query("SELECT * FROM skill_track WHERE id = :id")
    suspend fun getById(id: String): SkillTrackEntity?

    @Upsert
    suspend fun upsert(track: SkillTrackEntity)

    @Query("UPDATE skill_track SET earnedXp = earnedXp + :xp, completionPct = :pct WHERE id = :id")
    suspend fun addXp(id: String, xp: Int, pct: Float)
}

// ─────────────────────────────────────────────
// VERIFICATION DAO
// ─────────────────────────────────────────────

@Dao
interface VerificationDao {
    @Query("SELECT * FROM verification WHERE questId = :questId")
    suspend fun getByQuestId(questId: String): VerificationEntity?

    @Query("SELECT * FROM verification WHERE status = 'PENDING' OR status = 'IN_PROGRESS'")
    suspend fun getPendingVerifications(): List<VerificationEntity>

    @Upsert
    suspend fun upsert(verification: VerificationEntity)

    @Query("UPDATE verification SET status = :status, attempts = attempts + 1, lastAttemptAt = :now WHERE questId = :questId")
    suspend fun updateStatus(questId: String, status: VerificationStatus, now: Long = System.currentTimeMillis())

    @Query("UPDATE verification SET status = 'VERIFIED', externalId = :extId, rawResponse = :raw, verifiedAt = :now WHERE questId = :questId")
    suspend fun markVerified(questId: String, extId: String, raw: String, now: Long = System.currentTimeMillis())
}

// ─────────────────────────────────────────────
// AI_EVAL DAO
// ─────────────────────────────────────────────

@Dao
interface AiEvalDao {
    @Query("SELECT * FROM ai_eval WHERE questId = :questId ORDER BY evaluatedAt DESC")
    fun observeByQuest(questId: String): Flow<List<AiEvalEntity>>

    @Query("SELECT COUNT(*) FROM ai_eval WHERE questId = :questId AND passed = 0")
    suspend fun countFailedAttempts(questId: String): Int

    @Insert
    suspend fun insert(eval: AiEvalEntity)
}

// ─────────────────────────────────────────────
// PENALTY_EVENT DAO (append-only)
// ─────────────────────────────────────────────

@Dao
interface PenaltyEventDao {
    @Query("SELECT * FROM penalty_event WHERE hunterId = :hunterId ORDER BY firedAt DESC")
    fun observeAll(hunterId: String): Flow<List<PenaltyEventEntity>>

    @Query("SELECT SUM(hpDeducted) FROM penalty_event WHERE hunterId = :hunterId")
    suspend fun totalHpLost(hunterId: String): Int

    @Insert  // No update — append-only
    suspend fun insert(penalty: PenaltyEventEntity)
}

// ─────────────────────────────────────────────
// SESSION_LOG DAO
// ─────────────────────────────────────────────

@Dao
interface SessionLogDao {
    @Query("SELECT * FROM session_log WHERE hunterId = :hunterId AND startedAt >= :since ORDER BY startedAt DESC")
    suspend fun getSessionsSince(hunterId: String, since: Long): List<SessionLogEntity>

    @Query("SELECT SUM(durationMs) FROM session_log WHERE hunterId = :hunterId AND startedAt >= :since")
    suspend fun totalDurationSince(hunterId: String, since: Long): Long?

    @Query("SELECT * FROM session_log WHERE hunterId = :hunterId AND endedAt IS NULL LIMIT 1")
    suspend fun getActiveSession(hunterId: String): SessionLogEntity?

    @Insert
    suspend fun insert(session: SessionLogEntity)

    @Query("UPDATE session_log SET endedAt = :endedAt, durationMs = :durationMs WHERE id = :id")
    suspend fun closeSession(id: String, endedAt: Long, durationMs: Long)
}

// ─────────────────────────────────────────────
// DAILY_STATS DAO
// ─────────────────────────────────────────────

@Dao
interface DailyStatsDao {
    @Query("SELECT * FROM daily_stats WHERE hunterId = :hunterId ORDER BY date DESC LIMIT 365")
    fun observeYearStats(hunterId: String): Flow<List<DailyStatsEntity>>

    @Query("SELECT * FROM daily_stats WHERE hunterId = :hunterId AND date = :date")
    suspend fun getForDate(hunterId: String, date: String): DailyStatsEntity?

    @Upsert
    suspend fun upsert(stats: DailyStatsEntity)
}

// ─────────────────────────────────────────────
// DAILY_DEBRIEF DAO
// ─────────────────────────────────────────────

@Dao
interface DailyDebriefDao {
    @Query("SELECT * FROM daily_debrief WHERE hunterId = :hunterId ORDER BY date DESC LIMIT 30")
    fun observeRecent(hunterId: String): Flow<List<DailyDebriefEntity>>

    @Query("SELECT * FROM daily_debrief WHERE hunterId = :hunterId AND date = :date")
    suspend fun getForDate(hunterId: String, date: String): DailyDebriefEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(debrief: DailyDebriefEntity)
}

// ─────────────────────────────────────────────
// YT_LECTURE DAO
// ─────────────────────────────────────────────

@Dao
interface YtLectureDao {
    @Query("SELECT * FROM yt_lecture WHERE trackId = :trackId ORDER BY watchedAt DESC")
    fun observeByTrack(trackId: String): Flow<List<YtLectureEntity>>

    @Query("SELECT * FROM yt_lecture WHERE companionRefId = :refId LIMIT 1")
    suspend fun getByCompanionRef(refId: String): YtLectureEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(lecture: YtLectureEntity)

    @Query("UPDATE yt_lecture SET aiEvalId = :evalId WHERE id = :id")
    suspend fun linkEval(id: String, evalId: String)
}

// ─────────────────────────────────────────────
// NOTIFICATION DAO
// ─────────────────────────────────────────────

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notification WHERE hunterId = :hunterId AND isRead = 0 ORDER BY scheduledAt DESC")
    fun observeUnread(hunterId: String): Flow<List<NotificationEntity>>

    @Query("SELECT * FROM notification WHERE scheduledAt <= :now AND firedAt IS NULL")
    suspend fun getDueNotifications(now: Long = System.currentTimeMillis()): List<NotificationEntity>

    @Insert
    suspend fun insert(notification: NotificationEntity)

    @Query("UPDATE notification SET firedAt = :now WHERE id = :id")
    suspend fun markFired(id: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE notification SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: String)

    @Query("DELETE FROM notification WHERE questId = :questId AND firedAt IS NULL")
    suspend fun cancelForQuest(questId: String)
}

// ─────────────────────────────────────────────
// SYNC_QUEUE DAO
// ─────────────────────────────────────────────

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_queue WHERE status = 'PENDING' ORDER BY createdAt ASC LIMIT 50")
    suspend fun getPendingBatch(): List<SyncQueueEntity>

    @Insert
    suspend fun enqueue(item: SyncQueueEntity)

    @Query("UPDATE sync_queue SET status = :status, retryCount = retryCount + 1, lastAttemptAt = :now WHERE id = :id")
    suspend fun updateStatus(id: String, status: SyncStatus, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM sync_queue WHERE status = 'DONE'")
    suspend fun clearCompleted()
}

// ─────────────────────────────────────────────
// ROADMAP / SEASON DAO
// ─────────────────────────────────────────────

@Dao
interface RoadmapDao {
    @Query("SELECT * FROM roadmap WHERE hunterId = :hunterId AND isActive = 1")
    fun observeActive(hunterId: String): Flow<List<RoadmapEntity>>

    @Upsert
    suspend fun upsert(roadmap: RoadmapEntity)
}

@Dao
interface SeasonDao {
    @Query("SELECT * FROM season WHERE hunterId = :hunterId ORDER BY number DESC")
    fun observeAll(hunterId: String): Flow<List<SeasonEntity>>

    @Query("SELECT * FROM season WHERE id = :id")
    suspend fun getById(id: String): SeasonEntity?

    @Upsert
    suspend fun upsert(season: SeasonEntity)

    @Query("UPDATE season SET rankAtEnd = :rank, reportText = :report WHERE id = :id")
    suspend fun closeseason(id: String, rank: HunterRank, report: String)
}
