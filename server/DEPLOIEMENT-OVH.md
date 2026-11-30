# Déployer sur un VPS OVH — pas à pas

Procédure complète pour mettre `server/` en ligne chez OVH. Tout vient des dépôts officiels Debian : aucune dépendance tierce, aucun script téléchargé puis exécuté.

**À lire avant de commencer** : ce serveur n'a ni persistance ni vérification des jetons. Déployé tel quel, il perd les abonnements au redémarrage et accepte n'importe quel jeton. C'est un **banc d'essai**, pas une caisse. Ne branche pas l'application dessus et n'ouvre pas la boutique avant d'avoir ajouté la base et l'authentification (voir « Ce qui manque encore »).

## 1. Ce qu'il faut commander

Sur ovh.com, rubrique **VPS** :

| Choix | Valeur | Pourquoi |
|---|---|---|
| Offre | la plus petite (VPS-1, ~2 vCPU / 2 Go / 40 Go NVMe) | le serveur tient dans 200 Mo de RAM |
| Système | **Debian 12** | dépôts officiels complets, rien à ajouter |
| Clé SSH | ajoute la tienne à la commande | évite le mot de passe root par e-mail |
| Snapshot | option payante (~1 €/mois) | sauvegarde en un clic avant chaque mise à jour |
| Domaine | un nom, ou un sous-domaine chez ton registrar | sans domaine, pas de HTTPS sérieux |

Compte 5 à 10 € par mois selon les promotions. Le prix exact bouge ; l'entrée de gamme suffit dans tous les cas.

Si tu n'as pas de clé SSH :

```bash
ssh-keygen -t ed25519 -C "streamshere-vps"
cat ~/.ssh/id_ed25519.pub      # colle ce contenu dans le formulaire OVH
```

## 2. DNS

Dans la zone DNS du domaine, un enregistrement **A** :

```
api    A    <IP du VPS>    TTL 300
```

Chez OVH : *Web Cloud → Noms de domaine → ta zone → Ajouter une entrée*. La propagation prend de quelques minutes à une heure. Vérifie avant d'aller plus loin :

```bash
dig +short api.tondomaine.fr     # doit renvoyer l'IP du VPS
```

## 3. Première connexion et durcissement

```bash
ssh root@<IP>

# utilisateur de service
adduser --disabled-password --gecos "" streamshere
usermod -aG sudo streamshere
install -d -m 700 -o streamshere -g streamshere /home/streamshere/.ssh
cp ~/.ssh/authorized_keys /home/streamshere/.ssh/authorized_keys
chown streamshere:streamshere /home/streamshere/.ssh/authorized_keys
chmod 600 /home/streamshere/.ssh/authorized_keys

# mises à jour de sécurité automatiques
apt update && apt upgrade -y
apt install -y unattended-upgrades ufw nginx certbot python3-certbot-nginx sqlite3 git curl
dpkg-reconfigure -plow unattended-upgrades

# pare-feu : SSH, HTTP, HTTPS
ufw allow 22/tcp && ufw allow 80/tcp && ufw allow 443/tcp
ufw --force enable

# mot de passe root désactivé : uniquement par clé désormais
sed -i 's/^#\?PermitRootLogin.*/PermitRootLogin prohibit-password/' /etc/ssh/sshd_config
sed -i 's/^#\?PasswordAuthentication.*/PasswordAuthentication no/' /etc/ssh/sshd_config
systemctl restart ssh
```

**Garde la session ouverte** jusqu'à avoir vérifié que `ssh streamshere@<IP>` fonctionne dans un second terminal. Si tu te coupes l'accès, il reste la console de secours OVH.

Pendant la phase d'essai, tu peux fermer le serveur à ton seul IP :

```bash
ufw delete allow 80/tcp
ufw delete allow 443/tcp
ufw allow from <ton IP> to any port 80,443 proto tcp
```

## 4. Installer le serveur

```bash
su - streamshere
git clone https://github.com/jean47/StreamShere.git
cd StreamShere/server
node --version          # Debian 12 fournit Node 18, suffisant ici
npm test                # 12 tests, doivent passer avant toute mise en ligne
```

Le secret du webhook, généré sur la machine et jamais affiché :

```bash
sudo install -d -m 750 -o root -g streamshere /etc/streamshere
sudo sh -c 'echo "PAYMENTS_WEBHOOK_SECRET=$(node -e "console.log(require(\"crypto\").randomBytes(32).toString(\"hex\"))")" > /etc/streamshere/payments.env'
sudo sh -c 'echo "PORT=8787" >> /etc/streamshere/payments.env'
sudo sh -c 'echo "DEV_MODE=1" >> /etc/streamshere/payments.env'
# Stripe (remplace les valeurs, ne les colle jamais dans un message ou un dépôt)
sudo sh -c 'echo "STRIPE_SECRET_KEY=sk_…" >> /etc/streamshere/payments.env'
sudo sh -c 'echo "STRIPE_WEBHOOK_SECRET=whsec_…" >> /etc/streamshere/payments.env'
sudo sh -c 'echo "STRIPE_PRICE_PREMIUM_MONTHLY=price_…" >> /etc/streamshere/payments.env'
sudo sh -c 'echo "STRIPE_PRICE_PREMIUM_YEARLY=price_…" >> /etc/streamshere/payments.env'
sudo sh -c 'echo "STRIPE_PRICE_CREATOR_MONTHLY=price_…" >> /etc/streamshere/payments.env'
sudo sh -c 'echo "STRIPE_PRICE_CREATOR_YEARLY=price_…" >> /etc/streamshere/payments.env'
# Identité (obligatoire pour encaisser : sans ça, DEV_MODE=1 reste un banc d'essai)
sudo sh -c 'echo "AUTH_JWKS_URL=https://wdaauxpzkhpozkonovbs.supabase.co/auth/v1/.well-known/jwks.json" >> /etc/streamshere/payments.env'
sudo sh -c 'echo "AUTH_ISSUER=https://wdaauxpzkhpozkonovbs.supabase.co/auth/v1" >> /etc/streamshere/payments.env'
sudo sh -c 'echo "AUTH_AUDIENCE=authenticated" >> /etc/streamshere/payments.env'
sudo chown root:streamshere /etc/streamshere/payments.env
sudo chmod 640 /etc/streamshere/payments.env
```

Pour lire le secret plus tard (nécessaire pour signer des évènements de test) : `sudo cat /etc/streamshere/payments.env`.

## 5. Service systemd

```bash
sudo tee /etc/systemd/system/streamshere-payments.service > /dev/null <<'UNIT'
[Unit]
Description=Paiements StreamShere
After=network.target

[Service]
Type=simple
User=streamshere
WorkingDirectory=/home/streamshere/StreamShere/server
EnvironmentFile=/etc/streamshere/payments.env
ExecStart=/usr/bin/node index.mjs
Restart=always
RestartSec=3

# durcissement
NoNewPrivileges=true
PrivateTmp=true
ProtectSystem=strict
ProtectHome=read-only
ReadWritePaths=/home/streamshere/StreamShere/server

[Install]
WantedBy=multi-user.target
UNIT

sudo systemctl daemon-reload
sudo systemctl enable --now streamshere-payments
sudo systemctl status streamshere-payments --no-pager
journalctl -u streamshere-payments -n 20 --no-pager
```

## 6. HTTPS avec nginx et certbot

```bash
sudo tee /etc/nginx/sites-available/streamshere-payments > /dev/null <<'CONF'
server {
    listen 80;
    server_name api.tondomaine.fr;

    location / {
        proxy_pass http://127.0.0.1:8787;
        proxy_set_header Host $host;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
CONF

sudo ln -sf /etc/nginx/sites-available/streamshere-payments /etc/nginx/sites-enabled/
sudo rm -f /etc/nginx/sites-enabled/default
sudo nginx -t && sudo systemctl reload nginx
sudo certbot --nginx -d api.tondomaine.fr --agree-tos -m ton@email.fr --redirect
```

Certbot installe le renouvellement automatique. Vérifie-le : `sudo certbot renew --dry-run`.

Le service n'écoute que sur `127.0.0.1` grâce à nginx ; le port 8787 n'est pas exposé, et ufw ne l'ouvre pas.

## 6 bis. Brancher Stripe

1. Créer les quatre prix dans le tableau de bord (prix récurrents, **`tax_behavior: inclusive`** puisque nos tarifs sont TTC).
2. Créer le point d'entrée webhook `https://api.tondomaine.fr/v1/webhooks/payments` avec les évènements `checkout.session.completed`, `invoice.paid`, `customer.subscription.deleted`.
3. Recopier les identifiants dans `/etc/streamshere/payments.env`, puis `sudo systemctl restart streamshere-payments`.
4. Vérifier dans les journaux : `journalctl -u streamshere-payments -n 20 --no-pager` doit annoncer « Prestataire : Stripe — 4 prix préenregistrés » et « Identité : jetons JWT vérifiés ».

Ne teste jamais avec une clé live : commence par `sk_test_…`, une carte `4242 4242 4242 4242`, et le mode test du tableau de bord.

## 7. Vérifier que ça répond

```bash
curl -s https://api.tondomaine.fr/v1/shop/plans
# {"plans":[{"id":"premium",...}]}

curl -s -X POST https://api.tondomaine.fr/v1/shop/session \
  -H 'authorization: Bearer essai' -H 'content-type: application/json' \
  -d '{"planId":"premium","period":"monthly"}'
# {"sessionId":"cs_...","checkoutUrl":"https://checkout.invalid/cs_...",...}
```

Si `checkout.invalid` apparaît, c'est normal : aucun prestataire n'est branché.

## 8. Sauvegardes

L'état vit dans `server/payments.json` (permissions 600, écriture atomique). Une copie quotidienne suffit :

```bash
sudo tee /etc/cron.daily/streamshere-backup > /dev/null <<'CRON'
#!/bin/sh
set -e
mkdir -p /var/backups/streamshere
cp /home/streamshere/StreamShere/server/payments.json /var/backups/streamshere/payments-$(date +%F).json
find /var/backups/streamshere -name '*.json' -mtime +14 -delete
CRON
sudo chmod +x /etc/cron.daily/streamshere-backup
```

Le snapshot OVH complète l'ensemble : il protège de la perte de la machine, pas d'une erreur de code.

## 9. Mettre à jour

```bash
su - streamshere
cd ~/StreamShere && git pull
cd server && npm test
sudo systemctl restart streamshere-payments
```

## Ce qui manque encore avant d'encaisser

Trois chantiers, dans cet ordre :

1. **Persistance** — faite (`storage.mjs`, fichier JSON atomique).
2. **Vérification des jetons** — faite (`auth.mjs`, JWKS). Reste à obtenir un jeton côté application.
3. **Prestataire** — fait (`stripe-provider.mjs`). Reste à créer les prix et le webhook dans le tableau de bord.

Et côté application : remplir les champs juridiques, puis lever `Shop.available`. La boutique affiche « Conditions réunies : 2/7 » tant que ce n'est pas fait.

## Coût récapitulé

| Poste | Ordre de grandeur |
|---|---|
| VPS OVH entrée de gamme | 5 à 10 € / mois |
| Snapshot | ~1 € / mois |
| Domaine (si tu n'en as pas) | ~10 € / an |
| Prestataire de paiement | commission au prélèvement, pas d'abonnement fixe chez Stripe |

Soit moins de 15 € par mois pour faire tourner la boutique — le vrai coût, c'est le compte marchand et la mise en conformité.

## 8. Variante Docker + nginx (0.9.7)

Les sections 4 et 5 décrivent une installation systemd. La variante ci-dessous isole le
serveur dans un conteneur et laisse nginx tenir l'exposition publique. Choisis l'une **ou**
l'autre, pas les deux : deux processus sur le port 8787 se disputeraient le port.

```bash
# sur le VPS, dans le dossier du dépôt
cd server
cp .env.example payments.env      # puis renseigner les valeurs réelles
chmod 600 payments.env            # secrets lisibles par root seulement

# certificat d'abord : certbot a besoin du port 80, que nginx n'occupe pas encore
sudo apt install -y certbot
sudo certbot certonly --standalone -d api.streamshere.app
sudo mkdir -p nginx/certs
sudo cp /etc/letsencrypt/live/api.streamshere.app/fullchain.pem nginx/certs/
sudo cp /etc/letsencrypt/live/api.streamshere.app/privkey.pem  nginx/certs/
sudo chown -R $USER nginx/certs

docker compose up -d --build
docker compose ps
```

**Le port 8787 ne doit jamais être publié.** `docker-compose.yml` utilise `expose`, pas
`ports`. Vérification :

```bash
ss -tlnp | grep -E ':(80|443|8787)\b'   # 8787 ne doit pas apparaître
curl -sS https://api.streamshere.app/v1/shop/plans | head -c 200
```

`payments.env` porte les mêmes variables que la section 4, plus `HOST=0.0.0.0`
(déjà posé par compose) et, si besoin, `SESSION_RATE_LIMIT` / `SESSION_RATE_WINDOW_MS`.
Le fichier de données vit dans le volume `paiements-data` : c'est lui qu'il faut sauvegarder.

```bash
docker compose exec paiements node -e "console.log(process.env.DATA_FILE)"
docker run --rm -v server_paiements-data:/data -v $PWD:/sortie alpine \
  tar czf /sortie/sauvegarde-paiements.tgz -C /data .
```

Renouvellement du certificat : `certbot renew` puis copie des deux fichiers et
`docker compose restart nginx`. Un cron mensuel suffit.
