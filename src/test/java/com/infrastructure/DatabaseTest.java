package com.infrastructure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.exceptions.DatabaseOpenException;
import com.support.DbTestBase;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;

public class DatabaseTest extends DbTestBase {

    @Test
    void connectSwitchesForeignKeysOn() throws Exception {
        try (var conn = Database.connect(dbUrl);
             var stmt = conn.createStatement();
             var rs = stmt.executeQuery("PRAGMA foreign_keys")) {
            rs.next();
            assertEquals(1, rs.getInt(1));
        }
    }

    @Test
    void initSchemaCreatesAllThreeTables() {
        int tables = count("SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' "
                + "AND name IN ('users', 'listed_items', 'rentals')");
        assertEquals(3, tables);
    }

    @Test
    void initSchemaKeepsExistingData() {
        userRepo.createUser("liisa", "password");
        Database.initSchema(dbUrl);
        assertEquals(1, count("SELECT COUNT(*) FROM users"));
    }

    @Test
    void initSchemaSkipsBlankChunksInTheSchemaFile() throws Exception {
        Path schema = tempDir.toPath().resolve("custom.sql");
        Files.writeString(schema, "CREATE TABLE IF NOT EXISTS extra (x INTEGER);\n\n");
        Database.initSchema(dbUrl, schema);
        assertEquals(1, count("SELECT COUNT(*) FROM sqlite_master WHERE name = 'extra'"));
    }

    @Test
    void initSchemaThrowsWhenTheDatabaseCannotBeOpened() {
        var e = assertThrows(DatabaseOpenException.class,
                () -> Database.initSchema("jdbc:sqlite:/Z:/fake_directory/app.db"));
        assertEquals("Database can't be opened", e.getMessage());
    }

    @Test
    void initSchemaThrowsWhenTheSchemaFileIsMissing() {
        Path missing = tempDir.toPath().resolve("missing.sql");
        assertThrows(DatabaseOpenException.class, () -> Database.initSchema(dbUrl, missing));
    }
}