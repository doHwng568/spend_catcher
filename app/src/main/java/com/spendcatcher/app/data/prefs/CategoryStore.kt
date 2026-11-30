package com.spendcatcher.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.categoryDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "category_prefs"
)

/**
 * Lưu danh sách danh mục thu/chi có thể chỉnh sửa trong Cài đặt.
 */
class CategoryStore(private val context: Context) {

    companion object {
        val DEFAULT_CATEGORIES = listOf(
            "Ăn uống",
            "Đi lại",
            "Hóa đơn",
            "Mua sắm",
            "Giải trí",
            "Sức khỏe",
            "Lương",
            "Chuyển nội bộ",
            "Khác"
        )

        private val KEY_CATEGORIES_ORDERED = stringPreferencesKey("categories_ordered")
        private const val SEPARATOR = "\u001F"
    }

    val categories: Flow<List<String>> = context.categoryDataStore.data.map { prefs ->
        val raw = prefs[KEY_CATEGORIES_ORDERED]
        if (raw.isNullOrBlank()) {
            DEFAULT_CATEGORIES
        } else {
            raw.split(SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { DEFAULT_CATEGORIES }
        }
    }

    suspend fun addCategory(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        context.categoryDataStore.edit { prefs ->
            val current = parseList(prefs[KEY_CATEGORIES_ORDERED]).toMutableList()
            if (current.none { it.equals(clean, ignoreCase = true) }) {
                current.add(clean)
                prefs[KEY_CATEGORIES_ORDERED] = current.joinToString(SEPARATOR)
            }
        }
    }

    suspend fun removeCategory(name: String) {
        context.categoryDataStore.edit { prefs ->
            val current = parseList(prefs[KEY_CATEGORIES_ORDERED]).toMutableList()
            current.removeAll { it == name }
            if (current.isNotEmpty()) {
                prefs[KEY_CATEGORIES_ORDERED] = current.joinToString(SEPARATOR)
            }
        }
    }

    suspend fun resetDefaults() {
        context.categoryDataStore.edit { prefs ->
            prefs[KEY_CATEGORIES_ORDERED] = DEFAULT_CATEGORIES.joinToString(SEPARATOR)
        }
    }

    private fun parseList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return DEFAULT_CATEGORIES
        return raw.split(SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { DEFAULT_CATEGORIES }
    }
}
