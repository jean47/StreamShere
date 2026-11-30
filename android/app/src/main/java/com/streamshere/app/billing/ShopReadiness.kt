package com.streamshere.app.billing

/**
 * Conditions à réunir avant d'ouvrir la boutique. Chaque ligne est vérifiable : tant qu'une seule
 * est fausse, `canOpen` est faux et les plans restent inactifs. C'est ce qui empêche d'activer la
 * vente par simple changement d'un booléen.
 */
data class ReadinessItem(
    val id: String,
    val title: String,
    val detail: String,
    val done: Boolean
)

data class ReadinessInput(
    val legalFilled: Boolean = Legal.isComplete,
    val withdrawalNotice: Boolean = Legal.byId("retractation") != null,
    val privacyNotice: Boolean = Legal.byId("confidentialite") != null,
    val providerConfigured: Boolean = false,
    val authVerification: Boolean = false,
    val persistence: Boolean = false,
    val renewalAndCancellation: Boolean = false
)

object ShopReadiness {
    fun items(input: ReadinessInput = ReadinessInput()): List<ReadinessItem> = listOf(
        ReadinessItem(
            id = "legal",
            title = "Mentions légales complètes",
            detail = "Raison sociale, SIRET, TVA, adresse, contact et médiateur renseignés.",
            done = input.legalFilled
        ),
        ReadinessItem(
            id = "withdrawal",
            title = "Droit de rétractation expliqué",
            detail = "Quatorze jours, exception du service déjà commencé, formulaire type.",
            done = input.withdrawalNotice
        ),
        ReadinessItem(
            id = "privacy",
            title = "Données de paiement décrites",
            detail = "Ce qui est conservé, pendant combien de temps, et par qui.",
            done = input.privacyNotice
        ),
        ReadinessItem(
            id = "provider",
            title = "Prestataire de paiement branché",
            detail = "Compte marchand ouvert, guichet de paiement actif, clé côté serveur.",
            done = input.providerConfigured
        ),
        ReadinessItem(
            id = "auth",
            title = "Jetons utilisateur vérifiés",
            detail = "Le serveur identifie l'acheteur autrement qu'en le croyant sur parole.",
            done = input.authVerification
        ),
        ReadinessItem(
            id = "persistence",
            title = "Abonnements persistés",
            detail = "Un redémarrage du serveur ne doit pas effacer un abonnement payé.",
            done = input.persistence
        ),
        ReadinessItem(
            id = "renewal",
            title = "Renouvellement et résiliation réglés",
            detail = "Échéance, tacite reconduction, résiliation en cours de période.",
            done = input.renewalAndCancellation
        )
    )

    fun canOpen(input: ReadinessInput = ReadinessInput()): Boolean = items(input).all { it.done }

    fun progress(input: ReadinessInput = ReadinessInput()): String {
        val list = items(input)
        return "${list.count { it.done }}/${list.size}"
    }
}
