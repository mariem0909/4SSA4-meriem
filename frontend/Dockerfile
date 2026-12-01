# =====================================================================
#  Frontend Angular - image Docker multi-étapes
#  Étape 1 : compilation Angular avec Node (image jetable)
#  Étape 2 : seuls les fichiers compilés sont servis par Nginx (image légère)
# =====================================================================

# ---------- Étape 1 : build ----------
FROM node:24-alpine AS build
WORKDIR /app

# On copie d'abord package*.json pour profiter du cache Docker :
# "npm ci" n'est relancé que si les dépendances changent.
COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npx ng build --configuration production

# ---------- Étape 2 : exécution ----------
FROM nginx:alpine
LABEL maintainer="Meriem - 4SSA4" \
      projet="gestion-projets-frontend"

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/frontend/browser /usr/share/nginx/html

EXPOSE 80
