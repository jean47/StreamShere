# Broadcast — plan technique

Réponse au cahier des charges v1.0. Établi le 30 novembre 2026, après le prototype PULSE et son
plan (`docs/pulse/plan-technique.md`), dont ce document réutilise le socle serveur.

Même règle : rien n'est engagé. Les points marqués **à valider** attendent une décision.

---

## 1. Ce que Broadcast change par rapport à PULSE

PULSE est asynchrone : une vidéo est déposée, transcodée, puis servie. Broadcast est **synchrone** :
il faut recevoir un flux continu, le réencoder en direct, et le distribuer à des spectateurs qui
attendent l'image maintenant.

Trois conséquences :

| Sujet | PULSE | Broadcast |
| --- | --- | --- |
| Coût dominant | stockage + diffusion à la demande | **diffusion en direct** (spectateurs × débit × durée) |
| Tolérance à la panne | un job raté se rejoue | une seconde perdue est perdue |
| Latence | 5-30 s acceptables | 2-10 s (HLS) ou < 1 s (WebRTC) |
| Charge serveur | en rafale | continue pendant toute la session |

Le socle serveur de la phase 0 de PULSE (auth, base, profils, quotas) est **le même**. Broadcast
s'ajoute comme un second consommateur, pas comme un second backend.

---

## 2. Architecture d'ingestion : la décision centrale

Trois voies existent pour recevoir le flux d'un créateur. Elles ne s'excluent pas, mais il faut
choisir la première.

### Option A — RTMPS partout (recommandée pour démarrer)

- Le téléphone pousse en RTMP(S), exactement comme OBS.
- **Un seul chemin d'ingestion** : l'application mobile et les logiciels externes arrivent au même
  endroit, avec la même clé, la même surveillance, les mêmes métriques.
- Latence HLS : 4 à 10 s. Suffisant pour du commentaire, insuffisant pour de l'interaction rapide.
- Serveur : **MediaMTX** (open source, un binaire) accepte RTMP, SRT et WebRTC, publie du HLS et
  peut appeler ffmpeg pour le transcodage. Cohérent avec le choix ffmpeg déjà fait.

### Option B — WebRTC (WHIP) pour le mobile, RTMPS pour les logiciels

- Latence sous la seconde, meilleure adaptation réseau.
- Deux chemins à exploiter et à surveiller, deux jeux de métriques, deux modes de panne.
- Serveur : LiveKit ou MediaMTX en mode WebRTC. Plus gourmand en CPU par session.

### Option C — service géré (Cloudflare Stream Live, Mux, LiveKit Cloud)

- Aucun serveur d'ingestion à exploiter.
- Facturation à la minute diffusée : simple au début, **très** coûteuse en cas de succès.

**Recommandation** : option A. Elle réutilise la compétence ffmpeg, ne dépend d'aucun fournisseur,
et permet d'ajouter WHIP plus tard sans casser les clients existants. WebRTC devient intéressant
quand un cas d'usage le réclame (jeux, réactions en direct), pas avant.

---

## 3. Architecture cible

```
 Téléphone (RTMPS)  ─┐
 OBS / Streamlabs   ─┼──►  Broadcast Gateway (MediaMTX)  ──►  Transcodeurs ffmpeg
 Navigateur (plus tard) ┘        │  authentifie la clé           (720p / 480p / 360p)
                                 │  publie un événement          │
                                 ▼                              ▼
                        Broadcast API (sessions)         Stockage + CDN (HLS)
                                 │                              │
                    ┌────────────┴───────────┐                  │
                    ▼                        ▼                  ▼
              Chat (WebSocket)        Viewer Analytics      Lecteur StreamSphere
                    │
                    ▼
              Moderation Service
```

Règles :

- **La clé identifie le compte, pas la session.** Une clé = un créateur. Une seconde connexion avec
  la même clé alors qu'une session est active est refusée (sauf si `allow_multi_stream` est activé
  explicitement par le fondateur) — c'est la protection contre le partage de clé.
- **Le flux ne traverse jamais l'API.** L'API gère des états ; le média passe par la gateway et le CDN.
- **Une session est un objet d'état**, pas une connexion : elle survit à une coupure de 30 s
  (configurable) pendant laquelle le statut passe `reconnecting` sans repasser par `waiting`.
- **Le chat est un service séparé** : il tombe sans interrompre la vidéo, et inversement.

---

## 4. Modèle de données (ajouts)

```
broadcast_sessions   id, owner_id, title, description, category, visibility,
                     chat_mode (all|subscribers|slow|off), status, created_at,
                     started_at, ended_at, peak_viewers, total_viewers,
                     watch_time_seconds, recording_enabled, replay_visibility,
                     failure_reason
broadcast_keys       id, owner_id, key_ciphertext, key_hint (4 derniers caractères),
                     created_at, rotated_at, revoked_at, last_used_at,
                     failed_attempts, locked_until
broadcast_events     id, session_id, type (start|reconnect|end|admin_stop|error),
                     payload jsonb, created_at
chat_messages        id, session_id, author_id, body, pinned, deleted_at, created_at
chat_sanctions       id, session_id, user_id, kind (mute|ban), reason, expires_at,
                     moderator_id, created_at
viewer_samples       session_id, sampled_at, concurrent_viewers
```

Notes :

- `status` suit exactement les neuf états du cahier des charges : `draft`, `scheduled`, `waiting`,
  `connecting`, `live`, `reconnecting`, `ended`, `failed`, `cancelled`. Les transitions sont
  validées côté serveur **et** côté client par la même table de transitions (section 6).
- `broadcast_keys.key_ciphertext` : la clé doit rester affichable (« copier la clé »), donc elle est
  **chiffrée** (AES-GCM, clé maître hors base) et non hachée. Conséquence assumée : une fuite de la
  base **plus** de la clé maître compromet les clés. Une clé hachée serait plus sûre mais rendrait
  l'affichage impossible. Mitigation : rotation à la demande, révocation immédiate, journal d'accès.
- `failed_attempts` / `locked_until` : verrouillage progressif après échecs d'authentification RTMP.

---

## 5. Sécurité des clés

| Exigence (§6.2) | Mise en œuvre |
| --- | --- |
| Entropie suffisante | 32 octets issus de `SecureRandom`, encodés base64url (43 caractères) |
| Stockage protégé | chiffrement AES-GCM ; clé maître dans un coffre séparé (variable d'environnement, jamais en base) |
| Jamais dans les journaux | filtre de journalisation qui remplace toute chaîne ressemblant à une clé par `[clé]` |
| Affichage masqué | `••••••••••••` + les 4 derniers caractères, révélation à la demande |
| Révocation immédiate | `revoked_at` + coupure de la session active par la gateway |
| Limitée au propriétaire | la clé n'est retournée qu'à `GET /v1/broadcast/keys` avec le JWT du propriétaire |
| Anti-abus | verrouillage après 5 échecs pendant 15 min, journalisation, alerte |

Côté application Android : la clé n'est **pas** stockée en clair. Le prototype la garde chiffrée
avec une clé AES générée dans l'Android Keystore (non exportable), et ne l'affiche que masquée.

---

## 6. Machine à états d'une session

```
draft ──► waiting ──► connecting ──► live ──► ended
  │          │            │            │
  │          │            ▼            ▼
  │          │          failed ◄── reconnecting
  │          ▼                          │
  └────► cancelled                      └──► live (retour)
```

Règles :

- `live → reconnecting` après 2 s sans paquet, retour en `live` dès reprise.
- `reconnecting → ended` si la coupure dépasse `reconnect_window_seconds` (défaut 30).
- `ended` est terminal ; une reprise crée une nouvelle session (traçabilité).
- Toute transition est écrite dans `broadcast_events` : on peut rejouer l'histoire d'un live.

Cette table est implémentée en Kotlin pur dans l'application (`BroadcastSessionMachine`) et testée ;
elle sera reprise telle quelle côté serveur pour éviter deux interprétations divergentes.

---

## 7. Encodage mobile

- **MediaCodec** (encodeur matériel H.264) + AAC, jamais d'encodeur logiciel sur mobile.
- Profils : 1080p@4 Mbps, 720p@2,5 Mbps, 480p@1,2 Mbps, 360p@700 kbps. Le débit cible s'adapte à la
  mesure du RTT et des pertes (dégradation d'abord, remontée lente ensuite).
- Image clé toutes les 2 s : indispensable pour qu'un spectateur qui arrive ait une image tout de
  suite et pour changer de qualité.
- **Service de premier plan** obligatoire (Android 14+ : type `camera`/`mediaProjection` selon le cas)
  + `WifiLock` et verrou d'écran partiel pendant la diffusion.
- Batterie : thermique surveillée (`PowerManager`), réduction automatique de la résolution au-delà de
  40 °C, message explicite au créateur.
- Basculement Wi-Fi ↔ données : `ConnectivityManager.NetworkCallback`, reconnexion avec délai
  exponentiel (1 s, 2 s, 4 s, 8 s, plafond 15 s).

---

## 8. Distribution et latence

| Technologie | Latence typique | Coût | Usage |
| --- | --- | --- | --- |
| HLS classique (segments 6 s) | 15-30 s | faible | replays, mauvaise connexion |
| LL-HLS (segments 2 s + partiels) | 4-8 s | faible | **par défaut** |
| WebRTC | 0,3-1 s | CPU plus élevé | jeux, interaction, plus tard |

Recommandation : LL-HLS par défaut, WebRTC en option par session. Le lecteur ExoPlayer gère le
multi-débit ; le choix de qualité reste manuel en option.

---

## 9. Chat

- WebSocket authentifié par JWT, un canal par session.
- Diffusion des messages par Redis pub/sub (permet plusieurs instances).
- Mode lent (1 message / 10 s), mode abonnés, messages épinglés, suppression, blocage.
- Filtrage : liste de mots + limitation de débit + détection de répétition. La décision reste humaine
  pour tout ce qui n'est pas du spam évident.
- Le chat tombe → la vidéo continue. La vidéo tombe → le chat affiche « diffusion interrompue ».

---

## 10. Coûts — le calcul qui compte

La diffusion en direct se facture en **gigaoctets sortants** :

```
Go servis = spectateurs moyens × débit (Mbps) × durée (heures) × 3600 / 8 / 1000
```

Exemples (débit 720p ≈ 2,5 Mbps) :

| Scénario | Go/mois | Coût CDN (0,01 €/Go) | Coût CDN (0,04 €/Go) |
| --- | --- | --- | --- |
| 10 lives de 1 h, 20 spectateurs | ~2 250 Go | ~22 € | ~90 € |
| 40 lives de 2 h, 100 spectateurs | ~90 000 Go | ~900 € | ~3 600 € |
| 1 live permanent, 1 000 spectateurs | ~810 000 Go | ~8 100 € | ~32 000 € |

À cela s'ajoutent : serveur d'ingestion (10-40 €/mois pour 10-20 sessions simultanées), CPU de
transcodage (le poste le plus lourd si l'on transcode 4 qualités par session : prévoir 1 vCPU par
transcodage 720p en `veryfast`), base et chat (négligeables).

**Le levier n'est pas le serveur, c'est le nombre de qualités et la politique de débit.** Deux
rendus (720p + 360p) au lieu de quatre divisent la facture de transcodage par deux et le stockage
HLS par deux ; le coût de diffusion, lui, suit le spectateur.

Conséquence pratique : plafonner à 720p pendant la bêta, avec 360p de secours.

---

## 11. Phasage

| Phase | Contenu | Charge | Prérequis |
| --- | --- | --- | --- |
| 0 | Socle serveur (mutualisé avec PULSE) | 8-12 sem. | décisions d'hébergement |
| 1 | Socle mobile : capture, clés, sessions, état, lecteur, chat de base | 6-9 sem. | gateway RTMPS |
| 2 | Amélioration mobile : qualité adaptative, notifications, stats, historique | 4-6 sem. | phase 1 |
| 3 | Diffusion externe : RTMPS public, clés, compatibilité OBS, surveillance | 3-4 sem. | phase 1 |
| 4 | Multiplateforme : web, Windows, macOS, iOS | 10-16 sem. | phases 1-3 |
| 5 | Évolutions : rediffusions, partage d'écran, clips PULSE, faible latence | 6-10 sem. | phase 4 |

**Android seul, bout en bout (phases 1 à 3) : 4 à 6 mois après le socle serveur.**

Le direct est plus dur que PULSE : une vidéo ratée se re-transcode, un live raté est un incident
public. Prévoir une phase de rodage avec 5 à 10 créateurs avant toute annonce.

---

## 12. Risques

| Risque | Impact | Réduction |
| --- | --- | --- |
| Bande passante imprévisible | facture | plafond de qualité, alertes de consommation, coupure automatique au-delà d'un seuil |
| Coupures mobiles | créateur mécontent | fenêtre de reconnexion 30 s, reprise sans nouvelle session |
| Partage de clé | un compte diffuse pour plusieurs | une session active par clé, alerte |
| Modération du chat en direct | charge humaine | mode lent, filtres, modérateurs désignés |
| Téléphones peu puissants | chute d'images | 480p par défaut si l'appareil est ancien, mesure avant le live |
| Droits des personnes filmées | juridique | enregistrement désactivé par défaut, information des participants |

---

## 13. Décisions à valider

1. **Ingestion** : RTMPS (option A) ou WebRTC/WHIP (option B) pour le mobile ?
2. **Hébergement de la gateway** : VPS unique au début, ou deux zones dès le lancement ?
3. **Qualités** : deux rendus (720p + 360p) ou quatre ?
4. **Plafond de diffusion** : quel budget mensuel maximum avant coupure automatique ?
5. **Enregistrement des lives** : activé par défaut ou désactivé par défaut ?
6. **Qui modère le chat** pendant la bêta ?

---

## 14. Ce qui est déjà fait dans l'application (0.9.0)

| Question | Réponse |
| --- | --- |
| Le format de clé est-il décidé ? | oui : 32 octets `SecureRandom`, base64url, affichage masqué |
| La clé est-elle stockée en clair ? | non : chiffrée AES-GCM avec une clé du Keystore Android |
| Les transitions d'état sont-elles ambiguës ? | non : table unique, testée, réutilisable côté serveur |
| La capture caméra fonctionne-t-elle ? | aperçu CameraX, permissions demandées à l'usage |
| Que reste-t-il à faire côté serveur ? | gateway, transcodage, HLS, chat, statistiques |
