# syntax=docker/dockerfile:1

FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /workspace

COPY app/gradle ./gradle
COPY app/gradlew app/settings.gradle.kts app/build.gradle.kts ./
COPY app/src ./src

RUN chmod +x gradlew && ./gradlew bootJar --no-daemon

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

RUN addgroup --system parking && adduser --system --ingroup parking parking

COPY --from=build --chown=parking:parking \
    /workspace/build/libs/estapar-parking-0.0.1-SNAPSHOT.jar app.jar

USER parking

EXPOSE 3003

ENTRYPOINT ["java", "-jar", "app.jar"]
