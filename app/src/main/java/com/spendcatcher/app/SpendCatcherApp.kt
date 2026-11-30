package com.spendcatcher.app

import android.app.Application
import com.spendcatcher.app.data.db.AppDatabase
import com.spendcatcher.app.data.prefs.CategoryStore
import com.spendcatcher.app.data.prefs.OnboardingStore
import com.spendcatcher.app.data.prefs.PackageFilterStore
import com.spendcatcher.app.data.prefs.SyncConfigStore
import com.spendcatcher.app.parser.BankParserRegistry

class SpendCatcherApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val packageFilterStore: PackageFilterStore by lazy { PackageFilterStore(this) }
    val categoryStore: CategoryStore by lazy { CategoryStore(this) }
    val syncConfigStore: SyncConfigStore by lazy { SyncConfigStore(this) }
    val onboardingStore: OnboardingStore by lazy { OnboardingStore(this) }
    val parserRegistry: BankParserRegistry by lazy { BankParserRegistry() }
}
