# ==========================================
# Stage 1: Build the Application
# ==========================================
FROM eclipse-temurin:17-jdk-jammy AS builder
WORKDIR /app

# Copy Maven wrapper and POM file for layer caching
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

# Normalize line endings (in case committed on Windows) and make wrapper executable
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

# Pre-fetch project dependencies
RUN ./mvnw dependency:go-offline -B

# Copy project source code and build executable JAR
COPY src ./src
RUN ./mvnw clean package -DskipTests

# ==========================================
# Stage 2: Minimal Production Runtime
# ==========================================
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

# Run as non-privileged user for security
RUN groupadd -r spring && useradd -r -g spring spring
USER spring:spring

# Copy built JAR from builder stage
COPY --from=builder /app/target/*.jar app.jar

# Render injects PORT environment variable dynamically (defaults to 8080)
ENV PORT=8080
EXPOSE 8080

# Configure JVM memory limits for Render Free Tier (512MB RAM limit)
ENTRYPOINT ["sh", "-c", "java -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Dserver.port=${PORT} -jar app.jar"]
