FROM maven:3.9.8-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY shared-lib ./shared-lib
COPY api-gateway ./api-gateway

RUN mvn -q -f shared-lib/pom.xml install -DskipTests
RUN mvn -q -f api-gateway/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/api-gateway/target/*.jar app.jar
ENTRYPOINT ["java","-jar","/app/app.jar"]
