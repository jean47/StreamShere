package com.streamshere.app.billing

/**
 * Vitrine publique des abonnements. Tant que [status] vaut [ShopStatus.OPENING_SOON], aucun plan
 * n'est achetable : [purchase] refuse tout, et l'interface affiche le refus au lieu d'un bouton
 * actif. Ouvrir la boutique demandera un prestataire de paiement et un serveur pour valider
 * l'activation — une clé de paiement ne peut pas vivre dans l'APK, qui se décompile.
 */
enum class ShopStatus(val label: String, val explanation: String) {
    OPENING_SOON(
        "Ouverture prochaine",
        "La boutique n'est pas encore ouverte. Les tarifs sont affichés à titre indicatif : " +
            "aucun paiement n'est possible et aucun abonnement ne s'active."
    );

    val canPurchase: Boolean get() = false
}

data class ShopPlan(
    val id: String,
    val title: String,
    val subtitle: String,
    val monthly: String,
    val yearly: String?,
    val perks: List<String>,
    val available: Boolean
)

sealed interface ShopPurchase {
    data class Refused(val reason: String) : ShopPurchase
    data class Accepted(val planId: String) : ShopPurchase
}

object Shop {
    val STATUS: ShopStatus = ShopStatus.OPENING_SOON

    fun plans(): List<ShopPlan> = Grade.entries.map { grade ->
        ShopPlan(
            id = grade.name.lowercase(),
            title = grade.label,
            subtitle = when (grade) {
                Grade.FREE -> "Le socle : publier, commenter, suivre des créateurs"
                Grade.PREMIUM -> "Badge, thèmes exclusifs et priorité sur les directs"
                Grade.CREATOR -> "Abonnés payants, statistiques et rôle créateur"
            },
            monthly = if (grade.monthly.cents == 0L) "Inclus" else "${grade.monthly.formatFr()} / mois TTC",
            yearly = if (grade.yearly.cents == 0L) null else "${grade.yearly.formatFr()} / an TTC",
            perks = perksFor(grade),
            available = false
        )
    }

    fun creatorTiers(): List<ShopPlan> = CreatorTier.entries.map { tier ->
        ShopPlan(
            id = tier.name.lowercase(),
            title = tier.label,
            subtitle = "Abonnement à un créateur",
            monthly = "${tier.monthly.formatFr()} / mois TTC",
            yearly = null,
            perks = emptyList(),
            available = false
        )
    }

    fun purchase(planId: String): ShopPurchase = ShopPurchase.Refused(
        "Ouverture prochaine : aucun abonnement ne peut être activé pour « $planId »."
    )

    private fun perksFor(grade: Grade): List<String> = when (grade) {
        Grade.FREE -> listOf("Fil, PULSE et commentaires", "Communautés publiques")
        Grade.PREMIUM -> listOf("Badge Premium", "Thèmes exclusifs", "Priorité sur les directs")
        Grade.CREATOR -> listOf("Abonnés payants", "Statistiques de revenus", "Rôle créateur vérifié")
    }
}
