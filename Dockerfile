# ---- Stage 1: build the jar with Maven + JDK 17 ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline          # cache dependencies in their own layer
COPY src ./src
RUN mvn -B package -DskipTests            # tests already ran in the CI "build" stage

# ---- Stage 2: run it on a small JRE 17 image ----
FROM eclipse-temurin:17-jre
WORKDIR /app
# Run as a normal user, not root (SonarQube and Trivy both flag root containers)
RUN groupadd --system app && useradd --system --gid app --no-create-home app
COPY --from=build --chown=app:app /app/target/goals-funds-api-*.jar app.jar
USER app
EXPOSE 8080
# Use at most 75% of the container's memory limit for the heap
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "-jar", "app.jar"]
