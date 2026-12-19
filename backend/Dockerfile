# Builds one runnable image per service from prebuilt Maven jars.
#
#   cd backend
#   mvn -DskipTests package
#
# Used by the "stack" profile in docker-compose.yml:
#   docker compose --profile stack up -d --build
FROM eclipse-temurin:21-jre

ARG SERVICE
WORKDIR /app
COPY ${SERVICE}/target/${SERVICE}-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-Xmx320m", "-jar", "/app/app.jar"]
