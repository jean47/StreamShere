package com.streamshere.app.billing

/**
 * Verrous de sécurité commerciale (§12). Tous fermés à la construction et sans
 * setter : seule une modification explicite du code, validée par le fondateur,
 * peut les ouvrir. Aucun chemin d'exécution ne les active automatiquement.
 */
data class BillingFlags(
    val subscriptionEnabled: Boolean = false,
    val premiumEnabled: Boolean = false,
    val paymentEnabled: Boolean = false,
    val creatorSubscriptionsEnabled: Boolean = false,
    val creatorPayoutsEnabled: Boolean = false,
    val bundleEnabled: Boolean = false,
    val bundleDiscountEnabled: Boolean = false
) {
    val allDisabled: Boolean
        get() = !(subscriptionEnabled || premiumEnabled || paymentEnabled ||
            creatorSubscriptionsEnabled || creatorPayoutsEnabled ||
            bundleEnabled || bundleDiscountEnabled)

    val enabledFlags: List<String>
        get() = listOfNotNull(
            "subscriptionEnabled".takeIf { subscriptionEnabled },
            "premiumEnabled".takeIf { premiumEnabled },
            "paymentEnabled".takeIf { paymentEnabled },
            "creatorSubscriptionsEnabled".takeIf { creatorSubscriptionsEnabled },
            "creatorPayoutsEnabled".takeIf { creatorPayoutsEnabled },
            "bundleEnabled".takeIf { bundleEnabled },
            "bundleDiscountEnabled".takeIf { bundleDiscountEnabled }
        )

    companion object {
        val LOCKED = BillingFlags()
    }
}
