FROM node:24-alpine
WORKDIR /app
COPY serveur.mjs .
# Les demandes survivent à un redémarrage ; jamais root
RUN mkdir /donnees && chown node:node /donnees
USER node
EXPOSE 8080
CMD ["node", "serveur.mjs"]
