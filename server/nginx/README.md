# Reverse proxy

`streamshere.conf` suppose le nom `api.streamshere.app`. Remplace-le par le tien.

Certificats attendus dans `nginx/certs/` : `fullchain.pem` et `privkey.pem`. Avec Let's Encrypt
sur l'hôte, monte plutôt `/etc/letsencrypt/live/<domaine>/` dans le conteneur et adapte les
deux chemins. La génération demande le port 80 libre : lance `certbot certonly --standalone`
**avant** le premier `docker compose up`, puis renouvelle par cron.

Le port 8787 n'est jamais publié : `docker compose ps` doit montrer `8787/tcp` sans
correspondance côté hôte, et `ss -tlnp` sur l'hôte ne doit rien voir d'autre que 22, 80 et 443.
