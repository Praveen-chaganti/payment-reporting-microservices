FROM maven:3.9.8-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY shared-lib ./shared-lib
COPY replay-service ./replay-service

RUN mvn -q -f shared-lib/pom.xml install -DskipTests
RUN mvn -q -f replay-service/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/replay-service/target/*.jar app.jar
ENTRYPOINT ["java","-jar","/app/app.jar"]
