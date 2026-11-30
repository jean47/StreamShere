# StreamShere

Réseau social autour du streaming : découvrir des créateurs, regarder des lives, rejoindre des communautés, discuter et suivre l’actualité de son univers.

StreamShere est un projet **indépendant**. Aucun code StreamShere ne vit dans Camton Live, et Camton Live n’est pas modifié pour StreamShere.

## Source

- `StreamShere.pdf` — cahier des charges v3.0 (34 pages). Six espaces : Explore Cyber, LiveZone Central, Galaxy Hub, Connect Social, Identity, Nexus.
- `design/maquettes-1.png`, `-2.png`, `-3.png` — planches de maquettes fournies, utilisées comme référence visuelle.

## État

| Cible | État |
| --- | --- |
| Android | v0.6 — application locale fonctionnelle (ce dépôt) |
| Web | non commencé |
| iOS | non commencé |

## Application Android (v0.6)

Kotlin + Jetpack Compose, thème sombre noir profond / violet néon / cyan, navigation par barre inférieure.

### Comptes et connexion

- **Inscription** : nom affiché, adresse e-mail, mot de passe (8 caractères minimum) et confirmation.
- **Connexion** : e-mail + mot de passe, puis **code à 6 chiffres** valable 5 minutes et limité à 3 essais, avec renvoi possible après 60 secondes.
- **Session** conservée entre deux ouvertures ; déconnexion depuis les réglages ; mode invité pour découvrir sans compte.
- Mots de passe stockés **hachés** (PBKDF2-HMAC-SHA256, sel aléatoire de 16 octets, 120 000 itérations) : le mot de passe en clair n’est jamais écrit.

> **Limite assumée** : il n’y a pas de serveur. Aucun e-mail n’est réellement envoyé — le code est affiché dans l’écran de vérification (« mode local »). Un envoi par e-mail suppose un backend (SMTP ou service transactionnel), prévu avec la v0.3.

### Écrans et actions

- **Accueil (Nexus)** — publier du texte et/ou une photo depuis la galerie, aimer, commenter, partager via la feuille Android. Le menu ⋮ d’une publication permet de la **modifier** ou de la **supprimer** ; le compteur de partages n’augmente que si le partage aboutit. Fil vide au premier lancement, avec guide de démarrage.
- **Explorer (Explore Cyber)** — recherche réelle sur les publications, conversations et communautés ; catégories cliquables qui lancent une recherche.
- **Live (LiveZone Central)** — programmer un direct, activer un rappel, démarrer le direct, regarder et écrire dans le chat.
- **Messages (Connect Social)** — créer une conversation, rechercher un contact, envoyer des messages, badge de non-lus.
- **Communautés (Galaxy Hub)** — créer une communauté, la rejoindre ou la quitter, puis ouvrir sa fiche : membres, rôles, discussion et gestion.
- **Profil (Identity)** — modifier nom, pseudo et bio, partager son profil, consulter ses publications et son rôle d’application (badge néon « Fondateur de StreamShere »).
- **Réglages** — notifications et visibilité de l’activité (persistées), revoir l’introduction, rechercher une mise à jour, se déconnecter.
- **Introduction** — 5 écrans de présentation affichés après la première connexion, rejouables depuis les réglages.

Tout est enregistré **sur le téléphone** (`SharedPreferences` + JSON) : publications, conversations, messages, communautés, directs programmés, profil et préférences.

### Communautés et rôles

**Rôles dans une communauté**

| Rôle | Ce qu'il permet |
| --- | --- |
| Propriétaire | Ajouter ou retirer des membres, nommer Admin/Modo/Membre, **transmettre la propriété**, **supprimer** la communauté |
| Admin | Ajouter ou retirer des membres (sauf un Admin) |
| Modo | Modère les membres |
| Membre | Participe à la discussion |

Une communauté nouvellement créée place son créateur Propriétaire. La fiche communauté affiche les membres, leur rôle, la discussion et les actions de gestion (menu ⋮ sur chaque membre).

**Rôles d'application** (Réglages → « Rôles de l'application », réservé au fondateur)

- Fondateur de StreamShere — badge **néon** (dégradé cyan/violet), non attribuable et non retirable.
- Admin, Modérateur, Bêta testeur, Streamer, Membre — attribuables aux personnes connues (membres de communautés et contacts).
- Le rôle est enregistré localement et affiché à côté du nom dans les communautés.

### Mise à jour

- Au démarrage, l’application lit `android/updates/latest.json` via l’API GitHub
  (`/contents/...?ref=main`, jamais mise en cache), avec repli sur l’URL brute
  `raw.githubusercontent.com/jean47/StreamShere/main/...`.
- Si `versionCode` est supérieur à celui de l’application, une fenêtre propose d’**installer** la nouvelle version. L’APK est téléchargé par l’application, son empreinte SHA-256 est comparée au `SHA256SUMS.txt` joint à la même release, puis l’installateur Android est lancé. Sans empreinte exploitable, rien n’est installé ; le bouton « Navigateur » ouvre la page de téléchargement en secours.
- Le téléchargement ne suit que des redirections HTTPS vers `github.com`, `objects.githubusercontent.com`, `release-assets.githubusercontent.com` (l’hôte où GitHub sert désormais les assets de release), `raw.githubusercontent.com` et `api.github.com` ; chaque saut est revalidé et un fichier de plus de 200 Mo est refusé.
- `REQUEST_INSTALL_PACKAGES` n’est acceptable que parce que l’empreinte est vérifiée avant installation : le workflow de release refuse un manifeste qui ne désigne pas l’APK du run, puis joint `SHA256SUMS.txt` à la release.
- Les données locales sont conservées par la mise à jour.

Pour publier une version : incrémenter `versionCode`/`versionName` dans `android/app/build.gradle.kts` et `android/updates/latest.json`, puis pousser le tag `android-v<version>` ; le workflow construit, vérifie et joint l’APK, l’AAB et `SHA256SUMS.txt` à la release.

### Logo néon

Le logo existe en trois formes, toutes issues du même rendu : `ic_launcher` (carré arrondi et dégradé cyan → violet → magenta, halo compris), `ic_launcher_round` (disque), et l'icône adaptative Android 12+ (`ic_launcher_foreground` + fond `#07060E` + variante monochrome pour les icônes thématiques). L'application utilise la même image (`drawable-nodpi/logo_neon.png`) via `StreamShereLogo`, donc l'aperçu externe et le logo interne sont identiques.

### Abonnements

Quatre écrans, tous en **lecture seule financière** : aucun paiement, aucun moyen de paiement, aucun débit.

- **Réglages → Abonnements** : grade actuel, abonnements créateurs (prix, prochain prélèvement, résiliation individuelle), économie mensuelle, factures, moyens de paiement.
- **Offres combinées** : grades, niveaux créateur, prix normal et prix Premium annoncé (2,69 / 4,49 / 8,99 €), exemple combiné (8,98 € → 8,68 €), et choix d'un niveau avec le nom du créateur.
- **Réglages → Mes abonnés** (espace créateur) : abonnés actifs, revenus, versements — vide en local, puisque l'app ne voit qu'un seul téléphone.
- **Réglages → Centre de contrôle** (fondateur uniquement) : indicateurs, activation de l'offre, taux de remise, grades et niveaux éligibles, journal d'audit.

### Boutique et paiement

La boutique (v0.9.4) est en **vitrine** : formules, tarifs et avantages sont affichés, mais rien n'est payable — `ShopStatus.OPENING_SOON` verrouille tout et `Shop.purchase()` refuse chaque demande. Aucune clé de paiement ne vit dans l'application, qui se décompile.

Le contrat d'API du futur serveur de paiement est écrit et testé dans `server/` : quatre routes, signature HMAC des confirmations, prix recalculés côté serveur, idempotence des évènements, 12 tests (`cd server && npm test`). Aucun compte marchand n'est nécessaire pour le faire tourner.

Les abonnements pris dans l'application sont **simulés** : ils sont enregistrés localement avec une facture au statut `SIMULATED`, servent à valider le parcours et les calculs, et ne déplacent pas un centime. Les calculs viennent du module `billing/` (Kotlin pur, 39 tests au centime) ; les sept verrous de sécurité commerciale restent fermés (`BillingFlags.LOCKED`). Plan technique : `docs/plan-technique-abonnements.md`.

### Captures

| | |
| --- | --- |
| ![Introduction](docs/android/00-introduction.jpg) | ![Connexion](docs/android/01-connexion.jpg) |
| ![Inscription](docs/android/01b-inscription.jpg) | ![Vérification](docs/android/01c-verification.jpg) |
| ![Accueil](docs/android/02-accueil.jpg) | ![Explorer](docs/android/03-explorer.jpg) |
| ![Live](docs/android/04-live.jpg) | ![Messages](docs/android/05-messages.jpg) |
| ![Communautés](docs/android/06-communautes.jpg) | ![Profil](docs/android/07-profil.jpg) |
| ![Édition du profil](docs/android/08-profil-edition.jpg) | ![Réglages](docs/android/09-reglages.jpg) |
| ![Communauté](docs/android/10-communaute.jpg) | ![Rôles](docs/android/11-roles.jpg) |

### Construire l’APK

Prérequis : JDK 17 ou plus, Android SDK avec la plateforme 35.

```bash
cd android
./gradlew :app:assembleRelease
# APK signé : android/app/build/outputs/apk/release/app-release.apk
```

L’APK publié est un **build release signé** : ni `debuggable`, ni clé de debug. La signature vient de `android/keystore/keystore.properties` (fichier ignoré par git) et porte sur les schémas v2 et v3. Empreinte du certificat, à retrouver à l’identique dans chaque version publiée :

```
SHA-256 : E6:94:53:E4:5F:19:42:44:59:94:0B:24:D8:9D:8D:B2:E4:6E:17:8D:F1:62:BE:FE:80:24:82:EE:1F:3B:2D:32
```

Sans ce fichier, `assembleRelease` produit un APK non signé et le build reste identique : rien à installer sur un dépôt public. Vérifier une APK :

```bash
$ANDROID_HOME/build-tools/35.0.0/apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

En CI, les mêmes valeurs viennent des **secrets du dépôt** (Settings → Secrets and variables → Actions), jamais du dépôt lui-même :

| Secret | Contenu |
| --- | --- |
| `STREAMSPHERE_KEYSTORE_BASE64` | le `.jks` encodé en base64 (une seule ligne) |
| `STREAMSPHERE_KEYSTORE_PASSWORD` | mot de passe du magasin |
| `STREAMSPHERE_KEY_ALIAS` | `streamshere` |
| `STREAMSPHERE_KEY_PASSWORD` | mot de passe de la clé |

Le keystore est décodé dans `build/ci-keystore.jks` au moment du build ; les secrets priment sur `keystore.properties` quand ils existent.

Un changement de clé casse la mise à jour : Android refuse d’installer une APK signée autrement, il faut désinstaller (et perdre les données locales). La 0.6.0 est la première version signée avec la clé de release.

Tests (formatage des compteurs, comptes et codes, communautés et rôles, comparaison de versions, démarrage de l’activité, rendu des 14 écrans) :

```bash
cd android
./gradlew :app:testDebugUnitTest
```

Le test `ScreenshotTest` régénère les captures dans `android/app/build/screenshots/`. Robolectric télécharge un artefact Android volumineux au premier lancement ; si Maven Central répond `429`, placer le JAR dans `~/.m2/repository` depuis un miroir.

## PULSE

Module de vidéos courtes. Prototype local depuis la 0.7.0 : flux vertical, import depuis la galerie, likes, commentaires (avec réponses), favoris, signalements, quatre flux. Plan technique complet dans `docs/pulse/plan-technique.md`, contrat d'API dans `docs/pulse/openapi.yaml`, pipeline de transcodage testé dans `scripts/pulse-transcode.sh`.

## Play Store

Tout ce qui est demandé par Play Console est prêt dans `docs/play/` : fiche, politique de confidentialité, réponses « Sécurité des données », classement du contenu, visuels (icône 512, bannière 1024 × 500, cinq captures 1080 × 1920) et plan daté aligné sur le calendrier du cahier des charges. Bundle de publication : `cd android && ./gradlew :app:bundleRelease` → `android/app/build/outputs/bundle/release/app-release.aab`.

Les visuels se régénèrent avec `python3 scripts/play-assets.py` ; le logo avec `python3 scripts/logo-neon.py`.

La politique de confidentialité existe aussi en HTML, servie par GitHub Pages (`docs/`, racine du site) : `https://jean47.github.io/StreamShere/play/politique-confidentialite.html`.

### Workflow de publication

`.github/workflows/android-release.yml` construit et signe l’APK et l’AAB à chaque tag `android-v*`, avec les secrets `STREAMSPHERE_KEYSTORE_*`. Il échoue si :

- un secret manque ;
- le tag ne correspond pas à `versionName` ;
- `android/updates/latest.json` annonce une autre version ;
- la signature ne correspond pas à l’empreinte attendue (`scripts/verify-signature.sh`) ;
- `REQUEST_INSTALL_PACKAGES` réapparaît dans l’APK.

Les fichiers restent dans l’artefact du run (`streamshere-<version>`), et sont joints à la release du tag si elle existe déjà. Lancement manuel possible via *Actions → Android — APK et AAB signés → Run workflow*.

## Structure

```
android/                 application Android (Kotlin, Compose)
  app/src/main/java/com/streamshere/app/
    auth/                comptes, hachage, codes de vérification, session
    data/                modèles et persistance locale
    ui/                  thème, composants, écrans, navigation
    update/              manifeste de version, téléchargement et installation
  app/src/test/          tests JVM (JUnit, Robolectric)
  updates/latest.json    manifeste publié pour les mises à jour
design/                  planches de maquettes
docs/android/            captures de l’application
StreamShere.pdf          cahier des charges
```

## Limites connues

- Aucun backend : les comptes, messages et publications vivent sur l’appareil, sans synchronisation entre téléphones.
- Le code de vérification est affiché à l’écran faute de service d’envoi d’e-mails.
- L’APK est une **version de debug** non signée : Android demande d’autoriser l’installation depuis le navigateur ou le gestionnaire de fichiers.
- Les directs sont des cartes locales : aucun flux vidéo n’est diffusé.

## Décisions encore ouvertes

1. Backend et comptes réels : Node + SQLite pour la v0.3, ou service hébergé ?
2. Envoi réel des codes par e-mail (SMTP ou service transactionnel) ?
3. Web : même socle visuel, ou portage Compose multiplateforme ?
4. iOS : après la v0.3 web ?
