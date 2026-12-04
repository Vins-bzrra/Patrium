FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app
# Dependências primeiro: só são baixadas de novo quando o pom.xml muda.
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q clean package -DskipTests


FROM eclipse-temurin:21-jre-alpine

# Fontes para o Apache POI medir colunas nas exportações (Alpine não traz nenhuma) e fuso horário.
RUN apk add --no-cache fontconfig ttf-dejavu tzdata \
    && addgroup -S patrium && adduser -S patrium -G patrium \
    && mkdir -p /app/data && chown patrium:patrium /app/data

WORKDIR /app
COPY --from=build /app/target/patrium-api-*.jar ./patrium-api.jar
COPY docker-entrypoint.sh /usr/local/bin/docker-entrypoint.sh
RUN chmod +x /usr/local/bin/docker-entrypoint.sh

USER patrium
EXPOSE 8082
ENTRYPOINT ["docker-entrypoint.sh"]
