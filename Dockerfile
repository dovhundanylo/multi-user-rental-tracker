FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /build

COPY pom.xml schema.sql ./

COPY src ./src

RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre

RUN apt-get update && \
    apt-get install -y --no-install-recommends sqlite3 && \
    rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY --from=builder /build/target/multi-user-rental-tracker-1.0-SNAPSHOT.jar app.jar

COPY schema.sql sample-data.sql ./

RUN mkdir -p /app/data

ENV DB_PATH=/app/data/app.db \
    LOG_PATH=/app/data/app.log

VOLUME ["/app/data"]

ENTRYPOINT ["sh", "-c", "if [ ! -f \"$DB_PATH\" ]; then mkdir -p \"$(dirname \"$DB_PATH\")\" && sqlite3 \"$DB_PATH\" < /app/schema.sql && sqlite3 \"$DB_PATH\" < /app/sample-data.sql; fi && exec java -jar /app/app.jar"]