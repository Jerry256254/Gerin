package cz.kuclab.hertzchat.gateway

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit
import javax.inject.Provider

/**
 * WorkManager uploader that drains queued phone notifications in batches of up
 * to 50 to `POST /app/api/agent/channel/v1/notifications` when the network is
 * available, with exponential backoff on transient failures.
 */
@HiltWorker
class NotificationGatewaySyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repositoryProvider: Provider<NotificationGatewayRepository>,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val outcome = repositoryProvider.get().syncPendingNow()
        return when (outcome) {
            GatewaySyncOutcome.DONE, GatewaySyncOutcome.PERMANENT_FAILURE -> Result.success()
            GatewaySyncOutcome.RETRY -> if (runAttemptCount >= MAX_RETRIES) Result.success() else Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "gerin_notification_gateway_sync"
        private const val BATCH_DEBOUNCE_SECONDS = 3L
        private const val MAX_RETRIES = 5

        private fun networkConstraints(): Constraints =
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

        /**
         * Short 3-second debounce lets rapid notification bursts (e.g., group chat
         * messages) coalesce into one clean POST batch instead of firing per message.
         */
        fun scheduleSoon(context: Context) {
            val request = OneTimeWorkRequestBuilder<NotificationGatewaySyncWorker>()
                .setConstraints(networkConstraints())
                .setInitialDelay(BATCH_DEBOUNCE_SECONDS, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30L, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }

        fun scheduleImmediate(context: Context) {
            val request = OneTimeWorkRequestBuilder<NotificationGatewaySyncWorker>()
                .setConstraints(networkConstraints())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30L, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK_NAME)
        }
    }
}
