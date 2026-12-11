FROM gradle:8.11-jdk21 AS build
WORKDIR /src
COPY . .
RUN gradle -q installDist

FROM eclipse-temurin:21-jre
RUN useradd -r -u 10001 bank
USER bank
COPY --from=build /src/build/install/bank-connect /app
ENTRYPOINT ["/app/bin/bank-connect"]
