# Aucune dépendance npm : le serveur n'utilise que la bibliothèque standard de Node.
FROM node:22-alpine

WORKDIR /app
COPY package.json ./
COPY index.mjs payments.mjs auth.mjs storage.mjs stripe-provider.mjs rate-limit.mjs ./

RUN addgroup -S app && adduser -S -G app app \
 && mkdir -p /data && chown app:app /data

USER app

# HOST=0.0.0.0 à l'intérieur du conteneur : nginx est un autre conteneur. Le port n'est
# jamais publié sur l'hôte (voir docker-compose.yml, `expose` et non `ports`).
ENV NODE_ENV=production \
    HOST=0.0.0.0 \
    PORT=8787 \
    DATA_FILE=/data/payments.json

EXPOSE 8787

HEALTHCHECK --interval=30s --timeout=3s --start-period=10s --retries=3 \
  CMD node -e "fetch('http://127.0.0.1:8787/v1/shop/plans').then(r=>process.exit(r.ok?0:1)).catch(()=>process.exit(1))"

CMD ["node", "index.mjs"]
