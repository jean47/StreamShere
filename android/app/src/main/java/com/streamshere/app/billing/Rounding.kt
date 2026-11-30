package com.streamshere.app.billing

/**
 * Arrondi commercial au centime le plus proche, en arithmétique entière.
 * Aucun flottant : 2,99 € × 10 % donne exactement 0,30 €, jamais 0,29900000004.
 */
object Rounding {

    fun halfUp(numerator: Long, denominator: Long): Long {
        require(denominator > 0) { "dénominateur invalide : $denominator" }
        return if (numerator >= 0) {
            (numerator + denominator / 2) / denominator
        } else {
            -((-numerator + denominator / 2) / denominator)
        }
    }

    fun percentOf(amount: Money, percent: Long): Money =
        Money(halfUp(amount.cents * percent, 100))

    /** Part proportionnelle de [value] selon [part] / [total], arrondie au centime. */
    fun proportional(value: Money, part: Money, total: Money): Money {
        require(total.isPositive) { "total nul" }
        return Money(halfUp(value.cents * part.cents, total.cents))
    }
}
