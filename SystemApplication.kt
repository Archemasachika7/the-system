package com.thesystem

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.*
import com.thesystem.workers.DeadlineWorker
import com.thesystem.workers.StatsAggregatorWorker
import com.thesystem.workers.SyncWorker
import com.thesystem.workers.VerificationWorker
import dagger.hilt.android.HiltAndroidApp
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit
import javax.inject.Inject

@HiltAndroidApp
class SystemApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        registerWorkers()
    }

    private fun registerWorkers() {
        val workManager = WorkManager.getInstance(this)

        // ── Deadline enforcer — every 15 min, survives reboot ──
        workManager.enqueueUniquePeriodicWork(
            DeadlineWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            DeadlineWorker.buildRequest()
        )

        // ── Verification poller — every 30 min, needs network ──
        workManager.enqueueUniquePeriodicWork(
            VerificationWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            VerificationWorker.buildRequest()
        )

        // ── Stats aggregator — daily at midnight ──
        workManager.enqueueUniquePeriodicWork(
            StatsAggregatorWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            buildMidnightWorker()
        )

        // ── Supabase sync — every hour, needs network ──
        workManager.enqueueUniquePeriodicWork(
            SyncWorker.WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            SyncWorker.buildRequest()
        )
    }

    /**
     * Computes exact delay so StatsAggregatorWorker fires at midnight local time.
     * If it's already past midnight, targets the next midnight.
     */
    private fun buildMidnightWorker(): PeriodicWorkRequest {
        val now = LocalDateTime.now()
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay()
        val delayMinutes = ChronoUnit.MINUTES.between(now, nextMidnight)

        val today = LocalDate.now().toString() // YYYY-MM-DD

        return PeriodicWorkRequestBuilder<StatsAggregatorWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .setInputData(
                workDataOf(
                    StatsAggregatorWorker.KEY_DATE to today
                )
            )
            .setConstraints(
                Constraints.Builder()
                    .setRequiresBatteryNotLow(false)
                    .build()
            )
            .build()
    }
}
