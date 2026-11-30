# PULSE — plan technique

Réponse au §26 du cahier des charges v1.0. Établi le 30 novembre 2026, après analyse de
l'architecture existante et après le prototype local publié en 0.7.0.

Aucune ligne de ce plan n'est engagée : les décisions marquées **à valider** attendent l'accord du
fondateur, conformément à la consigne « ne pas introduire de service payant sans validation ».

---

## 1. État des lieux

### Ce qui existe

| Élément | État |
| --- | --- |
| Application Android (Kotlin, Compose, minSdk 24, targetSdk 35) | publiée, 114 tests |
| Comptes, profils, communautés, messagerie, abonnements | **locaux**, SharedPreferences |
| Mise à jour de l'application | manifeste GitHub + installation par le navigateur |
| Serveur, base de données, API | **inexistants** |
| Stockage vidéo, transcodage, CDN | **inexistants** |
| Prototype PULSE (flux, import, interactions) | 0.7.0, local |

### La conclusion qui commande tout le reste

PULSE est un module serveur. Sans backend, il ne peut pas dépasser ce que fait le prototype :
un flux de vidéos prises sur l'appareil, visible par un seul utilisateur. Le **serveur
StreamShere est donc la phase 0 de PULSE**, et il n'est pas dans le cahier des charges de PULSE —
il est plus gros que lui.

Ordre imposé : socle serveur → comptes distants → stockage → PULSE.

---

## 2. Ce qui est réutilisable

| Besoin de PULSE | Déjà là | À construire |
| --- | --- | --- |
| Identité, profils, abonnements | modèles Kotlin locaux, à porter côté serveur | comptes distants |
| Communautés | idem | rattachement des vidéos |
| Flux et classement | `PulseFeed` (0.7.0), logique pure testée | signaux serveur |
| Lecture vidéo | ExoPlayer intégré, une seule instance active | HLS, qualité adaptative |
| Publication | écran de publication (description, hashtags) | upload résilient |
| Interactions | likes, commentaires, favoris, partages | persistance serveur |
| Modération | rien | tout |
| Statistiques | rien | tout |

Rien de ce qui existe ne doit être reconstruit : les modèles et les écrans du prototype servent de
spécification exécutable pour la version serveur.

---

## 3. Architecture cible

```
Android / Web / Windows          ┌──────────────────────────────────────────┐
        │                        │  API StreamShere (REST /v1, JSON)        │
        │  HTTPS + JWT           │  auth · profils · communautés · PULSE    │
        └───────────────────────►│  quotas · rate limit · journal d'audit   │
                                 └────────────┬─────────────────────────────┘
                                              │
              ┌───────────────────────────────┼────────────────────────────┐
              ▼                               ▼                            ▼
      PostgreSQL                     File d'attente              Stockage objet (S3)
   (métadonnées, social)          (jobs de transcodage)         originaux + rendus + HLS
              │                               │                            │
              │                               ▼                            │
              │                     Workers ffmpeg (1..n)                  │
              │                     découpe, rendus, miniatures             │
              │                               │                            │
              └──────────────► Service de recommandation ◄─────────────────┘
                               (SQL + heuristiques, batch nocturne)
                                              │
                                              ▼
                                       CDN (Cloudflare / Bunny)
                                       HLS multi-débit + miniatures
```

Principes :

- **Un seul backend** pour tous les modules ; PULSE est un ensemble de routes et de tables, pas un
  service séparé. Un second service doublerait l'authentification et les coûts d'exploitation.
- **Le transcodage est un job, pas une requête.** L'API répond immédiatement, la vidéo passe en
  `processing`, puis `published` ou `failed`.
- **La lecture ne passe jamais par l'API.** Le client reçoit une URL HLS signée et lit depuis le
  CDN. Aucun octet de vidéo ne traverse l'API.
- **Les verrous du §22 sont des drapeaux serveur**, lus au démarrage et exposés par
  `GET /v1/config`. Un client qui reçoit `pulse_enabled = false` masque l'onglet sans casser le
  reste de l'application.

---

## 4. Choix technologiques

| Brique | Choix proposé | Pourquoi | Alternative écartée |
| --- | --- | --- | --- |
| API | Kotlin + Ktor, ou Node + Fastify | même langage que l'app si Ktor ; Node si tu veux un écosystème vidéo plus large | Spring Boot : lourd pour un seul développeur |
| Base | PostgreSQL | transactions, recherche plein texte, `jsonb` pour les métadonnées | MongoDB : pas de contraintes fortes sur les droits |
| File de jobs | Redis + BullMQ, ou PostgreSQL `LISTEN/NOTIFY` | simple, pas de service de plus | Kafka : hors d'échelle |
| Transcodage | ffmpeg + workers | gratuit, éprouvé, même binaire que Camton Live | service géré : coût par minute |
| Diffusion | HLS multi-débit (4 rendus) | adaptatif, compatible ExoPlayer et navigateurs | DASH seul : support iOS plus faible |
| Stockage | S3 compatible — R2, B2 ou MinIO | sortie gratuite chez R2, autohébergement possible | disque du serveur : pas de CDN possible |
| CDN | Cloudflare (gratuit puis payant à l'usage) ou Bunny | cache des segments, coût maîtrisé | pas de CDN : coût serveur prohibitif |
| Auth | JWT + refresh token | standard, multi-plateforme | sessions cookies : inadapté au mobile |
| Web | le même backend, client React ou Vue | une seule API | réécrire l'app Android en web : non |

**Point de vigilance** : Ktor en Kotlin réduit le contexte mental (un seul langage), mais l'écosystème
vidéo (bibliothèques de traitement d'images, files, observabilité) est plus riche en Node. À
trancher avant la phase 1, parce que changer ensuite coûte une réécriture.

---

## 5. Modèle de données (tables principales)

```
users                id, handle, email, password_hash, role, created_at, deleted_at
follows              follower_id, creator_id, created_at
videos               id, owner_id, caption, status, duration_ms, width, height,
                     visibility, comments_enabled, sound_id, created_at, published_at,
                     deleted_at
video_assets         id, video_id, kind (original|hls|thumb|sprite), path, bitrate,
                     width, height, bytes
video_hashtags       video_id, tag
sounds               id, owner_id, title, license, source, blocked, created_at
likes                user_id, video_id, created_at
favorites            user_id, video_id, created_at
comments             id, video_id, author_id, parent_id, body, status, created_at
views                id, video_id, user_id, seconds_watched, completed, source, created_at
reports              id, target_type, target_id, reporter_id, reason, status, created_at
moderation_actions   id, report_id, moderator_id, action, reason, created_at
challenges           id, name, description, hashtag, category, starts_at, ends_at, status
challenge_entries    challenge_id, video_id, created_at
blocks               blocker_id, blocked_id, created_at
```

Notes :

- `views` est un journal, pas un compteur : c'est la matière première des statistiques et du
  classement. Un compteur agrégé par vidéo est maintenu à côté pour l'affichage.
- `videos.status` : `draft`, `uploading`, `processing`, `published`, `failed`, `removed`.
- `sounds.license` est obligatoire : `original`, `owned`, `licensed`, `royalty_free`. Aucune valeur
  par défaut permissive.

---

## 6. API (extrait)

```
GET    /v1/config                          drapeaux pulse_*
POST   /v1/videos                          crée une vidéo, renvoie une URL d'upload
PUT    /v1/videos/{id}/source              upload résilient (Content-Range)
POST   /v1/videos/{id}/publish             déclenche le transcodage
GET    /v1/videos/{id}                     métadonnées + URL HLS signée
DELETE /v1/videos/{id}                     suppression (soft delete + purge différée)
GET    /v1/feed?flow=for_you|following|new|trending|favorites&cursor=
POST   /v1/videos/{id}/like  /  DELETE ...
POST   /v1/videos/{id}/favorite  /  DELETE ...
GET    /v1/videos/{id}/comments?cursor=
POST   /v1/videos/{id}/comments
POST   /v1/comments/{id}/report
POST   /v1/videos/{id}/view                durée regardée, complétion, source
GET    /v1/creators/{handle}/videos
GET    /v1/creators/{handle}/analytics?from=&to=
POST   /v1/reports
GET    /v1/admin/moderation/queue          rôle requis
POST   /v1/admin/moderation/{id}/decision  rôle requis, journalisé
```

Règles transverses : pagination par curseur (pas d'offset sur un flux qui bouge), quotas par
utilisateur, `Idempotency-Key` sur les écritures sensibles, journal d'audit sur toute action
d'administration.

---

## 7. Pipeline vidéo

```
1. POST /v1/videos            → id + URL d'upload (expire en 1 h)
2. PUT source                 → reprise possible (Content-Range), limite de taille serveur
3. POST publish               → job en file, statut "processing"
4. Worker                     → ffprobe (durée, codec, orientation)
                              → refus si format invalide, durée hors bornes, fichier corrompu
                              → 4 rendus HLS : 1080p / 720p / 540p / 360p
                              → miniature + sprite de prévisualisation
                              → écrit les chemins dans video_assets, statut "published"
5. Notification               → l'auteur voit sa vidéo prête (ou l'échec et sa raison)
6. Lecture                    → URL HLS signée, segments servis par le CDN
```

Contraintes de durée par format (§3) appliquées côté serveur, pas seulement côté client.
`ffprobe` valide l'orientation et force le 9:16 quand la vidéo est verticale.

### Erreurs prévues (§16.9)

| Cas | Comportement |
| --- | --- |
| Upload interrompu | reprise au dernier octet reçu, URL d'upload valable 1 h |
| Fichier corrompu | rejet immédiat, message explicite, aucune ligne publiée |
| Transcodage échoué | 2 réessais, puis `failed` + raison visible par l'auteur |
| Stockage indisponible | job remis en file avec délai croissant, alerte |
| Lecture impossible | le client bascule sur le rendu inférieur, puis affiche une erreur |

---

## 8. Recommandation

Trois étages, dans cet ordre — et **pas d'apprentissage automatique au début**.

1. **Candidats** : par flux, une requête SQL bornée (abonnements, nouveautés, populaires 7 jours,
   favoris, catégorie).
2. **Classement** : formule explicite, dérivée de `PulseFeed` (0.7.0) — engagement pondéré
   (j'aime 3, commentaire 4, vue 0,05, favori 2), atténuation par la fraîcheur, plafond par
   créateur.
3. **Diversité et contrôles** : plafond de vidéos par créateur dans la fenêtre affichée, exclusion
   des signalements et des préférences négatives, contrôle de fréquence (un créateur déjà vu deux
   fois dans les 20 dernières vidéos est repoussé).

Les signaux sont journalisés dès le premier jour (`views.seconds_watched`, `completed`,
`source`) : c'est ce journal qui rendra un vrai moteur possible plus tard, sans avoir à
reconstruire l'historique.

Ce qui n'est **pas** fait au démarrage : filtrage collaboratif, embeddings, modèles entraînés. Un
classement explicite est plus facile à auditer, à corriger et à expliquer — et le cahier des
charges demande justement de ne pas reproduire un flux purement populaire.

---

## 9. Modération

- **Signaux automatiques** (empreinte de contenu, classification d'images, mots interdits) :
  ils **priorisent** la file, ils ne décident pas. Le §14 l'exige explicitement.
- **File de modération** dans StreamSphere Admin : un écran, un clic, une raison obligatoire.
- **Journal** : chaque décision écrit `moderation_actions` (qui, quoi, pourquoi, quand).
- **Recours** : l'auteur reçoit la raison et peut contester ; la contestation rouvre le dossier.
- **Outils de créateur** : commentaires désactivables, suppression, blocage, mots masqués.

---

## 10. Sécurité et conformité

| Sujet | Décision |
| --- | --- |
| RGPD | export et suppression de compte, effacement des vidéos sous 30 jours, registre des traitements |
| DSA (UE) | motif communiqué à l'auteur pour tout retrait, voie de recours, transparence des signalements |
| Mineurs | pas de compte sous 13 ans, restrictions d'interaction, paramètres par défaut prudents |
| Musique | sons originaux et libres de droits uniquement ; licence obligatoire en base ; blocage d'un son = retrait de tous ses usages |
| API | JWT, quotas, validation stricte, pas d'accès direct au stockage |
| Statistiques | visibles par le créateur seul et par les rôles explicitement autorisés |

La politique de confidentialité actuelle (« aucune donnée collectée ») **deviendra fausse** le jour
de la mise en service : elle doit être réécrite et republiée avant, avec le formulaire « Sécurité
des données » du Play Store.

---

## 11. Drapeaux (§22)

```
pulse_enabled                 = false
pulse_upload_enabled          = false
pulse_recommendations_enabled = false
pulse_challenges_enabled      = false
pulse_live_clip_enabled       = false
pulse_monetization_enabled    = false
```

Stockés en base, exposés par `GET /v1/config`, modifiables depuis StreamSphere Admin, journalisés
à chaque changement. `pulse_enabled = false` masque l'onglet : aucun autre module n'en dépend.

---

## 12. Phasage et charge

Charge exprimée en semaines de travail effectif, un développeur assisté par un agent.

| Phase | Contenu | Charge | Prérequis |
| --- | --- | --- | --- |
| 0 | Socle serveur : auth, base, profils, synchro des modules existants | 8-12 sem. | décision d'hébergement |
| 1 | Fondations vidéo : upload, transcodage, HLS, stockage, CDN, lecture | 4-6 sem. | phase 0 |
| 2 | Expérience : flux vertical, likes, commentaires, partages, favoris | 5-7 sem. | phase 1 |
| 3 | Créateurs : publication, montage simple, profils, hashtags, catégories | 4-6 sem. | phase 2 |
| 4 | Intelligence : recommandation, diversité, préférences, découverte | 4-6 sem. | journal de vues |
| 5 | Écosystème : Live Connect, Live Clip, communautés, Camton Live, défis | 8-12 sem. | API Camton Live |
| 6 | Sécurité et finition : modération, admin, charge, perfs, documentation | 6-8 sem. | tout le reste |

**Jalon réaliste** : Android + Web, service vidéo maîtrisé, sans Live Clip ni défis → **7 à 10 mois
après le socle serveur**. Cahier des charges complet, quatre plateformes → **12 à 16 mois**.

Le prototype 0.7.0 a déjà validé l'interface, le geste, le classement et les interactions ; ces
semaines-là ne sont plus à passer, elles sont à porter côté serveur.

---

## 13. Infrastructure et coûts

Ordres de grandeur, **à vérifier avant engagement** (les tarifs bougent).

| Palier | Usage | Coût mensuel estimé |
| --- | --- | --- |
| Bêta | 50 créateurs, 500 vidéos, 10 000 vues/mois | 15-40 € (serveur 4 vCPU + stockage + CDN gratuit) |
| Croissance | 5 000 vues/jour, 2 To stockés, 3 To servis/mois | 80-250 € |
| Échelle | 500 000 vues/jour | 1 500-4 000 €, dominé par la bande passante |

Le poste dominant n'est jamais le calcul : c'est la **diffusion**. Deux leviers :

- stockage compatible S3 à sortie gratuite (R2) derrière un CDN mutualisé ;
- limite de rendu par défaut (720p sur mobile, 1080p sur Wi-Fi) et mode économie de données.

Un service vidéo géré supprime le transcodage et le CDN du travail, mais facture à la minute
stockée et diffusée : simple au début, coûteux en cas de succès. Recommandation : **auto-hébergé
dès le départ**, parce que le coût suit l'usage sans palier brutal et que ffmpeg est déjà maîtrisé
dans Camton Live.

---

## 14. Risques

| Risque | Impact | Réduction |
| --- | --- | --- |
| Le serveur n'existe pas encore | PULSE bloqué | le traiter comme phase 0, avant toute ligne de PULSE |
| Live Clip dépend de Camton Live | phase 5 glissante | définir l'API de clip avec Camton Live tôt, même sans l'implémenter |
| Droits musicaux | retrait massif de contenus | sons originaux et libres uniquement, licence obligatoire |
| Bande passante | facture imprévisible | CDN à sortie gratuite, plafonds de rendu, mode économie |
| Modération | charge humaine sous-estimée | signaux automatiques en priorisation, pas en décision |
| Un seul développeur | tout retard est un arrêt | découpage livrable par phase, aucune dépendance croisée |
| iOS | matériel + 99 $/an + revue | traiter après Android et Web, pas avant |

---

## 15. Décisions à valider par le fondateur

1. **Hébergement** : quel fournisseur, et dans quelle région (UE de préférence, pour le RGPD) ?
2. **Auto-hébergé ou service vidéo géré** pour le transcodage et la diffusion ?
3. **Langage du backend** : Kotlin/Ktor (un seul langage) ou Node (écosystème vidéo) ?
4. **Plafond budgétaire mensuel** au-delà duquel rien ne s'active sans accord.
5. **Périmètre de la première mise en service** : Android seul, ou Android + Web ?
6. **Qui modère** au quotidien pendant la bêta ?

Tant que ces six points ne sont pas tranchés, la phase 1 ne peut pas commencer sérieusement.

---

## 16. Ce que le prototype 0.7.0 a déjà tranché

| Question | Réponse apportée par le prototype |
| --- | --- |
| Le geste vertical tient-il ? | oui, `VerticalPager` + une seule instance ExoPlayer |
| Faut-il demander l'accès au stockage ? | non, le photo picker suffit — aucune permission ajoutée |
| Faut-il copier la vidéo ? | oui, l'URI de la galerie n'est pas stable |
| Le classement est-il explicable ? | oui, formule à quatre termes, testée |
| Le plafond par créateur est-il utile ? | oui, sans lui un seul auteur occupe le flux |
| Que reste-t-il à valider sur appareil réel ? | lecture des formats exotiques, fluidité, consommation de données |
| Les commentaires doivent-ils être plats ? | non : `parentId` + suppression en cascade des réponses (0.8.0) |
| Le créateur peut-il modérer chez lui ? | oui : suppression de commentaire, désactivation, signalement (0.8.0) |
| Le transcodage est-il faisable sans service payant ? | oui : `scripts/pulse-transcode.sh` produit 4 rendus HLS + miniature, 16 cas de test verts |

Ces réponses sont déjà intégrées au plan ci-dessus ; elles ne seront pas rediscutées.
