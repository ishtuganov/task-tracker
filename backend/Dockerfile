# Сборка и запуск backend: docker build -t tracker-backend ./backend
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY config config
COPY src src
RUN mvn -B -q -DskipTests -Dcheckstyle.skip=true -Djacoco.skip=true package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
