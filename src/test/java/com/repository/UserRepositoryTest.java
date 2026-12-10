package com.repository;

import com.domain.User;
import com.exceptions.CheckException;
import com.exceptions.DatabaseOpenException;
import com.exceptions.ForeignKeyException;
import com.exceptions.MappingException;
import com.exceptions.NotFoundException;
import com.exceptions.NotNullException;
import com.exceptions.UniqueException;
import com.infrastructure.Database;
import com.infrastructure.Logger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

public class UserRepositoryTest {
    @TempDir
    File tempDb;
    @TempDir
    File tempLg;

    UserRepository repo;
    private String dbUrl;

    @BeforeEach
    void initDb() throws Exception {
        File testDb = new File(tempDb, "test.db");
        dbUrl = "jdbc:sqlite:" + testDb.getAbsolutePath();
        Database.initSchema(dbUrl);
        repo = new UserRepository(dbUrl);
    }

    @Test 
    void testDefaultConstructor() {
        UserRepository defRepo = new UserRepository();
        assertNotNull(defRepo);
    }

    @Test
    void testSecondConstructor() {
        UserRepository defRepo = new UserRepository("test.db", new Logger());
        assertNotNull(defRepo);
    }

    @Test
    void testLogException() throws IOException {
        File testLg = new File(tempLg, "test.log");
        String lgUrl = testLg.getAbsolutePath();
        Logger loggerTest = new Logger(lgUrl);
        repo = new UserRepository(dbUrl, loggerTest);
        assertThrows(NotFoundException.class, () -> repo.getUserById(0));
        List<String> lines = Files.readAllLines(Path.of(lgUrl));
        assertTrue(lines.get(lines.size() - 1).contains("WARN"));
        assertTrue(lines.get(lines.size() - 1).contains("db.query"));
        assertTrue(lines.get(lines.size() - 1).contains("op=user.getById"));
        assertTrue(lines.get(lines.size() - 1).contains("error=not_found"));
    }

    @Test 
    void testCreateUser() {
        String username = "test_user";
        String password = "password";
        repo.createUser(username, password);
        List<User> users = repo.readUsers();
        assertEquals(1, users.size());
        assertEquals(1, users.get(0).getId());
        assertEquals(username, users.get(0).getUsername());
        assertNotNull(users.get(0).getPassword());
        assertNotNull(users.get(0).getCreated_at());
    }

    @Test 
    void testGetUserById() {
        String username1 = "test_user1";
        String username2 = "test_user2";
        String password = "password";
        repo.createUser(username1, password);
        repo.createUser(username2, password);
        assertEquals(username1, repo.getUserById(1).getUsername());
        assertEquals(username2, repo.getUserById(2).getUsername());
        Integer wrongId = 3;
        Throwable exception = assertThrows(NotFoundException.class, () -> repo.getUserById(wrongId));
        assertEquals("User with id " + wrongId + " was not found", exception.getMessage());
    }

    @Test 
    void testDuplicateUsername() {
        String username = "test_user";
        String password = "password";
        repo.createUser(username, password);
        Throwable exception = assertThrows(UniqueException.class, () -> repo.createUser(username, password));
        assertEquals("A write breaks a UNIQUE rule", exception.getMessage());
    }

    @Test 
    void testNotNullUsername() {
        Throwable exception = assertThrows(NotNullException.class, () -> repo.createUser(null, null));
        assertEquals("A write breaks a NOT NULL rule", exception.getMessage());
    }

    @Test 
    void testBadDatabase() {
        String badUrl = "jdbc:sqlite:/Z:/fake_directory/app.db";
        UserRepository badRepo = new UserRepository(badUrl);
        Throwable exception = assertThrows(DatabaseOpenException.class, () -> badRepo.readUsers());
        assertEquals("Database can't be opened", exception.getMessage());
        Throwable exception_getUserById = assertThrows(DatabaseOpenException.class, () -> badRepo.getUserById(1));
        assertEquals("Database can't be opened", exception_getUserById.getMessage());
    }

    @Test 
    void testMappingException() throws Exception {
        try(var conn = DriverManager.getConnection(dbUrl);
            var stmt = conn.createStatement()) {
            stmt.execute("DROP TABLE users;");
            stmt.execute("CREATE TABLE users (id INTEGER);");
            stmt.execute("INSERT INTO users (id) VALUES (1);");
        }
        Throwable exception = assertThrows(MappingException.class, () -> repo.readUsers());
        assertEquals("Row can't be mapped to object", exception.getMessage());
        Throwable exception_getUserById = assertThrows(MappingException.class, () -> repo.getUserById(1));
        assertEquals("Row can't be mapped to object", exception_getUserById.getMessage());
    }

    @Test 
    void testDatabaseExceptions() {
        RuntimeException exception = repo.handleDatabaseError(new SQLException("cannot open"), null);
        assertTrue(exception instanceof DatabaseOpenException);
        exception = repo.handleDatabaseError(new SQLException("unable to open"), null);
        assertTrue(exception instanceof DatabaseOpenException);
        RuntimeException exceptionForeignKey = repo.handleDatabaseError(new SQLException("foreign key"), null);
        assertTrue(exceptionForeignKey instanceof ForeignKeyException);
        RuntimeException exceptionCheck = repo.handleDatabaseError(new SQLException("check"), null);
        assertTrue(exceptionCheck instanceof CheckException);
        RuntimeException exceptionElse = repo.handleDatabaseError(new SQLException("unexpected"), null);
        assertTrue(exceptionElse instanceof RuntimeException);
        assertEquals("Unexpected error: unexpected", exceptionElse.getMessage());
    }
}
