# Multi-User Rental Tracker

A CLI rental tracker for shared spaces (tool libraries, maker spaces, supply rooms) built with Java 21, Maven, and SQLite.

## Features

- **Accounts & auth**: Register and log in with unique usernames; passwords are hashed with bcrypt via Password4j and never stored or logged in plaintext.
- **Listing & renting**: List your own items, browse other users' available listings (paginated, 5 per page), and rent them under your logged-in account.
- **Ownership rules**: Only the owner can delist, relist, or confirm returns for an item; users cannot rent their own items.
- **Validation & safe errors**: Input is validated at the service layer before hitting SQLite. Users see short readable messages; internal details go to the log.
- **Structured logging**: Events and errors are written in a shared format: `TIMESTAMP | LEVEL | event | key=value ...` (passwords are excluded).
- **Docker support**: Runs anywhere with persistent SQLite database and log storage via a mounted volume.

## Run with Docker

Build the image:

```bash
docker build -t rental-tracker .
```

Run interactively with a named volume so data survives restarts:

```bash
docker run -it --rm -v rental-data:/app/data rental-tracker
```

Environment variables (defaults inside the container):
- `DB_PATH` — `/app/data/app.db`
- `LOG_PATH` — `/app/data/app.log`

## Run Locally

Requirements: Java 21, Maven 3.9+.
```bash
mvn clean package
java -jar target/multi-user-rental-tracker-1.0-SNAPSHOT.jar
```

You can also pass a custom database path as the first argument, or configure `DB_PATH` and `LOG_PATH` environment variables.

The schema is initialized automatically on startup from `schema.sql`.

## Tests & Coverage

```bash
mvn test
```

Running tests also generates the JaCoCo coverage report at `target/site/jacoco/index.html`.

## Project Structure

- `src/main/java/com/Main.java` — entry point and wiring

- `src/main/java/com/transport/` — interactive CLI menus

- `src/main/java/com/service/` — business rules, ownership checks, validation

- `src/main/java/com/repository/` — SQLite persistence and error mapping

- `src/main/java/com/domain/` — `User`, `Item`, `Rental` models

- `src/main/java/com/infrastructure/` — `Database`, `Logger`, `PasswordHasher`

- `src/main/java/com/exceptions/` — domain and database exceptions

- `schema.sql` — database schema

- `ERD_DB.jpg` — entity-relationship diagram

- `Dockerfile` — container build and runtime configuration