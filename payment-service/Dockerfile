# ============================================
# Multi-stage Dockerfile for Payment Service
# ============================================

# Stage 1: Build
FROM maven:3.8.4-openjdk-17 as builder

# Set working directory
WORKDIR /build

# Copy pom.xml
COPY pom.xml .

# Download dependencies
RUN mvn dependency:go-offline

# Copy source code
COPY src ./src

# Build application
RUN mvn clean package -DskipTests

# Stage 2: Runtime
FROM openjdk:17-jdk-slim

# Install curl for health check
RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*

# Set working directory
WORKDIR /app

# Copy JAR from builder
COPY --from=builder /build/target/payment-service-1.0.0.jar app.jar

# Create logs directory
RUN mkdir -p logs

# Expose port
EXPOSE 8084

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=40s --retries=3 \
    CMD curl -f http://localhost:8084/api/payments/health || exit 1

# Run application
ENTRYPOINT ["java", "-jar", "app.jar"]
