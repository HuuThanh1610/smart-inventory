FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -q -B -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S fastkho && adduser -S fastkho -G fastkho \
    && apk add --no-cache wget
COPY --from=build /app/target/smart-inventory-0.1.0-SNAPSHOT.jar /app/app.jar
RUN chown fastkho:fastkho /app/app.jar
USER fastkho
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
