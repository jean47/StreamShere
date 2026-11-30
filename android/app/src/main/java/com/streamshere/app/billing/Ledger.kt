package com.streamshere.app.billing

enum class LedgerType { INVOICE_PAID, DISCOUNT_GRANTED, REFUND, CREATOR_PAYOUT }

data class LedgerEntry(
    val id: String,
    val type: LedgerType,
    val amount: Money,
    val idempotencyKey: String,
    val at: Long = 0,
    val reference: String = ""
)

/**
 * Journal financier en ajout seul. La clé d'idempotence empêche qu'un webhook
 * rejoué (Stripe réessaie) ne compte deux fois le même mouvement.
 */
class Ledger(initial: List<LedgerEntry> = emptyList()) {

    private val entries = mutableListOf<LedgerEntry>()
    private val keys = mutableSetOf<String>()

    init {
        initial.forEach { append(it) }
    }

    fun append(entry: LedgerEntry): Boolean {
        if (!keys.add(entry.idempotencyKey)) return false
        entries += entry
        return true
    }

    fun all(): List<LedgerEntry> = entries.toList()

    fun totalOf(type: LedgerType): Money =
        Money(entries.filter { it.type == type }.sumOf { it.amount.cents })

    fun countOf(type: LedgerType): Int = entries.count { it.type == type }

    fun balanceFor(creatorId: String): Money {
        val paid = entries
            .filter { it.type == LedgerType.CREATOR_PAYOUT && it.reference == creatorId }
            .sumOf { it.amount.cents }
        val refunded = entries
            .filter { it.type == LedgerType.REFUND && it.reference == creatorId }
            .sumOf { it.amount.cents }
        return Money(paid - refunded)
    }
}
