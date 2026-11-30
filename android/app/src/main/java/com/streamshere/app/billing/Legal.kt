package com.streamshere.app.billing

data class LegalSection(val title: String, val paragraphs: List<String>)

data class LegalDocument(
    val id: String,
    val title: String,
    val subtitle: String,
    val sections: List<LegalSection>
) {
    val body: String
        get() = sections.joinToString("\n") { section ->
            section.title + "\n" + section.paragraphs.joinToString("\n")
        }
}

/**
 * Textes juridiques affichés dans l'application. Ce sont des **modèles** : les champs entre
 * crochets doivent être remplis par l'éditeur avant toute vente, et l'ensemble relu par un
 * professionnel du droit. Aucun encaissement ne doit avoir lieu tant que c'est le cas —
 * `ShopReadiness` bloque l'ouverture sur ce point précis.
 */
object Legal {
    val documents: List<LegalDocument> = listOf(cgv(), mentions(), retractation(), confidentialite())

    fun byId(id: String): LegalDocument? = documents.firstOrNull { it.id == id }

    private val PLACEHOLDER = Regex("\\[[^\\]]+\\]")

    /** Champs à remplir par l'éditeur avant toute vente : raison sociale, SIRET, médiateur… */
    fun placeholders(): List<String> = documents
        .flatMap { it.sections }
        .flatMap { it.paragraphs }
        .flatMap { paragraph -> PLACEHOLDER.findAll(paragraph).map { it.value }.toList() }
        .distinct()
        .sorted()

    val isComplete: Boolean
        get() = placeholders().isEmpty()

    private fun cgv() = LegalDocument(
        id = "cgv",
        title = "Conditions générales de vente",
        subtitle = "Abonnements StreamShere — version à compléter avant ouverture",
        sections = listOf(
            LegalSection(
                "1. Objet",
                listOf(
                    "Les présentes conditions régissent la vente des abonnements StreamShere, édités par " +
                        "[RAISON SOCIALE], [FORME JURIDIQUE] au capital de [CAPITAL], immatriculée sous le " +
                        "numéro SIRET [SIRET], dont le siège est situé [ADRESSE].",
                    "Toute souscription implique l'acceptation sans réserve des présentes conditions."
                )
            ),
            LegalSection(
                "2. Prix",
                listOf(
                    "Les prix sont indiqués en euros, toutes taxes comprises (TTC), TVA française incluse. " +
                        "Le tarif applicable est celui affiché au moment de la commande.",
                    "L'éditeur peut modifier ses tarifs à tout moment ; une modification ne s'applique pas " +
                        "à un abonnement en cours avant son prochain renouvellement, et le client en est " +
                        "informé au moins trente jours à l'avance."
                )
            ),
            LegalSection(
                "3. Commande et paiement",
                listOf(
                    "La souscription s'effectue depuis l'application. Le paiement est traité par " +
                        "[PRESTATAIRE DE PAIEMENT] sur sa propre page sécurisée.",
                    "Aucune donnée de carte bancaire n'est collectée ni conservée par StreamShere : " +
                        "l'éditeur ne reçoit qu'un identifiant de transaction et le montant réglé.",
                    "L'abonnement est activé après confirmation du paiement par le prestataire."
                )
            ),
            LegalSection(
                "4. Durée et renouvellement",
                listOf(
                    "L'abonnement est souscrit pour la période choisie (mensuelle ou annuelle) et se " +
                        "renouvelle automatiquement par tacite reconduction pour une durée identique, " +
                        "sauf résiliation avant l'échéance.",
                    "Le client peut résilier à tout moment depuis l'application, sans justification ni " +
                        "pénalité. La résiliation prend effet à la fin de la période en cours, qui reste due."
                )
            ),
            LegalSection(
                "5. Droit de rétractation",
                listOf(
                    "Le client consommateur dispose de quatorze jours à compter de la souscription pour " +
                        "exercer son droit de rétractation, sans avoir à motiver sa décision.",
                    "Toutefois, conformément à l'article L221-28 13° du code de la consommation, ce droit " +
                        "ne peut plus être exercé lorsque le service a commencé, avec l'accord exprès du " +
                        "client, avant la fin du délai de rétractation.",
                    "Les modalités et le formulaire type figurent dans la notice « Droit de rétractation » " +
                        "de l'application."
                )
            ),
            LegalSection(
                "6. Accès au service",
                listOf(
                    "Le service est fourni « en l'état ». L'éditeur met en œuvre les moyens raisonnables " +
                        "pour assurer sa disponibilité, sans garantie d'absence d'interruption.",
                    "Un compte peut être suspendu en cas de manquement grave aux règles de conduite " +
                        "publiées dans l'application, sans remboursement du temps restant si le manquement " +
                        "est établi."
                )
            ),
            LegalSection(
                "7. Réclamations et médiation",
                listOf(
                    "Toute réclamation doit être adressée à [EMAIL DE CONTACT]. Une réponse est apportée " +
                        "dans un délai de quinze jours ouvrés.",
                    "À défaut d'accord, le client consommateur peut recourir gratuitement au médiateur de " +
                        "la consommation [MÉDIATEUR], dont les coordonnées sont [COORDONNÉES DU MÉDIATEUR], " +
                        "ou à la plateforme européenne de règlement en ligne des litiges."
                )
            ),
            LegalSection(
                "8. Droit applicable",
                listOf(
                    "Les présentes conditions sont soumises au droit français. Les litiges relèvent des " +
                        "juridictions françaises compétentes, sans préjudice des règles protectrices du " +
                        "consommateur."
                )
            )
        )
    )

    private fun mentions() = LegalDocument(
        id = "mentions",
        title = "Mentions légales",
        subtitle = "Éditeur, hébergement et propriété intellectuelle",
        sections = listOf(
            LegalSection(
                "Éditeur du service",
                listOf(
                    "[RAISON SOCIALE], [FORME JURIDIQUE] au capital de [CAPITAL].",
                    "Siège social : [ADRESSE]. SIRET : [SIRET]. Numéro de TVA intracommunautaire : [TVA].",
                    "Contact : [EMAIL DE CONTACT]. Directeur de la publication : [RESPONSABLE DE PUBLICATION]."
                )
            ),
            LegalSection(
                "Hébergement",
                listOf(
                    "L'application est distribuée par téléchargement direct. Les données décrites dans la " +
                        "politique de confidentialité sont stockées sur l'appareil de l'utilisateur.",
                    "Les services de paiement sont opérés par [PRESTATAIRE DE PAIEMENT], dont le siège est " +
                        "[ADRESSE DU PRESTATAIRE]."
                )
            ),
            LegalSection(
                "Propriété intellectuelle",
                listOf(
                    "La marque StreamShere, l'interface, les textes et les éléments graphiques sont la " +
                        "propriété de l'éditeur. Toute reproduction non autorisée est interdite.",
                    "Les contenus publiés par les utilisateurs restent leur propriété ; ils accordent à " +
                        "l'éditeur une licence d'affichage strictement nécessaire au fonctionnement du service."
                )
            ),
            LegalSection(
                "Signalement",
                listOf(
                    "Tout contenu illicite peut être signalé à [EMAIL DE CONTACT]. Un signalement est " +
                        "examiné dans les meilleurs délais."
                )
            )
        )
    )

    private fun retractation() = LegalDocument(
        id = "retractation",
        title = "Droit de rétractation",
        subtitle = "Quatorze jours, et comment l'exercer",
        sections = listOf(
            LegalSection(
                "Votre droit",
                listOf(
                    "Vous avez le droit de vous rétracter de votre souscription sans donner de motif, dans " +
                        "un délai de quatorze jours à compter du jour de la souscription.",
                    "Pour exercer ce droit, notifiez votre décision à [EMAIL DE CONTACT] au moyen d'une " +
                        "déclaration dénuée d'ambiguïté, ou en utilisant le formulaire ci-dessous."
                )
            ),
            LegalSection(
                "Exception : service déjà commencé",
                listOf(
                    "En souscrivant et en accédant immédiatement aux fonctions payantes, vous demandez " +
                        "expressément que le service commence avant la fin du délai de rétractation et " +
                        "reconnaissez perdre ce droit une fois le service pleinement exécuté.",
                    "Si vous n'avez pas encore utilisé les fonctions payantes, le droit de rétractation " +
                        "reste entier : la demande est traitée sans condition."
                )
            ),
            LegalSection(
                "Effets du remboursement",
                listOf(
                    "Le remboursement intervient dans les quatorze jours suivant la réception de la demande, " +
                        "par le même moyen de paiement que celui utilisé lors de la souscription.",
                    "Aucun frais n'est retenu pour ce remboursement."
                )
            ),
            LegalSection(
                "Formulaire type",
                listOf(
                    "À l'attention de [RAISON SOCIALE], [ADRESSE], [EMAIL DE CONTACT] :",
                    "« Je vous notifie par la présente ma rétractation du contrat portant sur la " +
                        "souscription de l'abonnement StreamShere. Souscrit le : [DATE]. Nom du client : " +
                        "[NOM]. Adresse : [ADRESSE DU CLIENT]. Date : [DATE]. »"
                )
            )
        )
    )

    private fun confidentialite() = LegalDocument(
        id = "confidentialite",
        title = "Données et paiements",
        subtitle = "Ce qui est traité, où, et pendant combien de temps",
        sections = listOf(
            LegalSection(
                "Ce qui est traité",
                listOf(
                    "L'éditeur reçoit l'identifiant de votre compte, la formule souscrite, la date et le " +
                        "montant de chaque paiement, ainsi que l'état de l'abonnement.",
                    "Aucune donnée de carte bancaire ne transite par StreamShere : elle est saisie " +
                        "directement chez [PRESTATAIRE DE PAIEMENT], qui est seul responsable de ce traitement."
                )
            ),
            LegalSection(
                "Base légale et durée",
                listOf(
                    "Le traitement repose sur l'exécution du contrat. Les justificatifs de paiement sont " +
                        "conservés dix ans, conformément aux obligations comptables françaises.",
                    "Les données d'abonnement sont supprimées dans les trois mois suivant la fin du compte."
                )
            ),
            LegalSection(
                "Vos droits",
                listOf(
                    "Vous disposez d'un droit d'accès, de rectification, d'effacement, de limitation et " +
                        "d'opposition. Ces droits s'exercent à [EMAIL DE CONTACT].",
                    "Vous pouvez introduire une réclamation auprès de la CNIL (www.cnil.fr)."
                )
            ),
            LegalSection(
                "Sous-traitants",
                listOf(
                    "Prestataire de paiement : [PRESTATAIRE DE PAIEMENT]. Hébergement des services " +
                        "techniques : [HÉBERGEUR]."
                )
            )
        )
    )
}
