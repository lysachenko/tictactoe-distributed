# --- Build stage ---
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /workspace

# Copy the whole multi-module project so the reactor can resolve inter-module
# dependencies (parent pom + sibling modules referenced via dependencyManagement).
COPY pom.xml .
COPY game-common/pom.xml game-common/pom.xml
COPY game-engine-service/pom.xml game-engine-service/pom.xml
COPY game-session-service/pom.xml game-session-service/pom.xml
COPY ui-service/pom.xml ui-service/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY integration-tests/pom.xml integration-tests/pom.xml

# Warm the dependency cache for this module and its parent only
RUN mvn -q -pl game-engine-service -am dependency:go-offline -DskipTests || true

COPY game-common/src game-common/src
COPY game-engine-service/src game-engine-service/src

RUN mvn -q -pl game-engine-service -am -DskipTests package

# --- Runtime stage ---
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

RUN addgroup -S spring && adduser -S spring -G spring
USER spring

COPY --from=build /workspace/game-engine-service/target/game-engine-service-exec.jar app.jar

EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
