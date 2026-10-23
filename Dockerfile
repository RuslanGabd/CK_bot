# syntax=docker/dockerfile:1
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml ./
COPY src ./src
# Optional build secrets support enterprise proxies without copying settings into layers.
RUN --mount=type=cache,target=/root/.m2/repository \
    --mount=type=secret,id=maven_settings,target=/tmp/maven-settings.xml \
    --mount=type=secret,id=java_cacerts,target=/tmp/java-cacerts \
    if [ -f /tmp/java-cacerts ]; then export MAVEN_OPTS="-Djavax.net.ssl.trustStore=/tmp/java-cacerts"; fi; \
    if [ -f /tmp/maven-settings.xml ]; then \
      mvn -B -ntp -s /tmp/maven-settings.xml -DskipTests package; \
    else mvn -B -ntp -DskipTests package; fi

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN mkdir -p /app/data /app/logs && chown -R 10001:10001 /app
COPY --from=build --chown=10001:10001 /build/target/ckbot.jar /app/ckbot.jar
USER 10001:10001
VOLUME ["/app/data", "/app/logs"]
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "/app/ckbot.jar"]
