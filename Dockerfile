FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY target/java-jira-integration-1.0-SNAPSHOT-jar-with-dependencies.jar app.jar

# porta do servidor que gera o PDF do relatório
EXPOSE 8081

# lê a ETL a cada 1 minuto e sincroniza o Jira
CMD ["java", "-jar", "app.jar"]