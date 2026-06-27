package com.moo.beans.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class SplitterRepository(private val dataStore: DataStore<Preferences>) {

    /** The full roster of everyone ever added across receipts (append-only). Backs the "People" list. */
    val savedNames: Flow<List<String>> = dataStore.data.map { prefs ->
        prefs[PreferencesKeys.SAVED_NAMES]
            ?.split(NAME_DELIMITER)
            ?.filter { it.isNotBlank() }
            .orEmpty()
    }

    /** Just the most recently completed receipt's people. Backs the "Recent" grid; replaced each time. */
    val recentNames: Flow<List<String>> = dataStore.data.map { prefs ->
        prefs[PreferencesKeys.RECENT_NAMES]
            ?.split(NAME_DELIMITER)
            ?.filter { it.isNotBlank() }
            .orEmpty()
    }

    val defaultTipRule: Flow<SplitRule> = dataStore.data.map { prefs ->
        SplitRule.fromStorage(prefs[PreferencesKeys.DEFAULT_TIP_RULE])
    }

    val defaultTaxRule: Flow<SplitRule> = dataStore.data.map { prefs ->
        SplitRule.fromStorage(prefs[PreferencesKeys.DEFAULT_TAX_RULE])
    }

    /**
     * Saved default split rules resolved synchronously at app startup via [preload].
     * Used as the seed value for the wizard's `tipRule` / `taxRule` so the first composition
     * already has the saved value — avoiding any flash of the wrong rule on cold start.
     */
    var initialDefaultTipRule: SplitRule = SplitRule.DEFAULT
        private set
    var initialDefaultTaxRule: SplitRule = SplitRule.DEFAULT
        private set

    suspend fun preload() {
        initialDefaultTipRule = defaultTipRule.first()
        initialDefaultTaxRule = defaultTaxRule.first()
    }

    suspend fun saveNames(names: List<String>) {
        val cleaned = names.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        dataStore.edit { prefs ->
            prefs[PreferencesKeys.SAVED_NAMES] = cleaned.joinToString(NAME_DELIMITER.toString())
        }
    }

    suspend fun saveRecentNames(names: List<String>) {
        val cleaned = names.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        dataStore.edit { prefs ->
            prefs[PreferencesKeys.RECENT_NAMES] = cleaned.joinToString(NAME_DELIMITER.toString())
        }
    }

    suspend fun setDefaultTipRule(rule: SplitRule) {
        dataStore.edit { prefs ->
            prefs[PreferencesKeys.DEFAULT_TIP_RULE] = rule.name
        }
    }

    suspend fun setDefaultTaxRule(rule: SplitRule) {
        dataStore.edit { prefs ->
            prefs[PreferencesKeys.DEFAULT_TAX_RULE] = rule.name
        }
    }

    companion object {
        private const val NAME_DELIMITER = '\n'
    }
}
