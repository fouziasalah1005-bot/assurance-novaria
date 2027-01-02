#________________________Stage Build___________________
FROM --platform=$BUILDPLATFORM node:24-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build


#________________________Stage Runtime_________________
FROM nginxinc/nginx-unprivileged:1.29-alpine
# Au démarrage, l'image remplace OIDC_URL dans ce modèle
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /app/dist/indemnia/browser /usr/share/nginx/html
EXPOSE 8080
