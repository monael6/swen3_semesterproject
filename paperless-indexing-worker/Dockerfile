FROM maven:3.9.11-eclipse-temurin-25 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline
COPY src src
RUN mvn -q clean package

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /workspace/target/paperless-indexing-worker.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
