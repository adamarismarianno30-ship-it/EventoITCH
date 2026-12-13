# Etapa 1: compilar el proyecto con Maven y Java 21.
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /proyecto

COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests clean package

# Etapa 2: ejecutar únicamente el JAR con Java 21.
FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /proyecto/target/proyecto-0.0.1-SNAPSHOT.jar app_eventoitch.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app_eventoitch.jar"]
