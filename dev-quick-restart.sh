#!/bin/bash
#
# Quick restart for development: rebuild the Spring Boot jar using the build
# container's Java 26, copy it to the running container, and restart.
#
set -e

cd "$(dirname "$0")"

echo "🔧 Quick rebuild and restart (compiling in Docker with Java 26)..."
echo ""

# 1. Build the jar using Docker's build stage (Java 26)
echo "📦 Building Spring Boot jar in Docker..."
docker build --target build -t geofence-build-temp . --quiet

# 2. Extract the jar from the build image
echo "📋 Extracting jar from build image..."
docker create --name geofence-build-extract geofence-build-temp
docker cp geofence-build-extract:/workspace/app.jar ./target/app.jar
docker rm geofence-build-extract

# 3. Copy the new jar into the running container
echo "📋 Copying jar to running container..."
docker cp ./target/app.jar geofence-api:/app/app.jar

# 4. Restart the container (picks up the new jar)
echo "🔄 Restarting container..."
docker restart geofence-api

# 5. Wait for app to be ready
echo "⏳ Waiting for API to be ready..."
for i in {1..30}; do
    if curl -sf http://localhost:8080/v3/api-docs >/dev/null 2>&1; then
        echo "✅ API ready!"
        exit 0
    fi
    sleep 2
done

echo "⚠️  API didn't start in time. Check logs with: docker logs geofence-api -f"
exit 1
