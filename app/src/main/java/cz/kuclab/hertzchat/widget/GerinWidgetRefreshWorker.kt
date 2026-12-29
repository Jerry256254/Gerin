package cz.kuclab.hertzchat.widget

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import cz.kuclab.hertzchat.data.agent.GerinAgentRepository
import cz.kuclab.hertzchat.data.agent.features.GerinAccountRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.YearMonth
import javax.inject.Provider

/** Quiet one-shot WorkManager refresh triggered by widget refresh taps or periodic ticks. */
@HiltWorker
class GerinWidgetRefreshWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val agentRepositoryProvider: Provider<GerinAgentRepository>,
    private val accountRepositoryProvider: Provider<GerinAccountRepository>,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val agentRepo = agentRepositoryProvider.get()
        val hasSession = runCatching { agentRepo.hasSession() }.getOrDefault(false)
        if (!hasSession) {
            GerinWidgetUpdater.updateAll(applicationContext)
            return Result.success()
        }
        val accountRepo = accountRepositoryProvider.get()
        val month = YearMonth.now()
        runCatching { accountRepo.loadTodos(silentErrorIfCached = true) }
        runCatching {
            accountRepo.loadCalendarEvents(
                from = month.atDay(1).toString(),
                to = month.plusMonths(1).atEndOfMonth().toString(),
                silentErrorIfCached = true,
            )
        }
        GerinWidgetUpdater.updateAll(applicationContext)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "gerin_widget_refresh_now"

        fun enqueue(context: Context) {
            val request = OneTimeWorkRequestBuilder<GerinWidgetRefreshWorker>()
                .setConstraints(
                    Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
                )
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
