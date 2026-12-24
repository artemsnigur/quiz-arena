# Stage 1: build the executable JAR with the Maven Wrapper
FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN ./mvnw -q dependency:go-offline
COPY src src
RUN ./mvnw -q -DskipTests package

# Stage 2: run the JAR on a smaller image (Java runtime only)
FROM eclipse-temurin:17-jre
WORKDIR /data
COPY --from=build /src/target/quiz-arena-backend-0.0.1-SNAPSHOT.jar /app/app.jar
EXPOSE 8080
# quiz_arena.db, uploads/ and keys/ are created in /data (the working directory)
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
