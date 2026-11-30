package com.spendcatcher.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.filterDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "package_filter_prefs"
)

data class PresetBankApp(
    val label: String,
    val packageName: String
)

/**
 * Lưu danh sách package name cần theo dõi và chế độ ghi tất cả thông báo (debug).
 */
class PackageFilterStore(private val context: Context) {

    companion object {
        val PRESET_APPS = listOf(
            PresetBankApp("TPBank Mobile", "com.tpb.mb.gprsandroid"),
            PresetBankApp("Techcombank Mobile", "vn.com.techcombank.bb.app"),
            PresetBankApp("Techcombank F@st Mobile (cũ)", "com.techcombank.fastmobile"),
            PresetBankApp("MoMo", "com.mservice.momotransfer")
        )

        val DEFAULT_PACKAGES: Set<String> = PRESET_APPS.map { it.packageName }.toSet()

        private val KEY_TRACKED_PACKAGES = stringSetPreferencesKey("tracked_packages")
        private val KEY_KNOWN_REMOTE_PACKAGES = stringSetPreferencesKey("known_remote_packages")
        private val KEY_LOG_ALL_APPS = booleanPreferencesKey("log_all_apps")
    }

    val trackedPackages: Flow<Set<String>> = context.filterDataStore.data.map { prefs ->
        prefs[KEY_TRACKED_PACKAGES] ?: DEFAULT_PACKAGES
    }

    val logAllApps: Flow<Boolean> = context.filterDataStore.data.map { prefs ->
        prefs[KEY_LOG_ALL_APPS] ?: false
    }

    suspend fun shouldCapture(packageName: String): Boolean {
        val prefs = context.filterDataStore.data.first()
        val logAll = prefs[KEY_LOG_ALL_APPS] ?: false
        if (logAll) return true
        val allowed = prefs[KEY_TRACKED_PACKAGES] ?: DEFAULT_PACKAGES
        return packageName in allowed
    }

    suspend fun setPackageEnabled(packageName: String, enabled: Boolean) {
        val clean = packageName.trim()
        if (clean.isEmpty()) return
        context.filterDataStore.edit { prefs ->
            val current = (prefs[KEY_TRACKED_PACKAGES] ?: DEFAULT_PACKAGES).toMutableSet()
            if (enabled) {
                current.add(clean)
            } else {
                current.remove(clean)
            }
            prefs[KEY_TRACKED_PACKAGES] = current
        }
    }

    suspend fun setLogAllApps(enabled: Boolean) {
        context.filterDataStore.edit { prefs ->
            prefs[KEY_LOG_ALL_APPS] = enabled
        }
    }

    suspend fun resetDefaults() {
        context.filterDataStore.edit { prefs ->
            prefs[KEY_TRACKED_PACKAGES] = DEFAULT_PACKAGES
            prefs[KEY_LOG_ALL_APPS] = false
        }
    }

    /**
     * Tự động bật theo dõi các package ngân hàng mới được bổ sung từ file bank_rules.json từ xa
     * (chỉ tự bật lần đầu khi phát hiện package mới để tôn trọng lựa chọn tắt của người dùng).
     */
    suspend fun registerNewRemotePackages(packages: Set<String>) {
        if (packages.isEmpty()) return
        context.filterDataStore.edit { prefs ->
            val known = (prefs[KEY_KNOWN_REMOTE_PACKAGES] ?: DEFAULT_PACKAGES).toMutableSet()
            val tracked = (prefs[KEY_TRACKED_PACKAGES] ?: DEFAULT_PACKAGES).toMutableSet()
            var changed = false
            for (pkg in packages) {
                if (pkg !in known) {
                    known.add(pkg)
                    tracked.add(pkg)
                    changed = true
                }
            }
            if (changed) {
                prefs[KEY_KNOWN_REMOTE_PACKAGES] = known
                prefs[KEY_TRACKED_PACKAGES] = tracked
            }
        }
    }
}
