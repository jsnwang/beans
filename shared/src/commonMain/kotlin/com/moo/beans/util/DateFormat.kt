package com.moo.beans.util

import kotlinx.datetime.LocalDate

/** Formats a date as a long, human label, e.g. "June 2 2026". Multiplatform and locale-agnostic. */
fun formatLongDate(date: LocalDate): String {
    val month = date.month.name.lowercase().replaceFirstChar { it.uppercase() }
    return "$month ${date.dayOfMonth} ${date.year}"
}
