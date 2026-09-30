# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-17 AS builder
WORKDIR /workspace
COPY pom.xml .
COPY backend backend
ARG SERVICE_NAME=need-management-service
RUN mvn -B clean package -pl backend/${SERVICE_NAME} -am -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
ARG SERVICE_NAME=need-management-service
COPY --from=builder /workspace/backend/${SERVICE_NAME}/target/*.jar app.jar
USER appuser:appgroup
EXPOSE 8183
ENV JAVA_OPTS="-Xms128m -Xmx384m -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
