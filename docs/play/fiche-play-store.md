# Fiche Play Store — StreamShere

Contenu prêt à coller dans Play Console. Limites imposées par Google entre parenthèses.

## Identité

| Champ | Valeur |
| --- | --- |
| Nom de l'application (30 car.) | `StreamShere` |
| Nom du package | `com.streamshere.app.v2` (identifiant de la variante release, installable côte à côte avec la 0.9.6) |
| Catégorie | Social |
| Type | Application |
| Gratuit / payant | Gratuit |
| Publicité | Aucune |
| Achats intégrés | Aucun (les abonnements sont simulés dans cette version) |
| Langue par défaut | Français (fr-FR) |
| Coordonnées | `jean47@users.noreply.github.com` |
| Site web | `https://github.com/jean47/StreamShere` |
| Politique de confidentialité | `docs/play/politique-confidentialite.md` (à publier, voir `plan-de-mise-en-ligne.md`) |

## Description courte (80 caractères)

```
Le réseau social des streamers : lives, communautés, messages et profils.
```

## Description complète (4 000 caractères)

```
StreamShere réunit ce qu'un streamer et son public éparpillent aujourd'hui entre plusieurs applications : un fil d'actualité, un espace de découverte, les lives, les communautés, la messagerie et les profils.

STREAM • SHARE • CONNECT

CE QUE TU TROUVES DANS L'APPLICATION

Un accueil personnalisé
Ton fil réunit les publications des créateurs et des communautés que tu suis. Tu vois en un coup d'œil qui est en direct et ce qui bouge dans tes cercles.

Un espace de découverte
Parcours les créateurs et les communautés par thème : jeux vidéo, musique, création, événements. Tu trouves de nouveaux lives sans dépendre d'un algorithme opaque.

Les lives
Chaque créateur a sa page de direct : titre, catégorie, nombre de spectateurs, chat. Les créateurs qui diffusent avec Camton Live apparaissent avec leurs informations de diffusion à jour.

Les communautés
Crée une communauté, choisis son thème, invite tes spectateurs, publie des annonces. Chaque communauté a ses rôles : fondateur, modérateur, membre.

La messagerie
Des conversations privées avec les créateurs et les membres de tes communautés.

Des profils personnalisables
Photo, bannière, biographie, liens vers tes plateformes, statistiques de création.

Les abonnements
Des grades pour soutenir un créateur et débloquer ses avantages. Les offres sont lisibles : ce que tu paies, ce que tu obtiens, ce que tu économises avec une offre combinée.

POUR QUI
Streamers débutants ou confirmés, créateurs de contenu, spectateurs, communautés de jeux vidéo, organisateurs d'événements.

CE QUE L'APPLICATION NE FAIT PAS
Elle ne promet pas de « live garanti » : elle affiche ce que le créateur publie. Elle ne revend pas tes données et n'affiche aucune publicité.

L'application est en développement actif. Certaines fonctions sont encore en préparation et signalées comme telles dans l'interface. Vos retours orientent la suite : le bouton « Signaler un problème » dans les réglages ouvre un rapport prérempli.

StreamShere — Stream, Share, Connect.
```

## Éléments graphiques

| Élément | Fichier | Format exigé |
| --- | --- | --- |
| Icône | `assets/icone-512.png` | 512 × 512, PNG 32 bits, opaque |
| Graphique de présentation | `assets/banniere-1024x500.png` | 1024 × 500, PNG ou JPEG |
| Captures téléphone | `assets/captures/capture-1…5.png` | 1080 × 1920, 2 minimum, 8 maximum |
| Captures tablette | à produire | 1 080 × 1 920 ou plus, si l'app est déclarée compatible |

Régénération : `python3 scripts/play-assets.py` (après `./gradlew :app:testDebugUnitTest`).

## Déclaration « Sécurité des données »

Voir `securite-des-donnees.md`. Résumé : aucune donnée collectée, aucune donnée partagée, aucun identifiant publicitaire.

## Classement du contenu

Voir `classement-et-public.md`.

## Accès à l'application (obligatoire pour la revue)

La revue doit pouvoir entrer dans l'application sans créer de compte :

```
Identifiant : testeur@streamshere.app
Mot de passe : StreamShere2026
```

Ce compte de démonstration ne doit pas exposer de données réelles. À recréer dans l'application avant chaque soumission, et à supprimer après la publication.

## Ce qui reste à faire avant de soumettre

1. **Serveur.** Aujourd'hui l'application est locale : aucun contenu n'est partagé entre utilisateurs. Une fiche qui annonce un réseau social pour une application sans réseau serait trompeuse, et la revue Play la refuserait probablement pour « fonctionnalité non conforme ». Le backend est un prérequis de la publication, pas de la fiche.
2. **Modération.** Toute application avec du contenu utilisateur doit offrir signalement, blocage et conditions d'utilisation. À prévoir avec le backend.
3. **Suppression de compte.** Play exige une suppression accessible dans l'application et par le web dès qu'il existe des comptes.
4. **`targetSdk`.** 35 aujourd'hui. Google relève l'exigence chaque année (août) : vérifier avant la soumission.
