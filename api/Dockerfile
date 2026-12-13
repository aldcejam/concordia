FROM maven:3.9.16-eclipse-temurin-25-alpine AS builder
WORKDIR /app

COPY pom.xml .
COPY chronos-framework/pom.xml chronos-framework/pom.xml
COPY app-concordia/pom.xml app-concordia/pom.xml
COPY app-devflow/pom.xml app-devflow/pom.xml
COPY app-thesisflow/pom.xml app-thesisflow/pom.xml
COPY api-runtime/pom.xml api-runtime/pom.xml
RUN mvn dependency:go-offline -B

COPY chronos-framework/src chronos-framework/src
COPY app-concordia/src app-concordia/src
COPY app-devflow/src app-devflow/src
COPY app-thesisflow/src app-thesisflow/src
COPY api-runtime/src api-runtime/src
RUN mvn package -DskipTests -B

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

COPY --from=builder /app/api-runtime/target/api-runtime-*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
