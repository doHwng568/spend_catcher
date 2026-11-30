package com.spendcatcher.app.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.spendcatcher.app.SpendCatcherApp
import com.spendcatcher.app.data.db.SyncStatus

/**
 * Worker chạy nền đồng bộ các giao dịch chưa đẩy lên Google Sheet.
 */
class SheetSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as SpendCatcherApp
        val config = app.syncConfigStore.getConfig()
        if (!config.isConfigured) {
            return Result.success()
        }

        val dao = app.database.transactionDao()
        val pending = dao.getPendingOrFailedSync()
        if (pending.isEmpty()) {
            return Result.success()
        }

        var hasTransientFailure = false
        for (tx in pending) {
            when (val res = SheetSyncClient.syncTransaction(config.webAppUrl, config.secretToken, tx)) {
                is SyncCallResult.Success -> {
                    dao.updateSyncStatus(tx.id, SyncStatus.SYNCED)
                }
                is SyncCallResult.Failure -> {
                    dao.updateSyncStatus(tx.id, SyncStatus.FAILED)
                    if (res.isTransient) {
                        hasTransientFailure = true
                    }
                }
            }
        }

        return if (hasTransientFailure) Result.retry() else Result.success()
    }
}
