package com.spendcatcher.app.data.prefs

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SyncConfig(
    val webAppUrl: String = "",
    val secretToken: String = ""
) {
    val isConfigured: Boolean
        get() = webAppUrl.startsWith("https://", ignoreCase = true) && secretToken.isNotBlank()
}

/**
 * Lưu URL Google Apps Script Web App và Secret Token trong EncryptedSharedPreferences.
 */
class SyncConfigStore(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context.applicationContext,
            "spend_catcher_sync_secure",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val _configFlow = MutableStateFlow(readFromPrefs())
    val configFlow: StateFlow<SyncConfig> = _configFlow.asStateFlow()

    fun getConfig(): SyncConfig = readFromPrefs()

    fun saveConfig(webAppUrl: String, secretToken: String) {
        val cleanUrl = webAppUrl.trim()
        val cleanToken = secretToken.trim()
        prefs.edit()
            .putString(KEY_WEB_APP_URL, cleanUrl)
            .putString(KEY_SECRET_TOKEN, cleanToken)
            .apply()
        _configFlow.value = SyncConfig(cleanUrl, cleanToken)
    }

    private fun readFromPrefs(): SyncConfig {
        return SyncConfig(
            webAppUrl = prefs.getString(KEY_WEB_APP_URL, "").orEmpty(),
            secretToken = prefs.getString(KEY_SECRET_TOKEN, "").orEmpty()
        )
    }

    companion object {
        private const val KEY_WEB_APP_URL = "web_app_url"
        private const val KEY_SECRET_TOKEN = "secret_token"
    }
}
