FROM node:22-alpine AS builder
WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund

COPY . .
ARG VITE_CHRONOS_APLICACAO=concordia
ENV VITE_CHRONOS_APLICACAO=${VITE_CHRONOS_APLICACAO}
RUN npm run build
RUN if [ "$VITE_CHRONOS_APLICACAO" = "concordia" ]; then \
      VITE_CONCORDIA_APP_URL=/ npx vite build --config vite.landing.config.ts \
      && cp -r dist-landing/. dist/ \
      && cp apresentacao/arquitetura.html dist/arquitetura.html; \
    fi

FROM nginx:1.27-alpine
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=builder /app/dist /usr/share/nginx/html
ENV API_UPSTREAM=http://api:8080
EXPOSE 80
