FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY target/java-jira-integration-1.0-SNAPSHOT-jar-with-dependencies.jar app.jar

CMD ["java", "-jar", "app.jar"]
