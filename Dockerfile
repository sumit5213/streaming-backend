# Use an official Maven image to build the app
FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /app
COPY . .
# Build the app, skipping tests to save time
RUN mvn clean package -DskipTests

# Use a lightweight Java image to run the app
FROM eclipse-temurin:17-jdk-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# Expose port 8080 (Render uses this by default)
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]