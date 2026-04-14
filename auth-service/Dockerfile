FROM maven:3.9.8-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY shared-lib ./shared-lib
COPY auth-service ./auth-service

RUN mvn -q -f shared-lib/pom.xml install -DskipTests
RUN mvn -q -f auth-service/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/auth-service/target/*.jar app.jar
ENTRYPOINT ["java","-jar","/app/app.jar"]
