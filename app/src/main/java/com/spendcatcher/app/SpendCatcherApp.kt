package com.spendcatcher.app

import android.app.Application
import com.spendcatcher.app.data.db.AppDatabase
import com.spendcatcher.app.data.prefs.BankRulesStore
import com.spendcatcher.app.data.prefs.CategoryStore
import com.spendcatcher.app.data.prefs.OnboardingStore
import com.spendcatcher.app.data.prefs.PackageFilterStore
import com.spendcatcher.app.data.prefs.SyncConfigStore
import com.spendcatcher.app.parser.BankParserRegistry
import com.spendcatcher.app.sync.SyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SpendCatcherApp : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val packageFilterStore: PackageFilterStore by lazy { PackageFilterStore(this) }
    val categoryStore: CategoryStore by lazy { CategoryStore(this) }
    val syncConfigStore: SyncConfigStore by lazy { SyncConfigStore(this) }
    val onboardingStore: OnboardingStore by lazy { OnboardingStore(this) }
    val bankRulesStore: BankRulesStore by lazy { BankRulesStore(this) }
    val parserRegistry: BankParserRegistry by lazy {
        BankParserRegistry().apply {
            updateRules(bankRulesStore.bundledConfig.banks)
        }
    }

    override fun onCreate() {
        super.onCreate()
        // Giữ parserRegistry luôn đồng bộ với bộ rule mới nhất trong DataStore
        appScope.launch {
            bankRulesStore.rulesFlow.collectLatest { config ->
                parserRegistry.updateRules(config.banks)
            }
        }
        SyncScheduler.scheduleDailyRulesUpdate(this)
    }
}
