FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
ARG SERVICE_MODULE=catalog-service
COPY . .
RUN mvn -B -pl ${SERVICE_MODULE} -am package -DskipTests
FROM eclipse-temurin:21-jre
ARG SERVICE_MODULE=catalog-service
COPY --from=build /workspace/${SERVICE_MODULE}/target/${SERVICE_MODULE}-*.jar /app.jar
ENTRYPOINT ["java","-jar","/app.jar"]
