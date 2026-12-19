FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY build.sh .
COPY src/main src/main
RUN sh build.sh

FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
COPY --from=build /app/target/translator.jar target/translator.jar
COPY tests/cases tests/cases

FROM runtime AS tests
COPY tests/expected.txt tests/run.sh tests/
ENTRYPOINT ["sh", "tests/run.sh"]

FROM runtime AS app
ENTRYPOINT ["java", "-jar", "target/translator.jar"]
