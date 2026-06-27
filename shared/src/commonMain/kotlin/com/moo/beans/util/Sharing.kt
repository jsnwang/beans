package com.moo.beans.util

import com.moo.beans.data.Person
import com.moo.beans.data.PersonTotal

fun formatReceiptTable(name: String, totals: List<PersonTotal>, grandTotal: Double, payer: Person?): String {
    val sb = StringBuilder()
    sb.append("🧾 ${name.ifBlank { "Receipt" }}\n")
    if (payer != null) {
        sb.append("Paid by: ${payer.name}\n")
    }
    sb.append("----------------------------\n")
    totals.forEach { total ->
        val line = "${total.person.name}: ${total.total.toMoney()}"
        sb.append("$line\n")
    }
    sb.append("----------------------------\n")
    sb.append("Grand Total: ${grandTotal.toMoney()}")
    return sb.toString()
}
