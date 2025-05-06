# Stage 1: Build stage
FROM gradle:8.14.0-jdk17-corretto AS build

# make the 'app' folder the current working directory
WORKDIR /app

# Copy files from Gradle build
COPY build.gradle settings.gradle ./
COPY src ./src

# Build app (creating JAR)
RUN gradle clean build -x test

# Stage 2: Runtime stage
FROM amazoncorretto:17

# make the 'app' folder the current working directory
WORKDIR /app

# copy JAR
COPY --from=build /app/build/libs/*.jar app.jar

# Export app (default port Spring Boot is 8080)
EXPOSE 8080

# Start Spring Boot app
CMD ["java", "-Duser.timezone=Europe/Prague", "-Dspring.profiles.active=prod", "-jar", "app.jar"]
