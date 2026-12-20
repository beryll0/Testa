# Build the frontend assets that will be served by the Spring Boot application.
FROM node:22-alpine AS frontend-build

# Work under /build, not /workspace: VibeHub's Kaniko keeps its build context in /workspace and
# does not snapshot that directory, so files created there were missing whenever a cached layer was
# reused (npm run build then failed with ENOENT on package.json, exit status 254).
WORKDIR /build/frontend

COPY frontend/package.json /tmp/testa-frontend-package.json
COPY frontend/package-lock.json /tmp/testa-frontend-package-lock.json

RUN cp /tmp/testa-frontend-package.json ./package.json \
    && cp /tmp/testa-frontend-package-lock.json ./package-lock.json \
    && npm ci --include=dev

COPY frontend/index.html ./index.html
COPY frontend/src/ ./src/
COPY frontend/public/ ./public/
COPY frontend/postcss.config.js frontend/tailwind.config.js frontend/tsconfig.json frontend/vite.config.ts ./

RUN npm run build
RUN tar -cf /tmp/frontend-dist.tar -C dist .

# Package the frontend assets together with the backend application.
FROM maven:3.9.15-eclipse-temurin-21-noble AS backend-build

WORKDIR /build/backend

COPY backend/pom.xml /tmp/testa-pom-v2.xml

RUN cp /tmp/testa-pom-v2.xml ./pom.xml \
    && ls -la pom.xml \
    && mvn -f ./pom.xml -B dependency:go-offline

COPY backend/src/ src/

COPY --from=frontend-build /tmp/frontend-dist.tar /tmp/frontend-dist.tar

RUN mkdir -p src/main/resources/static \
    && tar -xf /tmp/frontend-dist.tar -C src/main/resources/static \
    && rm /tmp/frontend-dist.tar

RUN ls -la pom.xml \
    && mvn -f ./pom.xml -B package -DskipTests \
    && cp target/backend-0.0.1-SNAPSHOT.jar /tmp/testa.jar

# Run the combined application as a non-root user.
FROM eclipse-temurin:21-jre-noble

WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl passwd \
    && groupadd --system --gid 10001 testa \
    && useradd --system --uid 10001 --gid testa --no-create-home --shell /usr/sbin/nologin testa \
    && rm -rf /var/lib/apt/lists/*

COPY --from=backend-build /tmp/testa.jar /app/testa.jar

EXPOSE 8080

HEALTHCHECK --interval=5s --timeout=3s --start-period=35s --retries=12 \
    CMD curl --fail --silent http://localhost:8080/api/v1/auth/csrf || exit 1

USER testa

ENTRYPOINT ["java", "-jar", "/app/testa.jar"]