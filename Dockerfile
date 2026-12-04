FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*-jar-with-dependencies.jar app.jar

# porta do servidor que gera o PDF do relatório
EXPOSE 8081

# lê a ETL a cada 1 minuto e sincroniza o Jira
CMD ["java", "-jar", "app.jar"]