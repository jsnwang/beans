package com.moo.beans.data

import kotlinx.datetime.Clock
import kotlinx.serialization.Serializable
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
internal fun newId(): String = Uuid.random().toString()

/** Current wall-clock time as epoch milliseconds. Used to stamp newly saved receipts. */
fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

@Serializable
data class Person(
    val id: String = newId(),
    val name: String,
)

@Serializable
data class LineItem(
    val id: String = newId(),
    val description: String,
    val price: Double,
    val assignedTo: Set<String> = emptySet(),
)

data class PersonTotal(
    val person: Person,
    val subtotal: Double,
    val taxShare: Double,
    val tipShare: Double,
) {
    val total: Double get() = subtotal + taxShare + tipShare
}
