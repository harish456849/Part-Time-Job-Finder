# Builds one runnable image per service from source.
#
#   docker build -f backend/Dockerfile --build-arg SERVICE=auth-service backend
#
# Used by the "stack" profile in docker-compose.yml and by Render:
#   docker compose --profile stack up -d --build
#
# The first stage runs Maven inside the image, so a local `mvn package` is
# not required. Build context is backend/ and SERVICE is one of:
#   discovery-server, config-server, api-gateway,
#   auth-service, job-service, application-service

FROM maven:3.9-eclipse-temurin-21 AS build

ARG SERVICE
WORKDIR /src

# Copy the backend multi-module project so Maven can build the selected
# module and the shared `common` module it depends on.
COPY . .
RUN test -f "${SERVICE}/pom.xml" \
    && mvn -B -ntp -pl "${SERVICE}" -am -DskipTests package

FROM eclipse-temurin:21-jre

ARG SERVICE
WORKDIR /app
COPY --from=build /src/${SERVICE}/target/${SERVICE}-0.0.1-SNAPSHOT.jar app.jar

# Services read the port from Spring's `${PORT:...}` placeholder. Render sets
# PORT (default 10000); locally each service keeps its usual default.
ENV JAVA_OPTS="-Xmx320m"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
