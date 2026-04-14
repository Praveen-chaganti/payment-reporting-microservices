FROM maven:3.9.8-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY shared-lib ./shared-lib
COPY intake-service ./intake-service

RUN mvn -q -f shared-lib/pom.xml install -DskipTests
RUN mvn -q -f intake-service/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/intake-service/target/*.jar app.jar
ENTRYPOINT ["java","-jar","/app/app.jar"]
