# StreamShere — repères pour les agents

Application Android (Kotlin + Jetpack Compose), réseau social du streaming. Dépôt séparé de Camton Live : ne rien mélanger entre les deux projets.

## Commandes

```bash
cd android
./gradlew :app:testDebugUnitTest --no-daemon --console=plain   # 91 tests
./gradlew :app:assembleRelease :app:bundleRelease --no-daemon   # APK + AAB signés
```

JDK 21 (`/usr/lib/jvm/java-21-openjdk-amd64`), SDK dans `ANDROID_HOME`. Build-tools 35 pour `apksigner` / `aapt2`.

## Signature

- Clé de release : `android/keystore/streamshere-release.jks`, alias `streamshere`, configurée par `android/keystore/keystore.properties` (les deux sont ignorés par git).
- Empreinte attendue, à retrouver dans **chaque** version publiée : `E6:94:53:E4:5F:19:42:44:59:94:0B:24:D8:9D:8D:B2:E4:6E:17:8D:F1:62:BE:FE:80:24:82:EE:1F:3B:2D:32`.
- En CI, les secrets `STREAMSPHERE_KEYSTORE_BASE64`, `_KEYSTORE_PASSWORD`, `_KEY_ALIAS`, `_KEY_PASSWORD` remplacent le fichier.
- Contrôle : `bash scripts/verify-signature.sh <apk> <aab>`.

## Publication

Release GitHub `android-vX.Y.Z` avec `StreamShere-X.Y.Z.apk` **et** `.aab`. Incrémenter `versionCode`/`versionName` dans `android/app/build.gradle.kts` et `android/updates/latest.json` (le workflow échoue si les deux divergent du tag).

## Contraintes à ne pas casser

- **Jamais `REQUEST_INSTALL_PACKAGES`** : c'est ce qui faisait classer l'application comme « dangereuse » par Play Protect. La mise à jour passe par le navigateur (`UpdateService.openDownloadPage`). `PermissionsTest` et le workflow échouent si la permission revient.
- Permissions attendues : `INTERNET` et `ACCESS_NETWORK_STATE` (ajoutée par ExoPlayer/Media3 pour PULSE). Rien d’autre.
- `docs/play/` est la source de vérité de la fiche Play Store ; la politique de confidentialité existe en Markdown et en HTML.

## Broadcast (0.9.0)

- `data/BroadcastKeys.kt` : clés 32 octets `SecureRandom` en base64url (43 car.), masquage `••••••••••••` + 4 derniers. Logique pure.
- `data/BroadcastKeyStore.kt` : clé chiffrée AES-GCM avec une clé du Keystore Android (alias `streamshere.broadcast.streamkey`), jamais en clair dans les préférences.
- `data/BroadcastSessionMachine.kt` : les neuf états du cahier des charges + table de transitions. Le serveur devra reprendre la même table.
- `ui/screens/BroadcastScreen.kt` (route `broadcast`, entrée « Créer un live » depuis l’onglet Live) : préparation, aperçu CameraX, direct local (aucun envoi), clés externes RTMPS.
- Permissions ajoutées : `CAMERA`, `RECORD_AUDIO` (+ `uses-feature` non requis). Toute fiche Play doit les déclarer.
- Le direct réel dépend du serveur d’ingestion : ne pas afficher « en direct » sans lui, le bandeau « mode local » est volontaire.

## Communautés

- `createCommunity(nom, description, imagePath)` : description et image saisies à la création, texte par défaut si vide.
- `updateCommunity(id, nom, description, imagePath)` : fondateur et admins seulement, renvoie `false` sinon. Un nom vide conserve l'ancien. `updateCommunityDescription` reste un raccourci.
- L'image est une copie locale (`LocalImages`, dossier `files/identity`), affichée à la place du dégradé dans l'en-tête.

## Textes juridiques et ouverture de la boutique (0.9.5)

- `billing/Legal.kt` : quatre documents (CGV, mentions légales, rétractation, données de paiement). Ce sont des **modèles** avec champs `[ENTRE CROCHETS]` ; `Legal.placeholders()` les liste et `Legal.isComplete` reste faux tant qu'il en reste.
- `billing/ShopReadiness.kt` : sept conditions à réunir avant d'ouvrir la vente. `canOpen()` est faux si une seule manque — c'est le garde-fou qui empêche d'activer la vente par simple bascule d'un booléen.
- `ui/screens/LegalScreen.kt` : index + détail, routes `legal` et `legal/{docId}`, entrée dans les réglages et depuis la boutique.
- Prix affichés « TTC » partout (exigence française) ; test dédié.
- `LegalAndReadinessTest` inclut un garde-fou qui échoue si un motif de clé (`sk_live_`, `whsec_`, `BEGIN PRIVATE KEY`…) apparaît dans `src/main/java`.

## Comptes (Supabase) — 0.9.6

- `auth/SupabaseConfig.kt` : URL du projet + **clé publishable** (publique par conception, lisible dans l'APK). Jamais de `sb_secret_` ici.
- `auth/SupabaseAuth.kt` : client GoTrue en HTTP direct (`HttpURLConnection`), sans dépendance ajoutée. `signUp`, `signIn`, `currentSession` (rafraîchit 60 s avant expiration), `signOut`, `resendConfirmation`. Jeton stocké dans `streamshere_supabase`.
- `auth/AuthRepository.kt` : valide les champs **avant** tout appel réseau, délègue à Supabase, garde le mode invité local (`GUEST`, sans jeton). `accessToken()` renvoie le JWT à envoyer à la boutique, `null` pour un invité.
- `auth/AuthController.kt` : asynchrone (`CoroutineScope`), expose `busy` ; l'interface navigue sur `signedIn`, jamais sur une valeur de retour.
- L'écran de vérification par code local a été **supprimé** (`VerifyScreen.kt` + capture `01c-verification`) : il ne vérifiait rien. Si la confirmation e-mail est activée, le message invite à confirmer puis se connecter.
- `SupabaseTokens` (dans `SupabaseAuth.kt`) est pur et testé : décodage de session, fraîcheur du jeton, traduction des messages d'erreur GoTrue.

## Identité (`server/auth.mjs`)

- `createJwtVerifier({ jwksUrl, issuer, audience })` : JWT RS256/ES256 vérifié contre un JWKS public, sans dépendance. Indépendant du fournisseur (Supabase, Auth0, Keycloak, maison).
- Refus explicites et testés : `alg: none`, HS256, mauvaise clé, expiré, sans `exp`, `aud`/`iss` inattendus, `kid` inconnu (un rechargement unique pour la rotation).
- JWKS en cache 5 min ; `AUTH_AUDIENCE` est obligatoire dès que `AUTH_JWKS_URL` est renseigné.
- `payments.mjs` : `authenticate()` est async, utilise le vérificateur s'il existe, sinon `devMode` (jeton = identité, banc d'essai).
- `index.mjs` : avec `AUTH_JWKS_URL`, `DEV_MODE` n'influence plus l'authentification ; sans vérificateur et `DEV_MODE=0`, le démarrage échoue.
- **Côté app, rien n'est branché** : les comptes restent locaux (`AuthRepository`), l'APK n'envoie pas de JWT. C'est la dernière marche avant d'ouvrir la boutique.

## Persistance du serveur (`server/storage.mjs`)

- `createJsonStore({ path })` : fichier JSON, écriture temporaire puis `renameSync` (atomique), permissions 600, évènements traités bornés à 500. Fichier corrompu déplacé en `.corrompu-<ts>`, jamais écrasé.
- `payments.mjs` accepte `store` ; `persist()` est appelé après chaque mutation (création de session, activation, renouvellement, résiliation, évènement traité). L'idempotence survit donc au redémarrage.
- `payments.json` est ignoré par git. Sauvegarde = copie du fichier (voir `DEPLOIEMENT-OVH.md`).
- Migration SQLite : même interface `load`/`save`, rien d'autre à toucher.

## Stripe (`server/stripe-provider.mjs`)

- Adaptateur sans SDK : `encodeForm` (clés imbriquées), `createStripeProvider` (Checkout en `mode=subscription`, `Idempotency-Key` sur l'id de session), `verifyStripeSignature` (HMAC `t=…,v1=…` sur `<t>.<corps>`, tolérance 5 min, plusieurs `v1` acceptés), `translateStripeEvent`.
- Évènements traduits : `checkout.session.completed` → `checkout.completed`, `invoice.paid` → `subscription.renewed`, `customer.subscription.deleted` → `subscription.cancelled` ; tout le reste → `ignored` (200, pas de rejet).
- `payments.mjs` délègue la vérification à `provider.verifyWebhook` quand un prestataire est fourni ; sinon il garde le HMAC interne (`X-StreamShere-Signature`).
- Prix : `STRIPE_PRICE_<PLAN>_<PÉRIODE>` recommandés (un prix Stripe porte `tax_behavior: inclusive`, indispensable pour du TTC) ; repli `price_data` sinon, avec avertissement au démarrage.
- `index.mjs` refuse de démarrer avec `STRIPE_SECRET_KEY` mais sans `STRIPE_WEBHOOK_SECRET`.
- 24 tests (`node --test`) : signatures, traduction d'évènements, parcours complet contre un faux guichet Stripe local.

## Serveur de paiement (`server/`)

- Node pur, zéro dépendance : `payments.mjs` (logique + `createPaymentsServer`), `index.mjs` (entrée), `payments.test.mjs` (12 tests via `node --test`).
- Quatre routes : `GET /v1/shop/plans`, `POST /v1/shop/session`, `POST /v1/webhooks/payments`, `GET /v1/subscriptions/me`.
- Invariants testés : prix recalculé depuis le catalogue (jamais celui du client), signature HMAC `t=<ts>,v1=<hex>` sur `<ts>.<corps brut>` avec tolérance 5 min, idempotence par identifiant d'évènement, `409` si le montant diffère de la session.
- Le serveur refuse de démarrer sans `PAYMENTS_WEBHOOK_SECRET` et refuse `DEV_MODE=0` tant que les jetons utilisateur ne sont pas vérifiés.
- État en mémoire (Map) : pas de persistance, à remplacer avant toute facturation réelle.
- Aucun secret dans le dépôt : `PAYMENTS_WEBHOOK_SECRET` et une éventuelle clé `sk_…` viennent de l'environnement.

## Boutique (0.9.4)

- `billing/Shop.kt` : vitrine des abonnements. `ShopStatus.OPENING_SOON` verrouille tout ; `Shop.purchase()` retourne toujours `Refused`, jamais `Accepted`.
- Les tarifs viennent de `billing/Catalog.kt` (`Grade`, `CreatorTier`) — aucune valeur en dur dans l'interface.
- `ui/screens/ShopScreen.kt` (route `shop`, entrée « Boutique » dans les réglages) : bannière « Ouverture prochaine », boutons inactifs « Bientôt disponible ».
- **Aucune clé de paiement ne doit entrer dans le dépôt ni dans l'APK** : un secret `sk_*` se décompile. L'activation d'un abonnement devra passer par un serveur qui garde la clé et confirme le paiement.

## Apparence (0.9.3)

- `ui/theme/Theme.kt` : `AppearanceMode` (DARK / AMOLED / LIGHT) et `TextScale` (1 / 1,15 / 1,3). Les couleurs sont des **getters** qui lisent `Appearance` : un changement recompose les écrans, pas besoin de redémarrer.
- `Appearance` est un singleton de thème : le thème enveloppe `StreamShereApp`, il ne peut pas dépendre de l'état métier. `StreamShereState` l'alimente au démarrage (`LaunchedEffect`) et à chaque changement.
- Taille du texte appliquée par `LocalDensity` (fontScale) dans `StreamShereTheme`, pas par une typographie dupliquée.
- Une capture Robolectric en thème clair (`homeLight`) fait boucler le rendu : elle a été retirée. Le thème clair n'est donc pas couvert par les captures, à vérifier à la main sur appareil.
- Tas des tests à 2 Go (`tasks.withType<Test>`), sinon la suite de captures tombe en `OutOfMemoryError`.

## Notifications (0.9.2)

- `AppNotification` + `Store.notifications()` : liste locale plafonnée à 60, jamais envoyée au réseau.
- `StreamShereState.notify(kind, titre, corps)` respecte le commutateur global (`notificationsEnabled`) et la préférence de la catégorie (`notif_<kind>`).
- Évènements émis : publication, commentaire, vidéo PULSE, création/mise à jour de communauté, direct programmé.
- `ui/screens/NotificationsScreen.kt` (route `notifications`) : non lues surlignées, « Tout lire », « Vider le centre ». Cloche avec compteur dans l'en-tête de l'accueil.

## Identité

- `Store.userAvatarPath` / `userBannerPath` : chemins locaux, jamais des URI de galerie (non stables).
- `EditProfileScreen` : bannière + avatar au choix, bio limitée à 280 caractères, aperçu direct.
- `ui/components/LocalImage.kt` : décodage hors du fil principal, fond neutre si le fichier manque.

## Commentaires

- `PostComment` + `Store.postComments()` : fil persisté par publication, avec auteur et horodatage.
- `ui/components/PostCommentsSheet.kt` : fil ouvert depuis le compteur de commentaires (accueil et profil).
- Le compteur `Post.comments` est resynchronisé sur le nombre réel de commentaires enregistrés.

## PULSE (prototype local, 0.7.0)

- `data/PulseModels.kt` (vidéo, commentaire, flux), `data/PulseFeed.kt` (classement pur, plafond 2 vidéos par créateur), `data/PulseStore.kt` (SharedPreferences + copie des fichiers dans `filesDir/pulse`).
- `ui/screens/PulseScreen.kt` : `VerticalPager`, en-tête PULSE, rail d’actions, feuille de commentaires, surcouche de publication. `ui/components/PulsePlayer.kt` : ExoPlayer, une seule instance active.
- Aucun réseau : les vidéos importées sont copiées dans le stockage privé (l’URI de la galerie n’est pas stable).
- Le prototype ne fait pas d’upload : le vrai pipeline (transcodage, HLS, CDN) est décrit dans `docs/pulse/plan-technique.md`.
- 0.8.0 : réponses aux commentaires (`parentId`, suppression en cascade des réponses), signalements locaux (`reports`), modification et suppression de ses propres vidéos, commentaires désactivables par vidéo, mode muet persistant.
- 0.9.1 : éditeur PULSE (découpe via `media3-transformer`, brouillons persistés), durée lue par `MediaMetadataRetriever` hors du fil principal.
- `scripts/pulse-transcode.sh` : pipeline réel source → HLS 4 rendus + miniature, manifeste JSON sur stdout. L’échelle se raisonne sur le **petit côté** (« 720p » = 1280x720 comme 720x1280) ; testé par `scripts/pulse-transcode.test.sh` (16 cas, ffmpeg requis).
- `docs/pulse/openapi.yaml` : contrat d’API indépendant du langage du serveur. À maintenir avec le plan.

## Contenus dupliqués à garder alignés

- Politique de confidentialité : `docs/play/politique-confidentialite.md` (version publiée), `.html` (GitHub Pages) et `ui/content/PrivacyContent.kt` (écran dans l'application). Une correction va aux trois.
- Aide / FAQ : `ui/content/HelpContent.kt` uniquement, plus la section correspondante de `docs/faq` s'il en existe une.
- `ContentTest` échoue si une question n'a pas de réponse, si une section obligatoire de la politique disparaît, ou si l'adresse de support est invalide.

## Sécurité (0.9.7)

- `auth/TokenCipher.kt` : AES-GCM, clé AES-256 dans l'AndroidKeyStore (alias `streamshere_tokens`). La clé ne sort jamais de l'appareil et n'est pas sauvegardée.
- `auth/SecureTokenStore.kt` : seuls `access_token` et `refresh_token` passent par lui (préfixe `v1:` dans `streamshere_supabase`). Les autres champs restent en clair, ils ne sont pas secrets. Une valeur 0.9.6 en clair est relue puis réécrite chiffrée : aucune déconnexion lors de la mise à jour. Un bloc illisible est effacé, jamais rendu.
- Si le Keystore est indisponible, `cipher` vaut `null` et les jetons restent en clair (`isEncrypted` = false) : mieux vaut une session qui survit qu'une déconnexion forcée.
- `allowBackup="false"` + `res/xml/data_extraction_rules.xml` : ni sauvegarde cloud ni transfert d'appareil, puisque la clé de déchiffrement ne suit pas.
- `update/Sha256.kt` + `update/UpdateService.kt` : l'APK est téléchargé par l'application, haché, comparé au champ `sha256` de `updates/latest.json`, puis installé via `FileProvider`. Sans empreinte valide, l'installation est refusée. `REQUEST_INSTALL_PACKAGES` n'est donc acceptable **que** tant que cette vérification existe ; `PermissionsTest` fige la contrepartie.
- Le manifeste d'update est lu depuis la branche `main` : ne jamais y publier un `latest.json` qui désigne une release inexistante.
- `server/rate-limit.mjs` : fenêtre fixe en mémoire. Clé = identifiant du compte (pas l'IP), 5 créations de session par heure par défaut (`SESSION_RATE_LIMIT`, `SESSION_RATE_WINDOW_MS`). nginx ajoute une limite par IP.
- `server/index.mjs` écoute sur `HOST` (défaut `127.0.0.1`). En conteneur, `HOST=0.0.0.0` et `expose` — jamais `ports` : le 8787 ne doit pas être joignable depuis l'hôte.
- `server/docker-compose.yml` + `server/nginx/streamshere.conf` : nginx publie 80/443, `client_max_body_size 64k`, HSTS, webhooks peu limités (Stripe doit pouvoir réessayer), création de session limitée à 6 req/min par IP.

## Feuille de route

- Bêta **locale** (sans serveur) assumée pour les tests internes : c'est l'état actuel, et c'est suffisant pour cette phase.
- Le serveur arrive ensuite, pendant les deux premières années du calendrier (27/11/2026 → 27/11/2028). Ensuite les corrections et la publication se feront **côté serveur**.
- Avant toute version serveur : mettre à jour la politique de confidentialité et le formulaire « Sécurité des données » (collecte d'e-mail, de contenu, de messages ; suppression de compte dans l'app **et** par le web), et prévoir modération, signalement, blocage.
- Calendrier du cahier des charges : bêta avec testeurs externes à l'automne 2028, 1.0 au 27/11/2029. Un compte Play « particulier » exige 12 testeurs inscrits 14 jours avant l'accès à la production.
