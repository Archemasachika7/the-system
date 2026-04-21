package com.thesystem.workers

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.thesystem.core.data.local.dao.*
import com.thesystem.core.data.local.entities.*
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.UUID
import java.util.concurrent.TimeUnit

// ─────────────────────────────────────────────
// DEADLINE WORKER — runs periodically, fires penalties
// ─────────────────────────────────────────────

@HiltWorker
class DeadlineWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val questDao: QuestDao,
    private val hunterDao: HunterDao,
    private val penaltyDao: PenaltyEventDao,
    private val syncQueueDao: SyncQueueDao
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val breached = questDao.getBreachedQuests()
            breached.forEach { quest ->
                applyPenalty(quest)
            }
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private suspend fun applyPenalty(quest: QuestEntity) {
        val hunterId = quest.hunterId

        // 1. Mark quest expired — worker owns status, never UI
        questDao.markExpired(quest.id)

        // 2. Compute penalty based on severity
        val hpDeduction = when (quest.severity) {
            QuestSeverity.S -> 40
            QuestSeverity.A -> 30
            QuestSeverity.B -> 20
            QuestSeverity.C -> 15
            QuestSeverity.D -> 10
        }
        val xpDeduction = (quest.xpReward * 0.6).toInt()

        // 3. Write immutable penalty log
        penaltyDao.insert(
            PenaltyEventEntity(
                id = UUID.randomUUID().toString(),
                hunterId = hunterId,
                questId = quest.id,
                type = PenaltyType.DEADLINE_BREACH,
                hpDeducted = hpDeduction,
                xpDeducted = xpDeduction,
                reason = "Deadline breached: ${quest.title}"
            )
        )

        // 4. Deduct HP — floor at 1
        val hunter = hunterDao.getByFirebaseUid(hunterId) // fallback; in prod use hunter ID
        hunter?.let {
            val newHp = maxOf(1, it.hp - hpDeduction)
            hunterDao.updateHp(it.id, newHp)
        }

        // 5. Enqueue sync to Supabase
        syncQueueDao.enqueue(
            SyncQueueEntity(
                id = UUID.randomUUID().toString(),
                entityType = "penalty_event",
                entityId = quest.id,
                operation = SyncOperation.INSERT,
                payloadJson = """{"questId":"${quest.id}","hpDeducted":$hpDeduction}"""
            )
        )
    }

    companion object {
        const val WORK_NAME = "DeadlineWorker"

        fun buildRequest(): PeriodicWorkRequest =
            PeriodicWorkRequestBuilder<DeadlineWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiresBatteryNotLow(false)
                        .build()
                )
                .build()
    }
}

// ─────────────────────────────────────────────
// VERIFICATION WORKER — polls CF API + companion API
// ─────────────────────────────────────────────

@HiltWorker
class VerificationWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val questDao: QuestDao,
    private val verificationDao: VerificationDao,
    private val hunterDao: HunterDao,
    private val syncQueueDao: SyncQueueDao
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val pending = verificationDao.getPendingVerifications()
            pending.forEach { v ->
                when (v.method) {
                    VerificationMethod.CF_API -> checkCodeforces(v)
                    VerificationMethod.COMPANION_API -> checkCompanion(v)
                    VerificationMethod.CODECHEF_SCRAPE -> checkCodechef(v)
                    else -> Unit
                }
            }
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private suspend fun checkCodeforces(v: VerificationEntity) {
        val quest = questDao.getById(v.questId) ?: return

        // Abort if too many attempts
        if (v.attempts >= 5) {
            verificationDao.updateStatus(v.questId, VerificationStatus.FAILED)
            return
        }

        // Actual CF API call delegated to CodeforcesApiService (injected in prod)
        // Stub for scaffold — real implementation is GitHub Issue #4
        verificationDao.updateStatus(v.questId, VerificationStatus.IN_PROGRESS)
    }

    private suspend fun checkCompanion(v: VerificationEntity) {
        // Companion web API call — GitHub Issue #5
        verificationDao.updateStatus(v.questId, VerificationStatus.IN_PROGRESS)
    }

    private suspend fun checkCodechef(v: VerificationEntity) {
        // Jsoup scraper — GitHub Issue #6
        verificationDao.updateStatus(v.questId, VerificationStatus.IN_PROGRESS)
    }

    private suspend fun awardXp(quest: QuestEntity) {
        questDao.markVerified(quest.id)
        hunterDao.addXp(quest.hunterId, quest.xpReward)
    }

    companion object {
        const val WORK_NAME = "VerificationWorker"

        fun buildRequest(): PeriodicWorkRequest =
            PeriodicWorkRequestBuilder<VerificationWorker>(30, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
    }
}

// ─────────────────────────────────────────────
// STATS AGGREGATOR WORKER — runs at midnight
// ─────────────────────────────────────────────

@HiltWorker
class StatsAggregatorWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val sessionLogDao: SessionLogDao,
    private val questDao: QuestDao,
    private val penaltyDao: PenaltyEventDao,
    private val dailyStatsDao: DailyStatsDao,
    private val hunterDao: HunterDao
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val hunterId = inputData.getString(KEY_HUNTER_ID) ?: return Result.failure()
            val date = inputData.getString(KEY_DATE) ?: return Result.failure()

            val dayStart = getDayStartMs(date)
            val dayEnd = dayStart + 86_400_000L

            val sessions = sessionLogDao.getSessionsSince(hunterId, dayStart)
            val minutesTracked = (sessionLogDao.totalDurationSince(hunterId, dayStart) ?: 0L) / 60_000L
            val questsDone = questDao.countCompletedSince(hunterId, dayStart)

            // Intensity score: composite of quests, hours, XP earned
            val intensity = minOf(1f, (questsDone * 0.2f) + (minutesTracked / 300f))

            dailyStatsDao.upsert(
                DailyStatsEntity(
                    id = UUID.randomUUID().toString(),
                    hunterId = hunterId,
                    date = date,
                    questsCompleted = questsDone,
                    minutesTracked = minutesTracked.toInt(),
                    intensityScore = intensity,
                )
            )

            // Update streak
            val yesterday = getYesterdayDate(date)
            val yStats = dailyStatsDao.getForDate(hunterId, yesterday)
            val hunter = hunterDao.getByFirebaseUid(hunterId)
            hunter?.let { h ->
                val newStreak = if (yStats != null && yStats.intensityScore > 0f) h.streak + 1 else 0
                val best = maxOf(h.bestStreak, newStreak)
                hunterDao.updateStreak(h.id, newStreak, best)
            }

            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }

    private fun getDayStartMs(date: String): Long {
        // Parse YYYY-MM-DD → epoch ms at 00:00:00 local
        val parts = date.split("-")
        val cal = java.util.Calendar.getInstance().apply {
            set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt(), 0, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun getYesterdayDate(date: String): String {
        val parts = date.split("-")
        val cal = java.util.Calendar.getInstance().apply {
            set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
            add(java.util.Calendar.DAY_OF_MONTH, -1)
        }
        return "%04d-%02d-%02d".format(
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
    }

    companion object {
        const val WORK_NAME = "StatsAggregatorWorker"
        const val KEY_HUNTER_ID = "hunter_id"
        const val KEY_DATE = "date"
    }
}

// ─────────────────────────────────────────────
// SYNC WORKER — offline-first bridge to Supabase
// ─────────────────────────────────────────────

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val syncQueueDao: SyncQueueDao
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        return try {
            val batch = syncQueueDao.getPendingBatch()
            batch.forEach { item ->
                syncQueueDao.updateStatus(item.id, SyncStatus.IN_FLIGHT)
                // Supabase upsert call — GitHub Issue #7
                // On success:
                syncQueueDao.updateStatus(item.id, SyncStatus.DONE)
            }
            syncQueueDao.clearCompleted()
            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 5) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val WORK_NAME = "SyncWorker"

        fun buildRequest(): PeriodicWorkRequest =
            PeriodicWorkRequestBuilder<SyncWorker>(1, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
    }
}
