FROM maven:3.9-eclipse-temurin-21 AS tests
WORKDIR /app
COPY pom.xml .
COPY src src
COPY tests/cases tests/cases
CMD ["mvn", "-B", "test"]

FROM tests AS build
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/translator.jar .
COPY tests/cases tests/cases
ENTRYPOINT ["java", "-jar", "translator.jar"]
