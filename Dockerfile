FROM gradle:8-jdk21-alpine AS build
WORKDIR /app
COPY . .
# There is no Docker Engine inside "docker build", so tests tagged 'docker' (Testcontainers) are excluded here;
# they run locally and in CI (.github/workflows/gradle.yml). All other tests still gate the image build.
RUN gradle build --no-daemon -PexcludeDockerTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/libs/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]