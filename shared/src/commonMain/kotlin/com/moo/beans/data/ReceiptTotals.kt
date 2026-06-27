package com.moo.beans.data

/**
 * Computes each person's share of a receipt: their assigned-item subtotal plus a share of tax and
 * tip determined by [taxRule] / [tipRule]. Shared by the live wizard state and saved [Receipt]s.
 */
fun computeTotals(
    items: List<LineItem>,
    people: List<Person>,
    tax: Double,
    tip: Double,
    tipRule: SplitRule,
    taxRule: SplitRule,
): List<PersonTotal> {
    val subtotals: Map<String, Double> = people.associate { person ->
        person.id to items
            .filter { person.id in it.assignedTo }
            .sumOf { it.price / it.assignedTo.size }
    }
    val assignedSum = subtotals.values.sum()
    val evenShare = 1.0 / people.size.coerceAtLeast(1)

    fun share(rule: SplitRule, personId: String): Double = when (rule) {
        SplitRule.Even -> evenShare
        SplitRule.Proportional ->
            if (assignedSum > 0.0) (subtotals[personId] ?: 0.0) / assignedSum else evenShare
    }

    return people.map { person ->
        val subtotal = subtotals[person.id] ?: 0.0
        PersonTotal(
            person = person,
            subtotal = subtotal,
            taxShare = tax * share(taxRule, person.id),
            tipShare = tip * share(tipRule, person.id),
        )
    }
}
