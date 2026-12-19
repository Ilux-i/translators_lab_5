FROM maven:3.9-eclipse-temurin-21 AS tests
WORKDIR /app
COPY pom.xml .
COPY src src
COPY tests/cases tests/cases
RUN mvn -B -ntp -Dmaven.repo.local=/app/.m2 package
CMD ["mvn", "-o", "-B", "-ntp", "-Dmaven.repo.local=/app/.m2", "test"]

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=tests /app/target/translator.jar .
COPY tests/cases tests/cases
ENTRYPOINT ["java", "-jar", "translator.jar"]
