package com.thesystem.core.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.thesystem.core.data.local.dao.*
import com.thesystem.core.data.local.entities.*

@Database(
    entities = [
        HunterEntity::class,
        SkillTrackEntity::class,
        SeasonEntity::class,
        RoadmapEntity::class,
        QuestEntity::class,
        VerificationEntity::class,
        AiEvalEntity::class,
        PenaltyEventEntity::class,
        SessionLogEntity::class,
        DailyStatsEntity::class,
        DailyDebriefEntity::class,
        YtLectureEntity::class,
        NotificationEntity::class,
        SyncQueueEntity::class,
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(RoomConverters::class)
abstract class SystemDatabase : RoomDatabase() {
    abstract fun hunterDao(): HunterDao
    abstract fun skillTrackDao(): SkillTrackDao
    abstract fun seasonDao(): SeasonDao
    abstract fun roadmapDao(): RoadmapDao
    abstract fun questDao(): QuestDao
    abstract fun verificationDao(): VerificationDao
    abstract fun aiEvalDao(): AiEvalDao
    abstract fun penaltyEventDao(): PenaltyEventDao
    abstract fun sessionLogDao(): SessionLogDao
    abstract fun dailyStatsDao(): DailyStatsDao
    abstract fun dailyDebriefDao(): DailyDebriefDao
    abstract fun ytLectureDao(): YtLectureDao
    abstract fun notificationDao(): NotificationDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        const val DATABASE_NAME = "the_system.db"
    }
}
