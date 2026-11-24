# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21 AS maven-bin

FROM ghcr.io/graalvm/jdk-community:21 AS builder
WORKDIR /workspace

COPY --from=maven-bin /usr/share/maven /usr/share/maven
ENV MAVEN_HOME=/usr/share/maven
ENV PATH="${MAVEN_HOME}/bin:${PATH}"

COPY pom.xml .
COPY backend backend
ARG SERVICE_NAME=need-management-service
RUN mvn -B clean package -pl backend/${SERVICE_NAME} -am -DskipTests

FROM ghcr.io/graalvm/jdk-community:21 AS runner
WORKDIR /app
RUN groupadd -r appgroup && useradd -r -g appgroup appuser
ARG SERVICE_NAME=need-management-service
COPY --from=builder /workspace/backend/${SERVICE_NAME}/target/*.jar app.jar
USER appuser:appgroup
EXPOSE 8183
ENV JAVA_OPTS="-Xms128m -Xmx384m -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
