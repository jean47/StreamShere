package com.streamshere.app.ui.content

/**
 * Contenu de la page « Aide » : questions fréquentes, explication des mises à jour,
 * coordonnées du support.
 */
object HelpContent {

    const val supportEmail = "jean47@users.noreply.github.com"

    data class Faq(val question: String, val answer: String)

    val faq: List<Faq> = listOf(
        Faq(
            "Comment créer un compte ?",
            "À l'ouverture, choisis « Créer un compte ». Il te faut un nom, un identifiant, une " +
                "adresse e-mail et un mot de passe. Le compte est créé sur ce téléphone : rien " +
                "n'est envoyé à un serveur, et la vérification par e-mail est simulée pour " +
                "l'instant."
        ),
        Faq(
            "Où sont stockées mes données ?",
            "Uniquement sur ce téléphone, dans l'espace privé de l'application. Aucune " +
                "synchronisation n'existe : si tu changes d'appareil, tu repars de zéro. Pense-y " +
                "avant de réinitialiser ton téléphone."
        ),
        Faq(
            "Pourquoi Android affiche-t-il « application non vérifiée » ?",
            "Parce que l'application ne vient pas du Play Store : Google ne connaît pas encore le " +
                "certificat du développeur, c'est tout. Ce n'est pas un virus. Tu peux continuer " +
                "l'installation en passant par « Plus d'informations » puis « Installer quand " +
                "même ». En revanche, n'installe que les fichiers téléchargés depuis la page " +
                "officielle des versions du projet."
        ),
        Faq(
            "Comment mettre à jour l'application ?",
            "Réglages → « Rechercher une mise à jour ». Si une version plus récente existe, " +
                "l'application te propose de la télécharger : le fichier arrive dans ton " +
                "navigateur, tu l'ouvres, Android installe par-dessus l'ancienne version. Tes " +
                "données sont conservées."
        ),
        Faq(
            "Les abonnements sont-ils réels ?",
            "Non. Les grades, les factures et les versements sont simulés : aucune carte " +
                "bancaire n'est demandée, aucun paiement n'est effectué. Les factures portent la " +
                "mention « simulée »."
        ),
        Faq(
            "Comment créer une communauté ?",
            "Onglet Communautés, puis le bouton « + ». Tu choisis un nom, un thème et une " +
                "description. Tu deviens fondateur et peux nommer des modérateurs."
        ),
        Faq(
            "À quoi servent les rôles ?",
            "Le fondateur peut attribuer Admin, Modérateur, Bêta testeur ou Streamer depuis " +
                "Réglages → « Rôles de l'application ». Les rôles changent ce que tu vois et ce " +
                "que tu peux faire : modération des communautés, accès au centre de contrôle des " +
                "offres, outils de créateur."
        ),
        Faq(
            "Puis-je supprimer mes données ?",
            "Oui, à trois niveaux : une publication, un message ou une communauté depuis " +
                "l'application ; tout le contenu via Réglages Android → Applications → " +
                "StreamShere → Stockage → « Effacer les données » ; et tout, définitivement, en " +
                "désinstallant."
        ),
        Faq(
            "Les lives sont-ils diffusés en vrai ?",
            "Pas encore. Les lecteurs affichent un contenu de démonstration : la diffusion réelle " +
                "arrivera avec le serveur. Les informations de direct affichées sont celles que " +
                "le créateur publie."
        ),
        Faq(
            "L'application est-elle en français uniquement ?",
            "Oui pour l'instant. Les textes sont écrits en français ; la traduction viendra plus " +
                "tard, avec le serveur."
        )
    )

    const val updateTitle = "Mises à jour"

    const val updateText =
        "Les versions sont publiées sur la page des versions du projet. L'application vérifie " +
            "elle-même s'il en existe une plus récente, mais n'installe jamais rien dans ton dos : " +
            "le téléchargement se fait dans ton navigateur, et c'est Android qui installe après " +
            "ton accord."

    const val supportTitle = "Signaler un problème"

    const val supportText =
        "Décris ce qui s'est passé, avec l'écran concerné et ce que tu attendais. Le rapport " +
            "part par e-mail, prérempli avec la version de l'application et le modèle du " +
            "téléphone : ça évite les allers-retours."

    fun reportBody(versionName: String, versionCode: Int, device: String, android: String): String =
        buildString {
            appendLine("Version : $versionName ($versionCode)")
            appendLine("Appareil : $device")
            appendLine("Android : $android")
            appendLine()
            appendLine("Ce qui s'est passé :")
            appendLine()
            appendLine("Ce que j'attendais :")
        }
}
