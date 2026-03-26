# Stage 1: Build
FROM maven:3.9.4-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Runtime
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/smart-task-manager-1.0-SNAPSHOT.jar app.jar

# Create directory for data persistence
RUN mkdir -p /app/data
ENV APP_DATA_FILE=/app/data/tasks.json

# Entry point
ENTRYPOINT ["java", "-jar", "app.jar", "--headless"]
