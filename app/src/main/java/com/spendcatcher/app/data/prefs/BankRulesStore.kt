package com.spendcatcher.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.spendcatcher.app.parser.BankRulesConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.bankRulesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "bank_rules_prefs"
)

/**
 * Lưu cache cấu hình parser các ngân hàng (bank_rules.json) tải từ GitHub
 * và fallback về bản mặc định đóng gói trong assets/bank_rules.json.
 */
class BankRulesStore(private val context: Context) {

    companion object {
        const val REMOTE_RULES_URL =
            "https://raw.githubusercontent.com/doHwng568/spend_catcher/main/bank_rules.json"

        private val KEY_RULES_JSON = stringPreferencesKey("rules_json")
        private val KEY_LAST_UPDATED = longPreferencesKey("last_updated_at")
    }

    val bundledConfig: BankRulesConfig by lazy {
        val json = context.assets.open("bank_rules.json").bufferedReader().use { it.readText() }
        BankRulesConfig.fromJson(json)
    }

    val rulesFlow: Flow<BankRulesConfig> = context.bankRulesDataStore.data.map { prefs ->
        val cached = prefs[KEY_RULES_JSON]
        if (cached.isNullOrBlank()) {
            bundledConfig
        } else {
            runCatching { BankRulesConfig.fromJson(cached) }.getOrDefault(bundledConfig)
        }
    }

    val lastUpdatedAtFlow: Flow<Long> = context.bankRulesDataStore.data.map { prefs ->
        prefs[KEY_LAST_UPDATED] ?: 0L
    }

    suspend fun getCurrentRules(): BankRulesConfig = rulesFlow.first()

    suspend fun saveRemoteRules(jsonText: String): BankRulesConfig {
        val parsed = BankRulesConfig.fromJson(jsonText)
        context.bankRulesDataStore.edit { prefs ->
            prefs[KEY_RULES_JSON] = jsonText
            prefs[KEY_LAST_UPDATED] = System.currentTimeMillis()
        }
        return parsed
    }
}
