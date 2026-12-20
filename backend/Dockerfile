# Build the Spring Boot application with the repository's Maven wrapper.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline
COPY src/ src/
RUN ./mvnw -B package -DskipTests

# Run the packaged application with a smaller JRE image.
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl passwd \
    && groupadd --system --gid 10001 testa \
    && useradd --system --uid 10001 --gid testa --no-create-home --shell /usr/sbin/nologin testa \
    && rm -rf /var/lib/apt/lists/*
COPY --from=build /workspace/target/backend-0.0.1-SNAPSHOT.jar /app/backend.jar
EXPOSE 8080
HEALTHCHECK --interval=5s --timeout=3s --start-period=35s --retries=12 \
    CMD curl --fail --silent http://localhost:8080/api/v1/auth/csrf || exit 1
USER testa
ENTRYPOINT ["java", "-jar", "/app/backend.jar"]
