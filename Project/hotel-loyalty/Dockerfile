# hotel-loyalty monolith (Spring Boot 4, Java 21, JSP views)
# Runs with `mvn spring-boot:run`, the same way as locally, so the JSP pages in
# src/main/webapp are served exactly as in development.
FROM maven:3.9-eclipse-temurin-21
WORKDIR /app

# 1) Download dependencies first, so later rebuilds after code changes are fast
COPY pom.xml .
RUN mvn -B -q dependency:go-offline || true

# 2) Copy the source and compile once at build time (tests are run separately)
COPY src ./src
RUN mvn -B -q -DskipTests package

EXPOSE 8080
# H2 database file and embedded Artemis journal live here
VOLUME ["/app/data"]
CMD ["mvn", "-B", "-q", "-DskipTests", "spring-boot:run"]
