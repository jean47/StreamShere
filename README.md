# StreamShere

Réseau social autour du streaming : découvrir des créateurs, regarder des lives, rejoindre des communautés, discuter et suivre l’actualité de son univers.

StreamShere est un projet **indépendant**. Aucun code StreamShere ne vit dans Camton Live, et Camton Live n’est pas modifié pour StreamShere.

## Source

- `StreamShere.pdf` — cahier des charges v3.0 (34 pages). Six espaces : Explore Cyber, LiveZone Central, Galaxy Hub, Connect Social, Identity, Nexus.
- `design/maquettes-1.png`, `-2.png`, `-3.png` — planches de maquettes fournies, utilisées comme référence visuelle.

## État

| Cible | État |
| --- | --- |
| Android | v0.1 — démo locale fonctionnelle (ce dépôt) |
| Web | non commencé |
| iOS | non commencé |

## Application Android (v0.1)

Application Kotlin + Jetpack Compose, thème sombre noir profond / violet néon / cyan, navigation par barre inférieure.

Écrans livrés :

- **Connexion** — e-mail, mot de passe, entrée en mode démo.
- **Accueil (Nexus)** — composeur de publication et fil d’actualité, vide au premier lancement.
- **Explorer (Explore Cyber)** — filtres, créateurs recommandés avec abonnement, catégories, tendances.
- **Live (LiveZone Central)** — onglets En cours / À venir / Suivis, cartes de direct, lecteur et chat simulés.
- **Messages (Connect Social)** — liste de conversations, vide au premier lancement ; bulles et envoi de messages.
- **Communautés (Galaxy Hub)** — mes communautés, communautés populaires, rejoindre ou quitter.
- **Profil (Identity)** — bannière, statistiques, badges, publications, accès aux paramètres.

L’application démarre sans contenu : aucune publication, aucune story, aucune conversation. Les écrans concernés affichent un état vide.

Tout est simulé en local : pas de serveur, pas de compte réel, pas de flux vidéo. Les données de démonstration vivent dans `android/app/src/main/java/com/streamshere/app/data/MockData.kt`.

### Captures

| | |
| --- | --- |
| ![Connexion](docs/android/01-connexion.jpg) | ![Accueil](docs/android/02-accueil.jpg) |
| ![Explorer](docs/android/03-explorer.jpg) | ![Live](docs/android/04-live.jpg) |
| ![Messages](docs/android/05-messages.jpg) | ![Communautés](docs/android/06-communautes.jpg) |
| ![Profil](docs/android/07-profil.jpg) | |

### Construire l’APK

Prérequis : JDK 17 ou plus, Android SDK avec la plateforme 35.

```bash
cd android
./gradlew :app:assembleDebug
# APK : android/app/build/outputs/apk/debug/app-debug.apk
```

Tests (formatage des compteurs, démarrage de l’activité, rendu des écrans) :

```bash
cd android
./gradlew :app:testDebugUnitTest
```

Le test `ScreenshotTest` régénère les captures dans `android/app/build/screenshots/`.

## Structure

```
android/                 application Android (Kotlin, Compose)
  app/src/main/java/com/streamshere/app/
    data/                modèles et données de démonstration
    ui/                  thème, composants, écrans, navigation
  app/src/test/          tests JVM (JUnit, Robolectric)
design/                  planches de maquettes
docs/android/            captures de l’application
StreamShere.pdf          cahier des charges
```

## Décisions encore ouvertes

1. Backend et comptes réels : Node + SQLite pour la v0.2, ou service hébergé ?
2. Web : même socle visuel, ou portage Compose multiplateforme ?
3. iOS : après la v0.2 web ?
