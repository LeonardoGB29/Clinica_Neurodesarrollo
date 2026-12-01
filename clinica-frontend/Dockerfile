
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci  
COPY . .
# Ruta relativa: Nginx hace proxy hacia la API (ver nginx.conf).
# Se incrusta en el JS durante el build; sobrescribible con --build-arg.
ARG VITE_API_URL=/api/v1
ARG VITE_PACIENTE_ID=pac-0231
ENV VITE_API_URL=$VITE_API_URL VITE_PACIENTE_ID=$VITE_PACIENTE_ID
RUN npm run build


FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
