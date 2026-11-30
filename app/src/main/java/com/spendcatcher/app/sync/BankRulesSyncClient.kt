package com.spendcatcher.app.sync

import com.spendcatcher.app.data.prefs.BankRulesStore
import com.spendcatcher.app.parser.BankRulesConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

sealed interface RulesFetchResult {
    data class Success(val config: BankRulesConfig, val rawJson: String) : RulesFetchResult
    data class Failure(val error: String) : RulesFetchResult
}

object BankRulesSyncClient {

    suspend fun fetchLatest(urlString: String = BankRulesStore.REMOTE_RULES_URL): RulesFetchResult =
        withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL(urlString)
                conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 10_000
                    readTimeout = 10_000
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    return@withContext RulesFetchResult.Failure("HTTP $code")
                }
                val rawJson = conn.inputStream.bufferedReader().use { it.readText() }
                val parsed = BankRulesConfig.fromJson(rawJson)
                RulesFetchResult.Success(parsed, rawJson)
            } catch (t: Throwable) {
                RulesFetchResult.Failure(t.message ?: "Lỗi tải quy tắc ngân hàng")
            } finally {
                conn?.disconnect()
            }
        }
}
