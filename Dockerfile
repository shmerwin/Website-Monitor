# syntax=docker/dockerfile:1

# ---- Build stage: compile and package with the Maven wrapper -----------------------------
FROM eclipse-temurin:25-jdk AS build
WORKDIR /build

# Download dependencies first, so this layer is cached as long as pom.xml does not change.
COPY mvnw pom.xml ./
COPY .mvn/ .mvn/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q dependency:go-offline

COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -q package -DskipTests \
    && cp target/website-monitor-*.jar application.jar \
    # Split the jar into layers (dependencies change rarely, application code often).
    && java -Djarmode=tools -jar application.jar extract --layers --destination extracted

# ---- Runtime stage: JRE only, non-root user -------------------------------------------------
FROM eclipse-temurin:25-jre
RUN groupadd --system monitor && useradd --system --gid monitor --uid 10001 monitor
WORKDIR /app

COPY --from=build /build/extracted/dependencies/ ./
COPY --from=build /build/extracted/spring-boot-loader/ ./
COPY --from=build /build/extracted/snapshot-dependencies/ ./
COPY --from=build /build/extracted/application/ ./

USER monitor
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "application.jar"]
