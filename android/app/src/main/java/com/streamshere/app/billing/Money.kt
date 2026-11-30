package com.streamshere.app.billing

/**
 * Montant en centimes. Aucun calcul monétaire ne passe par un Double :
 * les arrondis sont explicites dans [Rounding].
 */
@JvmInline
value class Money(val cents: Long) : Comparable<Money> {

    operator fun plus(other: Money) = Money(cents + other.cents)
    operator fun minus(other: Money) = Money(cents - other.cents)
    operator fun times(factor: Long) = Money(cents * factor)

    override fun compareTo(other: Money) = cents.compareTo(other.cents)

    val isZero: Boolean get() = cents == 0L
    val isPositive: Boolean get() = cents > 0L

    fun formatFr(): String {
        val sign = if (cents < 0) "-" else ""
        val absolute = if (cents < 0) -cents else cents
        val euros = absolute / 100
        val remainder = absolute % 100
        return "$sign$euros,${remainder.toString().padStart(2, '0')} €"
    }

    override fun toString() = formatFr()

    companion object {
        val ZERO = Money(0)

        fun of(cents: Long) = Money(cents)

        fun euros(value: Long) = Money(value * 100)

        fun parse(text: String): Money {
            val cleaned = text.trim().replace("€", "").replace(" ", "").replace(',', '.')
            require(cleaned.isNotEmpty()) { "montant vide" }
            val negative = cleaned.startsWith("-")
            val digits = cleaned.removePrefix("-")
            val parts = digits.split('.')
            require(parts.size <= 2) { "montant invalide : $text" }
            val whole = parts[0].ifEmpty { "0" }.toLong()
            val decimals = if (parts.size == 2) parts[1].padEnd(2, '0').take(2) else "00"
            val absolute = whole * 100 + decimals.toLong()
            return Money(if (negative) -absolute else absolute)
        }
    }
}
