package com.spendcatcher.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.onboardingDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "onboarding_prefs"
)

class OnboardingStore(private val context: Context) {

    companion object {
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        private val KEY_LAST_REMINDER_AT = longPreferencesKey("last_reminder_at")
    }

    val onboardingDone: Flow<Boolean> = context.onboardingDataStore.data.map { prefs ->
        prefs[KEY_ONBOARDING_DONE] ?: false
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.onboardingDataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_DONE] = done
        }
    }

    suspend fun getLastReminderAt(): Long {
        return context.onboardingDataStore.data.first()[KEY_LAST_REMINDER_AT] ?: 0L
    }

    suspend fun setLastReminderAt(timestampMs: Long) {
        context.onboardingDataStore.edit { prefs ->
            prefs[KEY_LAST_REMINDER_AT] = timestampMs
        }
    }
}
