# syntax=docker/dockerfile:1

###############################################################################
# Build stage : compile the application into an executable jar.
###############################################################################
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

COPY mvnw ./
COPY .mvn .mvn
COPY pom.xml ./
COPY src src

# Build the jar (tests run in CI, skipped here). The BuildKit cache mount keeps
# the local Maven repository across builds so dependencies are downloaded once.
RUN --mount=type=cache,target=/root/.m2 \
    chmod +x mvnw && ./mvnw -B -q clean package -Dmaven.test.skip=true \
    && cp target/*.jar app.jar

###############################################################################
# Runtime stage : slim JRE image running as a non-root user.
###############################################################################
FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app

RUN groupadd --system geofence && useradd --system --gid geofence geofence
COPY --from=build /workspace/app.jar app.jar
# Pre-create the image storage directory so a mounted volume inherits the right owner.
RUN mkdir -p /app/data/object-images && chown -R geofence:geofence /app
USER geofence

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
