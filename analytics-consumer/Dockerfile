FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml .
COPY url-service/pom.xml url-service/pom.xml
COPY analytics-consumer/pom.xml analytics-consumer/pom.xml
COPY analytics-consumer/src analytics-consumer/src

RUN mvn -pl analytics-consumer -am package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/analytics-consumer/target/analytics-consumer-0.1.0.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
