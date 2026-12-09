# ===== Dependencias =====
FROM node:22-alpine AS deps
WORKDIR /app
COPY package*.json ./
RUN npm ci

# ===== Pruebas: lint (el pipeline construye hasta aquí con --target test) =====
FROM deps AS test
COPY . .
RUN npm run lint

# ===== Compilar =====
FROM deps AS build
COPY . .
# Ruta de la API y ruta pública de la app (las fija el compose según el ambiente)
ARG VITE_API_URL=http://localhost:8080/api
ARG VITE_BASE=/
ENV VITE_API_URL=$VITE_API_URL VITE_BASE=$VITE_BASE
RUN npm run build

# ===== Servir =====
FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80