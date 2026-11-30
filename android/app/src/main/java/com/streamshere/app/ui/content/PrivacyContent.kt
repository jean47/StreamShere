package com.streamshere.app.ui.content

/**
 * Contenu de la page « Confidentialité ».
 * Source de vérité : `docs/play/politique-confidentialite.md` — toute correction doit être
 * reportée aux deux endroits.
 */
object PrivacyContent {

    const val updated = "27 novembre 2026"

    const val summary =
        "StreamShere ne collecte aucune donnée personnelle. Tout ce que tu saisis reste sur ce " +
            "téléphone. Aucune information n'est envoyée à un serveur StreamShere, parce qu'il " +
            "n'existe pas encore de serveur StreamShere."

    data class Section(val title: String, val paragraphs: List<String>)

    val sections: List<Section> = listOf(
        Section(
            title = "Qui est responsable",
            paragraphs = listOf(
                "StreamShere est un projet indépendant développé par Jean (jean47).",
                "Contact : jean47@users.noreply.github.com"
            )
        ),
        Section(
            title = "Quelles données sont traitées",
            paragraphs = listOf(
                "Données saisies dans l'application : nom, identifiant, biographie, photo de " +
                    "profil, publications, messages, communautés, réglages. Elles sont " +
                    "enregistrées uniquement dans le stockage privé de l'application, sur ton " +
                    "téléphone. Elles ne quittent pas l'appareil et ne sont transmises à personne.",
                "Aucune donnée technique collectée : pas de compte distant, pas d'identifiant " +
                    "publicitaire, pas d'outil de mesure d'audience, pas de rapport de plantage " +
                    "automatique, pas de géolocalisation.",
                "Aucune publicité, aucun traceur tiers : l'application n'intègre ni régie " +
                    "publicitaire ni kit de suivi."
            )
        ),
        Section(
            title = "Les seuls échanges réseau",
            paragraphs = listOf(
                "L'application contacte GitHub (github.com, api.github.com) à deux moments.",
                "Recherche de mise à jour : elle lit un fichier public (latest.json) qui contient " +
                    "le numéro de la dernière version et son adresse de téléchargement. La requête " +
                    "ne contient aucune donnée personnelle. Comme pour toute connexion à un site " +
                    "web, GitHub reçoit techniquement l'adresse IP de l'appareil et l'heure de la " +
                    "requête, et applique sa propre politique de confidentialité.",
                "Téléchargement d'une mise à jour : il s'effectue dans ton navigateur, sur ta " +
                    "demande, depuis la page des versions publiées.",
                "Aucun autre domaine n'est contacté."
            )
        ),
        Section(
            title = "Ce que tu peux supprimer, et comment",
            paragraphs = listOf(
                "Effacer une publication, un message, une communauté : depuis l'application.",
                "Tout effacer : Réglages Android → Applications → StreamShere → Stockage → " +
                    "Effacer les données.",
                "Désinstaller : supprime définitivement l'ensemble des données locales.",
                "Comme il n'existe aucune copie distante, la suppression est immédiate et totale."
            )
        ),
        Section(
            title = "Enfants",
            paragraphs = listOf(
                "L'application n'est pas destinée aux enfants de moins de 13 ans et ne collecte " +
                    "aucune donnée les concernant."
            )
        ),
        Section(
            title = "Tes droits",
            paragraphs = listOf(
                "Le règlement général sur la protection des données (RGPD) te donne des droits " +
                    "d'accès, de rectification, d'effacement, de limitation, d'opposition et de " +
                    "portabilité. Comme aucune donnée n'est détenue par StreamShere, ces droits " +
                    "s'exercent directement sur ton téléphone : tu as la maîtrise complète des " +
                    "informations enregistrées.",
                "Pour toute question, écris à l'adresse de contact ci-dessus."
            )
        ),
        Section(
            title = "Modifications",
            paragraphs = listOf(
                "Cette politique évoluera avec l'arrivée d'un serveur : hébergement des comptes, " +
                    "synchronisation entre appareils, messagerie entre utilisateurs. Toute " +
                    "version qui collectera des données le dira explicitement ici, avant sa mise " +
                    "en ligne, avec la date de la nouvelle version."
            )
        )
    )
}
