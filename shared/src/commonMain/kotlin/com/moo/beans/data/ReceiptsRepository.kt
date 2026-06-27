package com.moo.beans.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Persists finalized [Receipt]s as a JSON array in DataStore. Newest receipts sort first.
 * A malformed/empty blob decodes to an empty list rather than throwing.
 */
class ReceiptsRepository(
    private val dataStore: DataStore<Preferences>,
    private val json: Json,
) {

    val receipts: Flow<List<Receipt>> = dataStore.data.map { prefs ->
        decode(prefs[PreferencesKeys.RECEIPTS])
    }

    val settledDebts: Flow<Set<String>> = dataStore.data.map { prefs ->
        prefs[PreferencesKeys.SETTLED_DEBTS]?.split(",")?.filter { it.isNotBlank() }?.toSet() ?: emptySet()
    }

    suspend fun settleDebt(receiptId: String, personId: String) {
        dataStore.edit { prefs ->
            val current = prefs[PreferencesKeys.SETTLED_DEBTS]?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            current.add("$receiptId:$personId")
            prefs[PreferencesKeys.SETTLED_DEBTS] = current.joinToString(",")
        }
    }

    suspend fun unsettleDebt(receiptId: String, personId: String) {
        dataStore.edit { prefs ->
            val current = prefs[PreferencesKeys.SETTLED_DEBTS]?.split(",")?.filter { it.isNotBlank() }?.toMutableSet() ?: mutableSetOf()
            current.remove("$receiptId:$personId")
            prefs[PreferencesKeys.SETTLED_DEBTS] = current.joinToString(",")
        }
    }

    suspend fun get(id: String): Receipt? =
        receipts.first().firstOrNull { it.id == id }

    /** Inserts a new receipt (newest first) or replaces an existing one in place by id. */
    suspend fun upsert(receipt: Receipt) {
        dataStore.edit { prefs ->
            val current = decode(prefs[PreferencesKeys.RECEIPTS])
            val index = current.indexOfFirst { it.id == receipt.id }
            val updated = if (index >= 0) {
                current.toMutableList().also { it[index] = receipt }
            } else {
                listOf(receipt) + current
            }
            prefs[PreferencesKeys.RECEIPTS] = json.encodeToString(updated)
        }
    }

    suspend fun delete(id: String) {
        dataStore.edit { prefs ->
            val current = decode(prefs[PreferencesKeys.RECEIPTS])
            prefs[PreferencesKeys.RECEIPTS] = json.encodeToString(current.filterNot { it.id == id })
        }
    }

    private fun decode(raw: String?): List<Receipt> =
        raw?.let { runCatching { json.decodeFromString<List<Receipt>>(it) }.getOrNull() }.orEmpty()
}
