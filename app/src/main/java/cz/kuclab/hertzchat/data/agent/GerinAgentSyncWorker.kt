package cz.kuclab.hertzchat.data.agent

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import cz.kuclab.hertzchat.crypto.IdentityKeyManager
import cz.kuclab.hertzchat.network.agent.AgentApiException
import cz.kuclab.hertzchat.network.agent.AgentContractException
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit
import javax.inject.Provider

/** Identity-gated periodic safety net for the clearnet agent, independent of P2P. */
@HiltWorker
class GerinAgentSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val identityKeyManager: IdentityKeyManager,
    private val repositoryProvider: Provider<GerinAgentRepository>,
    private val notifierProvider: Provider<GerinAgentNotifier>,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        // Do not open agent Room/token state before the existing identity gate.
        if (!identityKeyManager.hasIdentity) return Result.success()
        val repository = repositoryProvider.get()
        if (repository.isForeground) return Result.success()
        val hasSession = try {
            repository.hasSession()
        } catch (error: IllegalStateException) {
            // Corrupt Keystore/prefs must not cause a permanent retry loop or
            // silently delete credentials. The foreground UI reports the error.
            return Result.success()
        }
        if (!hasSession) return Result.success()
        return try {
            val result = repository.backgroundSync()
            val notifier = notifierProvider.get()
            val posted = notifier.notify(result.messages)
            repository.markNotified(result.messages, posted)
            result.deletedMessages.forEach(notifier::cancel)
            Result.success()
        } catch (error: IllegalStateException) {
            // Same fail-closed behavior if loading the session fails later.
            Result.success()
        } catch (error: AgentApiException) {
            if (error.httpStatus == 410 || error.code == "CURSOR_EXPIRED" ||
                error.code in setOf("E_LINK_REVOKED", "invalid_grant", "E_REFRESH_REUSED", "E_REFRESH_TOKEN_REUSED")
            ) {
                Result.success()
            } else if (runAttemptCount >= 5) {
                Result.success()
            } else {
                Result.retry()
            }
        } catch (error: AgentContractException) {
            // A contract/visibility violation needs a client or server fix, not a retry flood.
            Result.success()
        } catch (error: Exception) {
            if (runAttemptCount >= 5) Result.success() else Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "gerin_agent_channel_sync"
        private const val ONE_SHOT_WORK_NAME = "gerin_agent_channel_sync_now"

        private fun networkConstraints(): Constraints =
            Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<GerinAgentSyncWorker>(15L, TimeUnit.MINUTES)
                .setConstraints(networkConstraints())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30L, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun scheduleNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<GerinAgentSyncWorker>()
                .setConstraints(networkConstraints())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30L, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                ONE_SHOT_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                request,
            )
        }

        fun cancel(context: Context) {
            val wm = WorkManager.getInstance(context.applicationContext)
            wm.cancelUniqueWork(WORK_NAME)
            wm.cancelUniqueWork(ONE_SHOT_WORK_NAME)
        }
    }
}
