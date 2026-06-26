FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml .
COPY url-service/pom.xml url-service/pom.xml
COPY analytics-consumer/pom.xml analytics-consumer/pom.xml
COPY url-service/src url-service/src

RUN mvn -pl url-service -am package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/url-service/target/url-service-0.1.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
