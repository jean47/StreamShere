package com.streamshere.app.billing

/**
 * Tarifs de référence du cahier des charges (§2). Ces montants sont la seule
 * source de vérité : l'interface et les tests les lisent, jamais un champ libre.
 */
enum class Grade(val label: String, val monthly: Money, val yearly: Money) {
    FREE("Gratuit", Money(0), Money(0)),
    PREMIUM("Premium", Money(599), Money(5999)),
    CREATOR("Creator", Money(999), Money(9999));

    val bundleEligible: Boolean get() = this != FREE
}

enum class CreatorTier(val label: String, val monthly: Money) {
    FAN("Fan", Money(299)),
    VIP("VIP", Money(499)),
    LEGEND("Légende", Money(999))
}
