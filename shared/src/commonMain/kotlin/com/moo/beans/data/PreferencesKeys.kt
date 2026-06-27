package com.moo.beans.data

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object PreferencesKeys {
    val TIP_PERCENT = intPreferencesKey("tip_percent")
    val LOCK = booleanPreferencesKey("locked")
    val TIP_MIN = intPreferencesKey("tip_min")
    val TIP_MAX = intPreferencesKey("tip_max")
    val DARK_MODE = stringPreferencesKey("dark_mode")
    val SAVED_NAMES = stringPreferencesKey("saved_names")
    val RECENT_NAMES = stringPreferencesKey("recent_names")
    val DEFAULT_TIP_RULE = stringPreferencesKey("default_tip_rule")
    val DEFAULT_TAX_RULE = stringPreferencesKey("default_tax_rule")
    val RECEIPTS = stringPreferencesKey("receipts")
    val SETTLED_DEBTS = stringPreferencesKey("settled_debts")
    val OFFLINE_MODEL_READY = booleanPreferencesKey("offline_model_ready")
    val OFFLINE_MODEL_ID = stringPreferencesKey("offline_model_id")
}
