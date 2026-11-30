# Abonnements combinés — plan technique

Statut : Phase 1 livrée (domaine de calcul), rien n'est activé, rien n'est publié.
Cahier des charges de référence : « Abonnements combinés et avantages Premium », v1.0.

## Ce qui est en place

Le module `billing/` est du Kotlin pur (aucun import Android, aucun réseau). Il ne modifie
aucun écran et ne change aucun tarif : il calcule, il ne facture pas.

| Fichier | Rôle |
| --- | --- |
| `Money.kt` | Montants en centimes (`Long`), format et analyse « 2,69 € » |
| `Rounding.kt` | Arrondi au centime en arithmétique entière (zéro flottant) |
| `Catalog.kt` | Tarifs du §2 : grades 0 / 5,99 / 9,99 €, niveaux 2,99 / 4,99 / 9,99 € |
| `RevenueSplit.kt` | 85 / 15 sur le prix de référence |
| `DiscountEngine.kt` | Éligibilité, remise, devis combiné, budget |
| `Invoice.kt` | Facture avec les huit montants du §6 |
| `Subscription.kt` | Cycle de vie : renouvellement, échec, résiliation, remboursement |
| `Ledger.kt` | Journal en ajout seul, clé d'idempotence |
| `BundleSettings.kt` | Paramètres du centre de contrôle + journal d'audit |
| `BillingFlags.kt` | Verrous du §12, tous fermés |

## Règles de calcul

- Remise = `arrondi_centime(prix × taux)`, prix réduit = `prix − remise`. Le cahier des
  charges donne déjà les résultats (2,69 / 4,49 / 8,99 €), ce qui fixe l'arrondi au centime
  le plus proche.
- Créateur = `arrondi_centime(0,85 × prix de référence)` ; commission StreamSphere =
  `prix de référence − créateur`. Un seul arrondi : la somme vaut toujours le prix exact.
- La remise est un coût StreamSphere : `net plateforme = commission − remise`.

| Niveau | Référence | Remise | Payé | Créateur | Commission | Net |
| --- | --- | --- | --- | --- | --- | --- |
| Fan | 2,99 € | 0,30 € | 2,69 € | 2,54 € | 0,45 € | 0,15 € |
| VIP | 4,99 € | 0,50 € | 4,49 € | 4,24 € | 0,75 € | 0,25 € |
| Légende | 9,99 € | 1,00 € | 8,99 € | 8,49 € | 1,50 € | 0,50 € |

Exemple combiné du §3.3 vérifié : 5,99 + 2,99 = 8,98 € ; 5,99 + 2,69 = 8,68 € ; 0,30 € d'économie.

## Invariants vérifiés par le code et les tests

- `payable = référence − remise`
- `créateur + commission = référence`
- `économie = coût de la remise`
- `net plateforme = commission − remise`
- remboursement : `reprise créateur + reprise plateforme = montant remboursé`
- un événement rejoué ne passe qu'une fois (clé d'idempotence)
- un abonnement résilié ne se renouvelle pas, les autres restent actifs
- une facture réglée n'est jamais réécrite

## Tests

39 tests dans `app/src/test/java/com/streamshere/app/billing/`, au centime :
catalogue, arrondis, éligibilité Free/Premium/Creator, cumul de plusieurs abonnements,
exemple combiné du §3.3, budget de remise, fenêtre de promotion, renouvellement avec et
sans remise, perte du grade, résiliation individuelle, échec de paiement, remboursement
partiel et total, webhook rejoué, journal d'audit, verrous fermés.

## Point d'attention commercial

Avec 85 % au créateur et 10 % de remise, la marge StreamSphere est de 5 % du prix de
référence. Sur un abonnement Fan, 0,15 € ne couvre pas les frais Stripe (~0,29 €) : le
combiné est structurellement déficitaire sur les petits montants tant que le traitement
des frais n'est pas décidé. Trois options : absorber, imputer les frais, ou plafonner la
remise. Décision réservée au fondateur.

## Phases suivantes

| Phase | Contenu | Réseau |
| --- | --- | --- |
| 2 | Persistance locale + écrans « Mes abonnements » et « Découvrir les offres » (passerelle factice) | non |
| 3 | Espace créateur « Mes abonnés » + centre de contrôle + audit | non |
| 4 | Backend + Stripe TEST (webhooks signés, Connect test) | oui |
| 5 | Durcissement, rapport de validation | — |

L'ouverture commerciale exige une autorisation explicite du fondateur ; aucune date ne
l'active automatiquement.

## Décisions en attente

1. « StreamSphere » est-il un produit distinct de StreamShere, ou la suite de l'app Android ?
2. Interface visée : mobile, web, ou les deux (le §10 parle du navigateur) ?
3. Hébergement du backend et détenteur des clés Stripe TEST (Phase 4).
4. Traitement des frais de paiement (point d'attention ci-dessus).
