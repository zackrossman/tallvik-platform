FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre
RUN useradd -r -u 10001 ledger
USER ledger
COPY --from=build /src/target/ledger-api-*.jar /app/ledger-api.jar
ENTRYPOINT ["java", "-jar", "/app/ledger-api.jar"]
