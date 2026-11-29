# Sécurité des données — réponses au formulaire Play Console

Formulaire : *Contenu de l'application → Sécurité des données*. Les réponses doivent correspondre à ce que fait réellement l'APK, sinon la revue rejette la fiche.

## Section 1 — Collecte et partage

| Question | Réponse | Pourquoi |
| --- | --- | --- |
| Votre application collecte-t-elle ou transmet-elle des données utilisateur ? | **Non** | Aucune donnée ne quitte l'appareil. Les saisies restent dans le stockage privé. |
| Partage-t-elle des données avec des tiers ? | **Non** | Aucun SDK tiers, aucune régie, aucun outil de mesure. |
| Les données sont-elles chiffrées en transit ? | Sans objet | Rien n'est transmis. La seule requête (manifeste de version) passe en HTTPS et ne contient aucune donnée personnelle. |
| L'utilisateur peut-il demander la suppression de ses données ? | **Oui, sans compte** | Désinstallation, « Effacer les données » d'Android, ou suppression depuis l'application. |

## Section 2 — Types de données (tout à « Non »)

Localisation, informations personnelles, informations financières, santé, messages, photos et vidéos, fichiers et documents, contacts, agenda, activité dans l'application, historique de navigation web, infos sur l'appareil, identifiants.

Aucune case à cocher : la collecte est nulle.

## Section 3 — Pratiques de sécurité

| Question | Réponse |
| --- | --- |
| Données chiffrées au repos | Non — les données locales ne sont pas chiffrées (stockage privé de l'application, non accessible aux autres applications) |
| Engagement à respecter la politique familles | Non applicable : l'application ne cible pas les enfants |
| Fonction de suppression indépendante disponible | Oui — désinstallation ou effacement des données |

## Section 4 — Publicités et suivi

- Publicités : **non**
- Identifiant publicitaire : **non utilisé**
- Suivi à des fins publicitaires : **non**

## À revoir le jour où un serveur arrive

Dès que les comptes, la messagerie et les communautés passeront côté serveur, ces réponses changeront : collecte d'adresse e-mail, de contenu publié et de messages, suppression de compte à proposer dans l'application **et** par le web. La fiche devra être mise à jour **avant** la publication de cette version, pas après.
