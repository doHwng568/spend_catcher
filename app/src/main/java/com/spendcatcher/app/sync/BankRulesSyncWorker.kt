package com.spendcatcher.app.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.spendcatcher.app.SpendCatcherApp

/**
 * Worker định kỳ tải bank_rules.json từ GitHub để cập nhật parser ngân hàng mới
 * mà không cần build lại app.
 */
class BankRulesSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as SpendCatcherApp
        return when (val res = BankRulesSyncClient.fetchLatest()) {
            is RulesFetchResult.Success -> {
                val saved = app.bankRulesStore.saveRemoteRules(res.rawJson)
                app.parserRegistry.updateRules(saved.banks)
                app.packageFilterStore.registerNewRemotePackages(saved.allPackages)
                Result.success()
            }
            is RulesFetchResult.Failure -> Result.retry()
        }
    }
}
