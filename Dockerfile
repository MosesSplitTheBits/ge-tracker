# Stage 1: build (has the JDK, compiles the jar)
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN ./mvnw dependency:go-offline
COPY src src
RUN ./mvnw package -DskipTests

# Stage 2: run (only a JRE + the jar)
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build app/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]



