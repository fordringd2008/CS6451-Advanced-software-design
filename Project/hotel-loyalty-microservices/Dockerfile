# hotel-loyalty microservices (Spring Boot 4, Java 21)
# One multi-stage file for all four services. The build stage compiles the whole
# Maven reactor once (shared by the four images through the build cache); the
# runtime stage copies the jar of the service named by the SERVICE build argument.
#   docker build --build-arg SERVICE=identity-service -t hotel-loyalty-identity .

# ---------- 1) build ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
# poms first, so dependencies are cached until a pom changes
COPY pom.xml .
COPY identity-service/pom.xml   identity-service/
COPY points-service/pom.xml     points-service/
COPY catalog-service/pom.xml    catalog-service/
COPY redemption-service/pom.xml redemption-service/
RUN mvn -B -q dependency:go-offline || true
# sources; tests are run outside Docker (./mvnw clean verify)
COPY identity-service/src   identity-service/src
COPY points-service/src     points-service/src
COPY catalog-service/src    catalog-service/src
COPY redemption-service/src redemption-service/src
RUN mvn -B -q -DskipTests package

# ---------- 2) runtime ----------
FROM eclipse-temurin:21-jre
ARG SERVICE
WORKDIR /app
COPY --from=build /src/${SERVICE}/target/${SERVICE}-0.0.1-SNAPSHOT.jar app.jar
# H2 files (./data/<service>) and the points-service Artemis journal live here
VOLUME ["/app/data"]
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
