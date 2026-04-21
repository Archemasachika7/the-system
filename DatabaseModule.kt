package com.thesystem.core.di

import android.content.Context
import androidx.room.Room
import com.thesystem.core.data.local.dao.*
import com.thesystem.core.data.local.database.SystemDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SystemDatabase =
        Room.databaseBuilder(
            context,
            SystemDatabase::class.java,
            SystemDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigration() // swap for proper migrations in prod
            .build()

    // ── DAOs ──────────────────────────────────────────────────────────────

    @Provides fun provideHunterDao(db: SystemDatabase) = db.hunterDao()
    @Provides fun provideSkillTrackDao(db: SystemDatabase) = db.skillTrackDao()
    @Provides fun provideSeasonDao(db: SystemDatabase) = db.seasonDao()
    @Provides fun provideRoadmapDao(db: SystemDatabase) = db.roadmapDao()
    @Provides fun provideQuestDao(db: SystemDatabase) = db.questDao()
    @Provides fun provideVerificationDao(db: SystemDatabase) = db.verificationDao()
    @Provides fun provideAiEvalDao(db: SystemDatabase) = db.aiEvalDao()
    @Provides fun providePenaltyEventDao(db: SystemDatabase) = db.penaltyEventDao()
    @Provides fun provideSessionLogDao(db: SystemDatabase) = db.sessionLogDao()
    @Provides fun provideDailyStatsDao(db: SystemDatabase) = db.dailyStatsDao()
    @Provides fun provideDailyDebriefDao(db: SystemDatabase) = db.dailyDebriefDao()
    @Provides fun provideYtLectureDao(db: SystemDatabase) = db.ytLectureDao()
    @Provides fun provideNotificationDao(db: SystemDatabase) = db.notificationDao()
    @Provides fun provideSyncQueueDao(db: SystemDatabase) = db.syncQueueDao()
}
