package me.mytkyaw.markit.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

class VaultSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val syncManager = VaultSyncManager.getInstance(applicationContext)
        val repository = syncManager.repository
        if (!repository.isConfigured || !repository.hasStoredSession) {
            return Result.success()
        }

        val statusFlow = repository.sessionStatusFlow
        if (statusFlow != null) {
            withTimeoutOrNull(10_000L) {
                statusFlow.first { it !is SessionStatus.Initializing }
            }
        }

        val userId = repository.currentUserId()
            ?: repository.loadCachedSessionUserId()
            ?: syncManager.localStore.getLastUserId()
            ?: return Result.success()

        return when (syncManager.syncNow(userId)) {
            is SyncOutcome.Success,
            SyncOutcome.SchemaMissing,
            -> Result.success()

            is SyncOutcome.RetryLater -> Result.retry()
            is SyncOutcome.Error -> if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }
}
