# Etapa 1: Build da aplicacao com Maven e JDK 21
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline -B

COPY src ./src
RUN mvn clean package -DskipTests -B

# Etapa 2: Runtime leve com JRE 21
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN mkdir -p /app/data

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENV PORT=8080
ENV APP_PROFESSOR_DEMO_ENABLED=true

ENTRYPOINT ["java", "-jar", "app.jar"]
