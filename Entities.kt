package com.thesystem.core.data.local.entities

import androidx.room.*

// ─────────────────────────────────────────────
// ENUMS
// ─────────────────────────────────────────────

enum class HunterRank { F, E, D, C, B, A, S }
enum class ProfileTheme { DEFAULT, SHADOW, CRIMSON, VOID }
enum class QuestType { DSA, ML, CIVIL, YT_LECTURE, PROJECT, CUSTOM }
enum class QuestSeverity { S, A, B, C, D }
enum class QuestStatus { PENDING, ACTIVE, PENDING_VERIFY, VERIFIED, FAILED, EXPIRED }
enum class VerificationMethod { CF_API, CODECHEF_SCRAPE, AI_EVAL, COMPANION_API, MANUAL }
enum class VerificationStatus { PENDING, IN_PROGRESS, VERIFIED, FAILED, SKIPPED }
enum class PenaltyType { DEADLINE_BREACH, AI_EVAL_FAIL, MANUAL_PENALTY, STREAK_BREAK }
enum class SessionSource { MANUAL, AUTO_QUEST, BACKGROUND }
enum class SkillTrackType { DSA, ML, CIVIL, YT, PROJECT, CUSTOM }
enum class NotificationType {
    DEADLINE_WARN_2H, DEADLINE_WARN_30M, BREACH,
    STREAK_REMINDER, MORNING_BRIEF, SEASON_END, XP_MILESTONE
}
enum class SyncOperation { INSERT, UPDATE, DELETE }
enum class SyncStatus { PENDING, IN_FLIGHT, DONE, FAILED }

// ─────────────────────────────────────────────
// HUNTER — core identity + gamification stats + profile
// ─────────────────────────────────────────────

@Entity(tableName = "hunter")
data class HunterEntity(
    @PrimaryKey val id: String,                         // UUID
    val firebaseUid: String,
    val supabaseUid: String? = null,

    // Profile
    val username: String,
    val displayName: String,
    val bio: String = "",                               // 160 char limit enforced in VM
    val avatarUrl: String? = null,                      // Supabase Storage URL
    val title: String = "Awakened",                     // unlockable display title
    val titleUnlockedIds: String = "[]",                // JSON array of earned title IDs
    val badgesJson: String = "[]",                      // JSON array of badge slugs
    val profileTheme: ProfileTheme = ProfileTheme.DEFAULT,
    val preferredTrackId: String? = null,               // FK → skill_track

    // Auth
    val codeforcesHandle: String? = null,
    val codechefHandle: String? = null,

    // Gamification
    val rank: HunterRank = HunterRank.F,
    val hp: Int = 100,
    val maxHp: Int = 100,
    val xp: Int = 0,
    val level: Int = 1,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val currentSeasonId: String? = null,                // FK → season

    // Time tracking
    val totalPlaytimeMs: Long = 0L,

    // Sync
    val lastSyncedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// ─────────────────────────────────────────────
// SKILL_TRACK — one per domain
// ─────────────────────────────────────────────

@Entity(
    tableName = "skill_track",
    foreignKeys = [ForeignKey(
        entity = HunterEntity::class,
        parentColumns = ["id"], childColumns = ["hunterId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("hunterId")]
)
data class SkillTrackEntity(
    @PrimaryKey val id: String,
    val hunterId: String,
    val name: String,
    val type: SkillTrackType,
    val totalXp: Int = 0,
    val earnedXp: Int = 0,
    val completionPct: Float = 0f,
    val colorHex: String = "#00D4FF",
    val iconSlug: String = "code",
    val createdAt: Long = System.currentTimeMillis()
)

// ─────────────────────────────────────────────
// SEASON
// ─────────────────────────────────────────────

@Entity(
    tableName = "season",
    foreignKeys = [ForeignKey(
        entity = HunterEntity::class,
        parentColumns = ["id"], childColumns = ["hunterId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("hunterId")]
)
data class SeasonEntity(
    @PrimaryKey val id: String,
    val hunterId: String,
    val number: Int,
    val title: String,
    val startedAt: Long,
    val endsAt: Long,
    val rankAtStart: HunterRank = HunterRank.F,
    val rankAtEnd: HunterRank? = null,
    val totalXpEarned: Int = 0,
    val reportText: String? = null                      // Gemma 4 season report
)

// ─────────────────────────────────────────────
// ROADMAP
// ─────────────────────────────────────────────

@Entity(
    tableName = "roadmap",
    foreignKeys = [
        ForeignKey(HunterEntity::class, ["id"], ["hunterId"], ForeignKey.CASCADE),
        ForeignKey(SkillTrackEntity::class, ["id"], ["trackId"], ForeignKey.SET_NULL)
    ],
    indices = [Index("hunterId"), Index("trackId")]
)
data class RoadmapEntity(
    @PrimaryKey val id: String,
    val hunterId: String,
    val trackId: String?,
    val title: String,
    val description: String = "",
    val targetDate: Long? = null,
    val totalXp: Int = 0,
    val earnedXp: Int = 0,
    val completionPct: Float = 0f,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

// ─────────────────────────────────────────────
// QUEST — the central state machine entity
// ─────────────────────────────────────────────

@Entity(
    tableName = "quest",
    foreignKeys = [
        ForeignKey(HunterEntity::class, ["id"], ["hunterId"], ForeignKey.CASCADE),
        ForeignKey(SkillTrackEntity::class, ["id"], ["trackId"], ForeignKey.SET_NULL),
        ForeignKey(RoadmapEntity::class, ["id"], ["roadmapId"], ForeignKey.SET_NULL)
    ],
    indices = [Index("hunterId"), Index("trackId"), Index("roadmapId"), Index("status"), Index("deadlineAt")]
)
data class QuestEntity(
    @PrimaryKey val id: String,
    val hunterId: String,
    val trackId: String?,
    val roadmapId: String? = null,

    // Content
    val title: String,
    val description: String = "",
    val type: QuestType,
    val severity: QuestSeverity = QuestSeverity.C,

    // State — ONLY written by workers, never by UI directly
    val status: QuestStatus = QuestStatus.ACTIVE,

    // Rewards / penalties
    val xpReward: Int,
    val hpPenalty: Int,

    // Timing
    val deadlineAt: Long,
    val completedAt: Long? = null,

    // Verification
    val verificationMethod: VerificationMethod,
    val externalRef: String? = null,                    // CF problem ID, YT video ID, etc.

    // AI
    val isAiGenerated: Boolean = false,
    val aiContext: String? = null,                      // context fed to Gemma 4

    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// ─────────────────────────────────────────────
// VERIFICATION — one-to-one with QUEST
// ─────────────────────────────────────────────

@Entity(
    tableName = "verification",
    foreignKeys = [ForeignKey(QuestEntity::class, ["id"], ["questId"], ForeignKey.CASCADE)],
    indices = [Index("questId", unique = true)]
)
data class VerificationEntity(
    @PrimaryKey val id: String,
    val questId: String,
    val method: VerificationMethod,
    val status: VerificationStatus = VerificationStatus.PENDING,
    val externalId: String? = null,                     // CF submission ID, companion ref
    val rawResponse: String? = null,                    // full JSON stored for debugging
    val attempts: Int = 0,
    val verifiedAt: Long? = null,
    val lastAttemptAt: Long? = null
)

// ─────────────────────────────────────────────
// AI_EVAL — one per Gemma 4 evaluation attempt
// ─────────────────────────────────────────────

@Entity(
    tableName = "ai_eval",
    foreignKeys = [ForeignKey(QuestEntity::class, ["id"], ["questId"], ForeignKey.CASCADE)],
    indices = [Index("questId")]
)
data class AiEvalEntity(
    @PrimaryKey val id: String,
    val questId: String,
    val summaryText: String,
    val score: Float,                                   // 0.0–10.0, pass threshold = 7.0
    val passed: Boolean,
    val feedbackText: String?,
    val modelUsed: String = "gemma-3-27b-it",
    val evaluatedAt: Long = System.currentTimeMillis()
)

// ─────────────────────────────────────────────
// PENALTY_EVENT — append-only, immutable log
// ─────────────────────────────────────────────

@Entity(
    tableName = "penalty_event",
    foreignKeys = [
        ForeignKey(HunterEntity::class, ["id"], ["hunterId"], ForeignKey.CASCADE),
        ForeignKey(QuestEntity::class, ["id"], ["questId"], ForeignKey.SET_NULL)
    ],
    indices = [Index("hunterId"), Index("questId")]
)
data class PenaltyEventEntity(
    @PrimaryKey val id: String,
    val hunterId: String,
    val questId: String?,
    val type: PenaltyType,
    val hpDeducted: Int,
    val xpDeducted: Int,
    val reason: String,
    val firedAt: Long = System.currentTimeMillis()
)

// ─────────────────────────────────────────────
// SESSION_LOG — time tracking per quest/track
// ─────────────────────────────────────────────

@Entity(
    tableName = "session_log",
    foreignKeys = [
        ForeignKey(HunterEntity::class, ["id"], ["hunterId"], ForeignKey.CASCADE),
        ForeignKey(QuestEntity::class, ["id"], ["questId"], ForeignKey.SET_NULL),
        ForeignKey(SkillTrackEntity::class, ["id"], ["trackId"], ForeignKey.SET_NULL)
    ],
    indices = [Index("hunterId"), Index("questId"), Index("trackId"), Index("startedAt")]
)
data class SessionLogEntity(
    @PrimaryKey val id: String,
    val hunterId: String,
    val questId: String? = null,
    val trackId: String? = null,
    val startedAt: Long,
    val endedAt: Long? = null,
    val durationMs: Long = 0L,
    val source: SessionSource = SessionSource.MANUAL
)

// ─────────────────────────────────────────────
// DAILY_STATS — aggregated nightly, drives heatmap
// ─────────────────────────────────────────────

@Entity(
    tableName = "daily_stats",
    foreignKeys = [ForeignKey(HunterEntity::class, ["id"], ["hunterId"], ForeignKey.CASCADE)],
    indices = [Index("hunterId"), Index(value = ["hunterId", "date"], unique = true)]
)
data class DailyStatsEntity(
    @PrimaryKey val id: String,
    val hunterId: String,
    val date: String,                                   // YYYY-MM-DD
    val questsCompleted: Int = 0,
    val xpEarned: Int = 0,
    val hpLost: Int = 0,
    val minutesTracked: Int = 0,
    val intensityScore: Float = 0f,                     // 0.0–1.0, drives heatmap cell color
    val trackBreakdown: String = "{}"                   // JSON: {"dsa":3,"ml":1}
)

// ─────────────────────────────────────────────
// DAILY_DEBRIEF — AI-generated nightly analysis
// ─────────────────────────────────────────────

@Entity(
    tableName = "daily_debrief",
    foreignKeys = [ForeignKey(HunterEntity::class, ["id"], ["hunterId"], ForeignKey.CASCADE)],
    indices = [Index("hunterId"), Index(value = ["hunterId", "date"], unique = true)]
)
data class DailyDebriefEntity(
    @PrimaryKey val id: String,
    val hunterId: String,
    val date: String,                                   // YYYY-MM-DD
    val summaryText: String,
    val questsDone: Int,
    val hoursTracked: Float,
    val xpEarned: Int,
    val generatedAt: Long = System.currentTimeMillis()
)

// ─────────────────────────────────────────────
// YT_LECTURE — bridge between companion app and Android
// ─────────────────────────────────────────────

@Entity(
    tableName = "yt_lecture",
    foreignKeys = [
        ForeignKey(QuestEntity::class, ["id"], ["questId"], ForeignKey.SET_NULL),
        ForeignKey(SkillTrackEntity::class, ["id"], ["trackId"], ForeignKey.SET_NULL),
        ForeignKey(AiEvalEntity::class, ["id"], ["aiEvalId"], ForeignKey.SET_NULL)
    ],
    indices = [Index("questId"), Index("trackId"), Index("aiEvalId")]
)
data class YtLectureEntity(
    @PrimaryKey val id: String,
    val questId: String? = null,
    val trackId: String? = null,
    val aiEvalId: String? = null,
    val title: String,
    val channel: String,
    val durationMin: Int,
    val companionRefId: String,                         // ID in companion web app DB
    val watchedAt: Long = System.currentTimeMillis()
)

// ─────────────────────────────────────────────
// NOTIFICATION — scheduled before firing
// ─────────────────────────────────────────────

@Entity(
    tableName = "notification",
    foreignKeys = [ForeignKey(HunterEntity::class, ["id"], ["hunterId"], ForeignKey.CASCADE)],
    indices = [Index("hunterId"), Index("scheduledAt")]
)
data class NotificationEntity(
    @PrimaryKey val id: String,
    val hunterId: String,
    val type: NotificationType,
    val title: String,
    val body: String,
    val scheduledAt: Long,
    val firedAt: Long? = null,
    val isRead: Boolean = false,
    val deepLink: String? = null                        // e.g. "thesystem://quest/{id}"
)

// ─────────────────────────────────────────────
// SYNC_QUEUE — offline-first bridge to Supabase
// ─────────────────────────────────────────────

@Entity(tableName = "sync_queue", indices = [Index("status"), Index("createdAt")])
data class SyncQueueEntity(
    @PrimaryKey val id: String,
    val entityType: String,                             // "quest", "hunter", etc.
    val entityId: String,
    val operation: SyncOperation,
    val payloadJson: String,
    val status: SyncStatus = SyncStatus.PENDING,
    val retryCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val lastAttemptAt: Long? = null
)
