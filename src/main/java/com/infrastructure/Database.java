package com.infrastructure;

import com.exceptions.DatabaseOpenException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Arrays;

import org.sqlite.SQLiteConfig;

public final class Database {
    public static final String DEFAULT_URL = "jdbc:sqlite:app.db";
    public static final Path SCHEMA_PATH = Path.of("schema.sql");

    private Database() {
    }

    public static Connection connect(String dbUrl) throws SQLException {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        return DriverManager.getConnection(dbUrl, config.toProperties());
    }

    public static void initSchema(String dbUrl) {
        initSchema(dbUrl, SCHEMA_PATH);
    }

    public static void initSchema(String dbUrl, Path schemaFile) {
        try (var conn = connect(dbUrl);
             var stmt = conn.createStatement()) {
            var statements = Arrays.stream(Files.readString(schemaFile).split(";"))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .toList();
            for (String sql : statements) {
                stmt.execute(sql);
            }
        } catch (SQLException | IOException e) {
            throw new DatabaseOpenException(e);
        }
    }
}