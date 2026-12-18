FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

ARG SERVICE
COPY . .

RUN mvn -B -f pom.xml -pl "${SERVICE}" -am -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app

RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*

ARG SERVICE
COPY --from=build "/workspace/${SERVICE}/target/${SERVICE}-1.0.0-SNAPSHOT.jar" app.jar

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
