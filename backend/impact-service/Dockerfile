FROM openjdk:17-jdk-slim

WORKDIR /app

# Copy the JAR file
COPY backend/impact-service/target/impact-service-0.1.0-SNAPSHOT.jar app.jar

# Expose port
EXPOSE 8189

# Health check
HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
  CMD curl -f http://localhost:8189/api/v1/health || exit 1

# Run the application
ENTRYPOINT ["java", "-Xmx512m", "-Xms256m", "-jar", "app.jar"]
