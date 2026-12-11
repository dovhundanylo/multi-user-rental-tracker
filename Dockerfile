FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /build

COPY pom.xml schema.sql ./

COPY src ./src

RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=builder /build/target/multi-user-rental-tracker-1.0-SNAPSHOT.jar app.jar

COPY schema.sql ./

RUN mkdir -p /app/data

ENV DB_PATH=/app/data/app.db \
    LOG_PATH=/app/data/app.log

VOLUME ["/app/data"]

ENTRYPOINT ["java", "-jar", "app.jar"]