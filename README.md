# StreamShere

Réseau social autour du streaming : découvrir des créateurs, regarder des lives, rejoindre des communautés, discuter et suivre l’actualité de son univers.

StreamShere est un projet **indépendant**. Aucun code StreamShere ne vit dans Camton Live, et Camton Live n’est pas modifié pour StreamShere. Camton Live reste un logiciel d’encodage et de diffusion ; StreamShere est un réseau social.

## Source

`StreamShere.pdf` — cahier des charges v3.0 (34 pages). Six espaces :

| Espace | Rôle |
| --- | --- |
| Explore Cyber | Découverte de créateurs et de lives |
| LiveZone Central | Visionnage des directs et interactions |
| Galaxy Hub | Création et gestion de communautés |
| Connect Social | Messagerie, contacts, appels audio/vidéo |
| Identity | Profil, identité numérique, progression |
| Nexus | Accueil personnalisé et actualité de l’univers |

Cible du cahier des charges : web, Android et iOS, sur trois ans.

## État

Cadrage. Aucune ligne de code applicatif pour l’instant.

## Première étape proposée (v0.1)

Une tranche verticale web, pas les six espaces d’un coup :

- Identity : inscription, profil, avatar.
- Nexus : fil d’actualité avec publications texte et image.
- Abonnements, mentions J’aime, commentaires.
- Backend Node + SQLite, session par cookie, interface en français.

Hors périmètre v0.1 : lives, messagerie temps réel, appels, applications Android/iOS, modération avancée.

## Décisions à prendre avant de coder

1. Web d’abord, ou web et mobile dès le départ ?
2. Node + SQLite pour démarrer, ou une autre stack est imposée ?
3. Hébergement local pour la v0.1, ou cloud dès maintenant ?
4. Le lien avec Camton Live reste hors périmètre tant que le réseau social n’existe pas.
