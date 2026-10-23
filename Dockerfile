FROM maven:3.9-eclipse-temurin-21

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package dependency:copy-dependencies -DskipTests

CMD ["java", "-cp", "target/classes:target/dependency/*", "school.sptech.Main"]

# docker run --rm --env-file .env cryptosight-jar-mvn:1.0