package com.moo.beans.viewmodel

import com.moo.beans.data.DarkModePreference
import com.moo.beans.data.SplitRule

data class SettingsUiState(
    val tipMin: Int = 10,
    val tipMax: Int = 20,
    val darkMode: DarkModePreference = DarkModePreference.DEFAULT,
    val defaultTipRule: SplitRule = SplitRule.DEFAULT,
    val defaultTaxRule: SplitRule = SplitRule.DEFAULT,
)
