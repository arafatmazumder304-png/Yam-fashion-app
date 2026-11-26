package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.maisonDataStore by preferencesDataStore(name = "maison_noir_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val SEARCH_HISTORY = stringPreferencesKey("search_history")
        val RECENTLY_VIEWED = stringPreferencesKey("recently_viewed")
        val DARK_MODE_OVERRIDE = stringPreferencesKey("dark_mode_override") // SYSTEM, LIGHT, DARK
    }

    val onboardingDone: Flow<Boolean> = context.maisonDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_DONE] ?: false
    }

    val searchHistory: Flow<List<String>> = context.maisonDataStore.data.map { prefs ->
        val raw = prefs[Keys.SEARCH_HISTORY].orEmpty()
        if (raw.isBlank()) emptyList() else raw.split("||").filter { it.isNotBlank() }
    }

    val recentlyViewedIds: Flow<List<String>> = context.maisonDataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENTLY_VIEWED].orEmpty()
        if (raw.isBlank()) emptyList() else raw.split("||").filter { it.isNotBlank() }
    }

    val themeMode: Flow<String> = context.maisonDataStore.data.map { prefs ->
        prefs[Keys.DARK_MODE_OVERRIDE] ?: "SYSTEM"
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.maisonDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun addSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        context.maisonDataStore.edit { prefs ->
            val current = prefs[Keys.SEARCH_HISTORY].orEmpty()
                .split("||")
                .filter { it.isNotBlank() && !it.equals(clean, ignoreCase = true) }
            val updated = (listOf(clean) + current).take(8)
            prefs[Keys.SEARCH_HISTORY] = updated.joinToString("||")
        }
    }

    suspend fun clearSearchHistory() {
        context.maisonDataStore.edit { it.remove(Keys.SEARCH_HISTORY) }
    }

    suspend fun recordProductViewed(productId: String) {
        if (productId.isBlank()) return
        context.maisonDataStore.edit { prefs ->
            val current = prefs[Keys.RECENTLY_VIEWED].orEmpty()
                .split("||")
                .filter { it.isNotBlank() && it != productId }
            val updated = (listOf(productId) + current).take(10)
            prefs[Keys.RECENTLY_VIEWED] = updated.joinToString("||")
        }
    }

    suspend fun setThemeMode(mode: String) {
        context.maisonDataStore.edit { it[Keys.DARK_MODE_OVERRIDE] = mode }
    }
}
