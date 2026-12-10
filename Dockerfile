# syntax=docker/dockerfile:1

# 1) Build: compile with the Gradle wrapper, no Java needed on the build host
FROM eclipse-temurin:25-jdk-alpine AS build
WORKDIR /workspace
COPY gradlew settings.gradle.kts build.gradle.kts ./
COPY gradle/wrapper gradle/wrapper
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon dependencies > /dev/null
COPY src src
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon bootJar -x test

# 2) Split the jar into layers so Docker caches dependencies (rarely change) separately from code
FROM eclipse-temurin:25-jre-alpine AS extract
WORKDIR /builder
COPY --from=build /workspace/build/libs/pickrr-*.jar application.jar
RUN java -Djarmode=tools -jar application.jar extract --layers --destination extracted

# 3) Runtime: JRE only, running as a non-root user
FROM eclipse-temurin:25-jre-alpine
RUN addgroup -S pickrr && adduser -S pickrr -G pickrr
USER pickrr
WORKDIR /app
COPY --from=extract /builder/extracted/dependencies/ ./
COPY --from=extract /builder/extracted/spring-boot-loader/ ./
COPY --from=extract /builder/extracted/snapshot-dependencies/ ./
COPY --from=extract /builder/extracted/application/ ./
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "application.jar"]
