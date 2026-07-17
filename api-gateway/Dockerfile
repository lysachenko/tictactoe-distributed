# --- Build stage ---
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /workspace

COPY pom.xml .
COPY game-common/pom.xml game-common/pom.xml
COPY game-engine-service/pom.xml game-engine-service/pom.xml
COPY game-session-service/pom.xml game-session-service/pom.xml
COPY ui-service/pom.xml ui-service/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY integration-tests/pom.xml integration-tests/pom.xml

RUN mvn -q -pl api-gateway -am dependency:go-offline -DskipTests || true

COPY api-gateway/src api-gateway/src

RUN mvn -q -pl api-gateway -am -DskipTests package

# --- Runtime stage ---
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

RUN addgroup -S spring && adduser -S spring -G spring
USER spring

COPY --from=build /workspace/api-gateway/target/api-gateway-exec.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
