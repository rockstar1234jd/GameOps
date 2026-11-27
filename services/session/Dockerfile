FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /workspace

COPY pom.xml .
COPY services/common/pom.xml services/common/pom.xml
COPY services/player/pom.xml services/player/pom.xml
COPY services/leaderboard/pom.xml services/leaderboard/pom.xml
COPY services/session/pom.xml services/session/pom.xml

COPY services/common/src services/common/src
COPY services/session/src services/session/src

RUN apk add --no-cache maven \
    && mvn -pl services/session -am clean package -DskipTests -B

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN addgroup -S gameops && adduser -S gameops -G gameops
COPY --from=build /workspace/services/session/target/session-service-*.jar app.jar

USER gameops
EXPOSE 8083
ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
