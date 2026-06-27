package com.moo.beans.data

import kotlinx.serialization.Serializable

/** How a shared amount (tip or tax) is divided between people. */
@Serializable
enum class SplitRule {
    /** Each person pays an equal share. */
    Even,

    /** Each person pays in proportion to their assigned item subtotal. */
    Proportional;

    companion object {
        val DEFAULT: SplitRule = Proportional

        fun fromStorage(value: String?): SplitRule =
            entries.firstOrNull { it.name == value } ?: DEFAULT
    }
}
