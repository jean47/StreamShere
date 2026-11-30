# Serveur de paiement — contrat d'API

Serveur de référence pour encaisser les abonnements StreamShere. **Aucune dépendance**, aucun compte marchand nécessaire pour le faire tourner : en mode développement, il se comporte comme le prestataire et se teste entièrement.

Ce qui n'y est **pas** : le prélèvement réel. Le jour où tu branches Stripe (ou Mollie, ou Adyen), tu remplaces une fonction — `provider.createCheckout` — et tu laisses le reste tel quel.

## Déploiement

Procédure complète pour un VPS OVH : [`DEPLOIEMENT-OVH.md`](DEPLOIEMENT-OVH.md).

## Lancer

```bash
cd server
PAYMENTS_WEBHOOK_SECRET=$(node -e "console.log(require('crypto').randomBytes(32).toString('hex'))") \
DEV_MODE=1 npm start
npm test        # 12 tests, sans réseau, sans clé
```

Le serveur refuse de démarrer sans `PAYMENTS_WEBHOOK_SECRET` (16 caractères minimum), et refuse `DEV_MODE=0` tant que la vérification des jetons utilisateur n'est pas branchée. Ces deux refus sont volontaires : ils empêchent de mettre en ligne un serveur qui accepterait n'importe qui.

## Les quatre routes

| Méthode | Route | Rôle | Authentification |
|---|---|---|---|
| GET | `/v1/shop/plans` | Catalogue et tarifs | publique |
| POST | `/v1/shop/session` | Ouvrir une session de paiement | jeton utilisateur |
| POST | `/v1/webhooks/payments` | Confirmation du prestataire | signature HMAC |
| GET | `/v1/subscriptions/me` | État de l'abonnement | jeton utilisateur |

### GET /v1/shop/plans

```json
{ "plans": [
  { "id": "premium", "title": "Premium", "monthly": 599, "yearly": 5999, "currency": "EUR" },
  { "id": "creator", "title": "Creator", "monthly": 999, "yearly": 9999, "currency": "EUR" }
] }
```

Les montants sont en centimes. C'est **la** source de vérité : l'application n'envoie jamais de prix.

### POST /v1/shop/session

```bash
curl -X POST localhost:8787/v1/shop/session \
  -H 'authorization: Bearer utilisateur-1' \
  -H 'content-type: application/json' \
  -d '{"planId":"premium","period":"monthly"}'
```

```json
{
  "sessionId": "cs_0f1c…",
  "checkoutUrl": "https://checkout.invalid/cs_0f1c…",
  "amount": 599,
  "currency": "EUR",
  "expiresAt": 1733000000000
}
```

`period` vaut `monthly` ou `yearly`. Le montant est recalculé depuis le catalogue : un champ `amount` envoyé par le client est ignoré, pas comparé. La session expire au bout de 30 minutes.

### POST /v1/webhooks/payments

C'est le prestataire qui appelle cette route, jamais l'application.

```http
POST /v1/webhooks/payments
x-streamshere-signature: t=1732999000,v1=<hmac-sha256 hexadécimal>
```

```json
{
  "id": "evt_123",
  "type": "checkout.completed",
  "data": { "sessionId": "cs_0f1c…", "amount": 599, "currency": "EUR", "status": "paid" }
}
```

La signature couvre la chaîne `"<t>.<corps brut>"`, avec la clé `PAYMENTS_WEBHOOK_SECRET`. Tolérance de 5 minutes, comparaison à temps constant.

Réponses : `200 {"ok":true,"activated":true}`, `200 {"ok":true,"duplicate":true}` pour un évènement déjà traité, `401` signature invalide ou expirée, `409` montant ou devise différents de la session, `404` session inconnue.

### GET /v1/subscriptions/me

```json
{ "status": "active", "planId": "premium", "period": "monthly",
  "startedAt": 1732999000000, "renewsAt": 1735591000000 }
```

Sans abonnement : `{"status":"none","planId":null,"period":null,"renewsAt":null}`.

## Règles encodées dans le code

1. **Le prix ne vient jamais du client.** `amountFor()` lit le catalogue.
2. **Une confirmation sans signature valide n'active rien.** Test dédié : après une signature invalide, l'abonnement précédent est toujours le seul actif.
3. **Rejouer un évènement ne réactive pas.** Les identifiants d'évènements traités sont mémorisés.
4. **Un montant différent de la session est un signal d'altération** : `409`, aucune activation.
5. **Aucune donnée de carte ne transite par ce serveur.** Le paiement se fait sur la page du prestataire ; on ne reçoit qu'un identifiant de session et un montant.
6. **Aucune clé secrète dans l'application.** Elle vit ici, lue depuis l'environnement.

## Identité — qui a le droit d'acheter

Le serveur ne croit personne sur parole : il vérifie un **jeton JWT** signé par un fournisseur d'identité, avec sa clé publique publiée en JWKS.

```bash
AUTH_JWKS_URL=https://wdaauxpzkhpozkonovbs.supabase.co/auth/v1/.well-known/jwks.json
AUTH_ISSUER=https://wdaauxpzkhpozkonovbs.supabase.co/auth/v1
AUTH_AUDIENCE=authenticated
```

Projet StreamShere : `wdaauxpzkhpozkonovbs`. Sa clé publique est de type **ES256** (P-256) — c'est le chemin `ES256` du vérificateur qui s'applique, pas RS256. Vérifié contre le vrai JWKS : un jeton forgé avec le bon `kid`, le bon `aud` et le bon `iss` mais signé par une autre clé est refusé en 401.

`auth.mjs` est volontairement indépendant du fournisseur : Supabase, Auth0, Keycloak, Firebase avec un émetteur JWT, ou un service maison — seule l'adresse du JWKS change.

Ce qui est refusé, et testé :

| Tentative | Réponse |
|---|---|
| `alg: none` | 401 — l'algorithme doit être RS256 ou ES256 |
| HS256 (confusion d'algorithme) | 401 |
| jeton signé par une autre clé | 401 |
| jeton expiré, ou sans `exp` | 401 |
| `aud` d'un autre service | 401 — sinon un jeton d'une autre application ouvrirait la boutique |
| `iss` inattendu | 401 |
| clé absente du JWKS | 401, après un rechargement (rotation de clé) |

Le JWKS est mis en cache cinq minutes ; une clé inconnue déclenche un rechargement unique avant refus.

Sans `AUTH_JWKS_URL`, le serveur retombe sur le mode banc d'essai (le jeton fait office d'identité) et **refuse de démarrer si `DEV_MODE=0`**. Avec `AUTH_JWKS_URL`, `DEV_MODE` n'a plus d'effet sur l'authentification.

### Ce qu'il reste à faire côté application

Le serveur sait vérifier un jeton ; l'application, elle, n'en obtient pas encore : les comptes sont locaux à l'appareil (`AuthRepository`, `SharedPreferences`). Il faut brancher la connexion sur le fournisseur choisi et envoyer `Authorization: Bearer <jeton>`. Tant que ce n'est pas fait, la boutique reste fermée côté APK — c'est la dernière marche, et elle est côté Android.

## Stripe

L'adaptateur `stripe-provider.mjs` parle à l'API Stripe sans SDK : un `POST` pour ouvrir une session, une vérification de signature pour les confirmations.

### Variables d'environnement

```bash
STRIPE_SECRET_KEY=sk_live_…            # ou sk_test_… pour les essais
STRIPE_WEBHOOK_SECRET=whsec_…          # secret du point d'entrée webhook
STRIPE_PRICE_PREMIUM_MONTHLY=price_…   # facultatif mais recommandé
STRIPE_PRICE_PREMIUM_YEARLY=price_…
STRIPE_PRICE_CREATOR_MONTHLY=price_…
STRIPE_PRICE_CREATOR_YEARLY=price_…
SHOP_SUCCESS_URL=https://tondomaine.fr/abonnement/merci
SHOP_CANCEL_URL=https://tondomaine.fr/abonnement/annule
```

Sans `STRIPE_SECRET_KEY`, le serveur reste en mode développement et renvoie `checkout.invalid`. Avec la clé mais sans `STRIPE_WEBHOOK_SECRET`, il refuse de démarrer : sans ce secret, aucune confirmation ne peut être vérifiée.

### Créer les prix — et pourquoi c'est mieux que `price_data`

Dans le tableau de bord Stripe : *Catalogue de produits* → un produit « StreamShere Premium » → un prix récurrent de 5,99 € avec **`tax_behavior: inclusive`**.

C'est ce dernier point qui compte. Nos tarifs sont TTC, et `price_data` (le repli quand aucun identifiant de prix n'est fourni) ne permet pas de déclarer un prix TTC. Sans `tax_behavior: inclusive`, Stripe Tax ne peut pas extraire la TVA correctement et le client paierait la taxe par-dessus.

Le repli existe pour les essais : le montant vient alors du catalogue interne, jamais du client.

### Webhook

Tableau de bord Stripe → *Développeurs → Webhooks → Ajouter un point d'entrée* :

- URL : `https://api.tondomaine.fr/v1/webhooks/payments`
- Évènements : `checkout.session.completed`, `invoice.paid`, `customer.subscription.deleted`

Le secret `whsec_…` affiché à la création va dans `STRIPE_WEBHOOK_SECRET`.

Ce que le serveur en fait :

| Évènement Stripe | Effet |
|---|---|
| `checkout.session.completed` | active si `payment_status` vaut `paid` ou `no_payment_required`, et si le montant égale celui du catalogue |
| `invoice.paid` | repousse `renewsAt` à la fin de la période payée |
| `customer.subscription.deleted` | passe l'abonnement en `cancelled`, en conservant la date de fin |
| tout le reste | `200 {"ok":true,"ignored":true}` — ignoré, pas rejeté |

### Essayer sans dépenser

```bash
stripe listen --forward-to localhost:8787/v1/webhooks/payments
# affiche un whsec_… de test à mettre dans STRIPE_WEBHOOK_SECRET
```

Carte de test : `4242 4242 4242 4242`, une date future quelconque, un CVC à trois chiffres.

### Ce que l'adaptateur ne fait pas

- **Pas de portail client.** La résiliation en libre-service se configure côté Stripe (portail de facturation) et doit être exposée dans l'application. Le serveur sait seulement recevoir la conséquence (`customer.subscription.deleted`).
- **Pas de route de remboursement.** Stripe le fait depuis son tableau de bord ; l'abonnement se met à jour via les évènements.
- **Pas de gestion des échecs de paiement.** Stripe relance (dunning) et finit par résilier ; on suit `invoice.paid` et `customer.subscription.deleted`.
- **`current_period_end`** a changé de place selon les versions d'API Stripe ; s'il est absent, `renewsAt` est laissé tel quel plutôt que recalculé au hasard.

## Brancher un vrai prestataire

Il reste trois choses, dans cet ordre :

1. **La vérification des jetons.** Faite : voir la section « Identité ». Reste à obtenir un jeton côté application.
2. **Le guichet de paiement.** Déjà fait pour Stripe : voir la section ci-dessus. `index.mjs` branche l'adaptateur dès que `STRIPE_SECRET_KEY` est présent.
3. **La persistance.** Faite : `storage.mjs` écrit l'état dans un fichier JSON après chaque changement (fichier temporaire puis renommage atomique, permissions 600, liste d'évènements bornée à 500). Un fichier corrompu est déplacé, jamais écrasé. Le jour où il faudra plusieurs instances ou des requêtes, `createJsonStore` se remplace par SQLite — même interface `load`/`save`.

Manquent aussi, et ce n'est pas du code : les mentions légales, les CGV, la TVA, et le droit de rétractation. En France, encaisser sans ces éléments n'est pas un raccourci, c'est une infraction.

## Côté application

Rien n'est branché : la boutique reste en vitrine (`ShopStatus.OPENING_SOON`). Le jour où ce serveur tourne, l'écran Boutique appellera `/v1/shop/session`, ouvrira `checkoutUrl`, puis interrogera `/v1/subscriptions/me` au retour. Le champ `available` des plans passera à `true` — c'est le seul verrou à lever côté APK.
