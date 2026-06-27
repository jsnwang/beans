package com.moo.beans.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class ThemeRepository(private val dataStore: DataStore<Preferences>) {

    val darkPreference: Flow<DarkModePreference> = dataStore.data.map { prefs ->
        DarkModePreference.fromStorage(prefs[PreferencesKeys.DARK_MODE])
    }

    /**
     * The value of [darkPreference] resolved synchronously at app startup via [preload].
     * Used as the `initialValue` for `collectAsStateWithLifecycle` so the very first composition
     * already has the saved preference — avoiding a brief flash of the wrong theme on cold start.
     * Falls back to [DarkModePreference.DEFAULT] until [preload] runs.
     */
    var initialDarkPreference: DarkModePreference = DarkModePreference.DEFAULT
        private set

    suspend fun preload() {
        initialDarkPreference = darkPreference.first()
    }

    suspend fun setDarkPreference(preference: DarkModePreference) {
        dataStore.edit { prefs ->
            prefs[PreferencesKeys.DARK_MODE] = preference.name
        }
    }
}
