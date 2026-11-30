# Mise en ligne sur le Play Store — plan daté

Calendrier du cahier des charges (v3.0) : **période cible 27 novembre 2026 → 27 novembre 2029**.

| Phase | Période | Contenu |
| --- | --- | --- |
| Années 1 et 2 | 27/11/2026 → 27/11/2028 | Développement et tests internes |
| Préparation de la bêta | mois 22 à 24, soit 08/2028 → 11/2028 | Version bêta prête pour des utilisateurs externes |
| Année 3 | 27/11/2028 → 27/11/2029 | Bêta-test avec de vrais utilisateurs, corrections, stabilisation |
| 1.0 | 27/11/2029 | Sortie conditionnée à la validation des critères essentiels |

Le 27 novembre 2026 est le **premier jour** de cette période. La demande de testeurs externes appartient donc à l'**automne 2028**, pas à aujourd'hui : elle ouvre l'année 3.

## Ce qui bloque aujourd'hui (et qui ne peut pas être fait depuis ici)

| Bloqueur | Qui peut le lever |
| --- | --- |
| Compte développeur Google Play (25 $, une fois) | Jean — identité, adresse, moyen de paiement |
| Vérification d'identité Google (pièce d'identité, parfois justificatif d'adresse) | Jean |
| Accès à Play Console (connexion Google + 2FA) | Jean |
| Serveur : sans backend, l'application n'a pas encore de réseau social | Développement, années 1 et 2 |
| Conditions d'utilisation, signalement, blocage, suppression de compte | Développement, avec le backend |

Aucun agent ne peut créer un compte Play à la place de son titulaire : l'inscription engage une identité et un paiement, et Play Console exige une authentification à deux facteurs.

## Ce qui est prêt dans le dépôt

| Élément | Fichier |
| --- | --- |
| Contenu de la fiche (nom, descriptions, catégorie, accès test) | `fiche-play-store.md` |
| Politique de confidentialité | `politique-confidentialite.md` |
| Réponses « Sécurité des données » | `securite-des-donnees.md` |
| Classement du contenu et public cible | `classement-et-public.md` |
| Icône 512 × 512 | `assets/icone-512.png` |
| Graphique 1024 × 500 | `assets/banniere-1024x500.png` |
| 5 captures 1080 × 1920 | `assets/captures/` |
| Bundle de publication (AAB signé) | `android/app/build/outputs/bundle/release/app-release.aab` |

Régénérer les visuels : `python3 scripts/play-assets.py`.
Reconstruire le bundle : `cd android && ./gradlew :app:bundleRelease`.

## Étape 1 — Publier la politique de confidentialité (30 minutes, faisable dès maintenant)

Play exige une **URL publique**. Le plus simple, sans hébergement à payer :

1. GitHub → dépôt `jean47/StreamShere` → Settings → Pages.
2. Source : branche publiée (`release/0.9.7` tant que la version n'est pas fusionnée, puis `main`), dossier `/docs`.
3. Le fichier doit être servi en HTML. Deux options :
   - ajouter un `docs/play/politique-confidentialite.html` (converti depuis le Markdown) ;
   - activer Jekyll et renommer en `index.md` dans un sous-dossier `docs/play/`.

URL attendue : `https://jean47.github.io/StreamShere/play/politique-confidentialite.html`

## Étape 2 — Créer le compte développeur (Jean, une seule fois)

1. <https://play.google.com/console> → créer un compte.
2. Type : **particulier** (une société changerait le nom affiché et exigerait un numéro D-U-N-S).
3. Payer les 25 $, vérifier l'identité (2 à 48 h, parfois plusieurs jours).
4. Renseigner le nom du développeur tel qu'il apparaîtra publiquement : `StreamShere` ou `Jean`.

**Conséquence du statut « particulier »** : Google impose, avant tout accès à la production, un test fermé avec **au moins 12 testeurs inscrits pendant 14 jours consécutifs**. C'est exactement la « demande de testeurs » à prévoir pour l'automne 2028.

## Étape 3 — Créer l'application dans Play Console

1. Toutes les applications → Créer une application.
2. Nom : `StreamShere`. Langue par défaut : français. Type : application. Gratuit.
3. Déclarations initiales : politique de confidentialité (URL de l'étape 1), accès à l'application, publicités (non), classement du contenu, public cible, sécurité des données — reprendre les fichiers de `docs/play/`.

## Étape 4 — Signature Play App Signing (à faire avant la première soumission)

Google conserve la **clé de signature d'application** ; notre keystore devient la **clé de dépôt** (upload key).

1. Play Console → Application → Configuration → Intégrité de l'application → Signature d'application.
2. Choisir « Utiliser une clé de dépôt existante » et téléverser l'empreinte SHA-256 du certificat :
   `E6:94:53:E4:5F:19:42:44:59:94:0B:24:D8:9D:8D:B2:E4:6E:17:8D:F1:62:BE:FE:80:24:82:EE:1F:3B:2D:32`
3. Téléverser l'AAB : `android/app/build/outputs/bundle/release/app-release.aab`.

Point important : **l'empreinte vue par les utilisateurs changera** au premier passage par Play (Google resignera l'APK avec sa clé). Les installations hors Play devront donc désinstaller une dernière fois pour basculer sur la version Play. Faire ce basculement pendant la bêta, pas après.

## Étape 5 — Piste de test interne (faisable dès que le compte existe)

C'est la réponse au message « application non vérifiée » de Play Protect : une application installée depuis le Play Store n'affiche aucun avertissement.

1. Test → Test interne → Créer une version → téléverser l'AAB.
2. Ajouter jusqu'à 100 testeurs par adresse e-mail (ou un groupe Google).
3. Les testeurs installent via le lien d'opt-in : aucune revue Google, mise en ligne en quelques minutes.
4. Aucun quota de 12 testeurs pour cette piste : c'est une piste d'essai, pas la production.

Recommandation : ouvrir cette piste **dès que le compte existe**, même en 2026, pour que Jean et ses proches utilisent l'application sans avertissement et que Play connaisse le certificat. Cela ne consomme pas l'accès à la production.

## Étape 6 — Test fermé avec 12 testeurs (automne 2028, début de l'année 3)

Correspond à « Mois 22 à 24 — Préparation de la bêta » puis à la première vague de bêta (mois 1 à 3 de l'année 3).

1. Test → Test fermé → Créer une piste.
2. Recruter **au moins 12 testeurs** (viser 20 pour absorber les abandons) : communauté Camton Live, Discord, proches.
3. Les testeurs doivent **rester inscrits 14 jours consécutifs**. Un désistement remet le compteur en difficulté : d'où la marge.
4. Après 14 jours pleins : Production → **Demander l'accès à la production**. Google demande alors des captures de la piste de test, le nombre de testeurs et une description de ce qui a été appris. Réponse en 1 à 7 jours.

C'est cette « demande de testeurs » que le cahier des charges situe à l'entrée de l'année 3, et non à la sortie de la version 1.0 : sans elle, aucune publication publique n'est possible avec un compte particulier.

## Étape 7 — Bêta puis 1.0

| Moment | Piste | Objectif |
| --- | --- | --- |
| 11/2028 | Test fermé, 12+ testeurs, 14 jours | Débloquer l'accès production |
| 11/2028 → 02/2029 | Bêta vague 1 (mois 1 à 3) | Premiers usages réels, corrections |
| 02/2029 → 05/2029 | Bêta vague 2 (mois 4 à 6) | Expérience communautaire |
| 05/2029 → 08/2029 | Bêta vague 3 (mois 7 à 9) | Streaming et infrastructure |
| 08/2029 → 10/2029 | Bêta vague 4 (mois 10 à 11) | Stabilisation |
| 27/11/2029 | Production | 1.0, si les critères essentiels sont validés |

## Intégration continue et publication (depuis 0.9.7)

Deux workflows, deux rôles séparés : l'un vérifie, l'autre publie.

| Workflow | Déclencheur | Ce qu'il fait | Ce qu'il ne fait jamais |
| --- | --- | --- | --- |
| `android-pr.yml` | pull request vers `main` ou `release/**` | tests Android (`:app:testDebugUnitTest`), tests Node (`node --test server/*.test.mjs scripts/*.test.mjs`), vérification du manifeste | signer, publier, créer un tag ou une release |
| `android-release.yml` | tag `android-v*` (ou lancement manuel) | tests, APK et AAB signés, vérification de signature, permissions et empreinte, `SHA256SUMS.txt` joint à la release | publier tant que la release du tag n'existe pas |

Chaîne de publication d'une version :

1. Mettre `versionName` et `versionCode` en accord dans `android/app/build.gradle.kts` et `android/updates/latest.json` (`version`, `versionCode`, `apkUrl`).
2. Fusionner dans la branche publiée, puis pousser le tag `android-v<version>` : c'est le seul déclencheur de publication.
3. Le workflow construit, vérifie que le manifeste désigne bien l'APK du run, calcule l'empreinte et joint à la release `StreamShere-<version>.apk`, l'AAB et `SHA256SUMS.txt`.
4. L'application relit cette empreinte dans `SHA256SUMS.txt` et refuse d'installer un APK qui ne correspond pas.

Une pull request ne peut donc ni taguer ni livrer de binaire : la vérification se contente de tests et de contrôles de cohérence, sans secret de signature.

## Rythme des versions

Chaque mise en ligne demande : version incrémentée, AAB signé, notes de version, fiche à jour. Un AAB accepté peut être déployé en quelques minutes sur une piste de test ; la production prend quelques heures à deux jours selon la revue.

Automatisé depuis 0.9.7 : la construction, la signature et la vérification se font au tag, avec les secrets `STREAMSPHERE_KEYSTORE_*` documentés dans le README. La soumission Play Console reste manuelle : elle demande une connexion authentifiée que la CI n'a pas.
