FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre
RUN useradd -r -u 10001 gateway
USER gateway
COPY --from=build /src/target/einvoice-gateway-*.jar /app/einvoice-gateway.jar
ENTRYPOINT ["java", "-jar", "/app/einvoice-gateway.jar"]
