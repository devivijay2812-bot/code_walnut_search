FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src src
RUN mvn -B clean package -DskipTests
FROM eclipse-temurin:21-jre
COPY --from=build /src/target/catalog-search-*.jar /app.jar
ENTRYPOINT ["java","-jar","/app.jar"]
