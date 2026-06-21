# syntax=docker/dockerfile:1

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -q -B dependency:go-offline || true
COPY src ./src
RUN mvn -q -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/target/oauth-zero-*-auth.jar /app/auth.jar
COPY --from=build /workspace/target/oauth-zero-*-rs.jar   /app/rs.jar
COPY config ./config

ENV APP=auth
ENTRYPOINT ["sh", "-c", "java -jar /app/${APP}.jar"]