package com.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.domain.User;
import com.exceptions.DatabaseOpenException;
import com.exceptions.MappingException;
import com.exceptions.NotFoundException;
import com.support.DbTestBase;

import org.junit.jupiter.api.Test;

public class UserRepositoryUsernameTest extends DbTestBase {

    @Test
    void findsTheRightUserByUsername() {
        userRepo.createUser("liisa", "password");
        userRepo.createUser("meelis", "password");
        User user = userRepo.getUserByUsername("meelis");
        assertEquals(2, user.getId());
        assertEquals("meelis", user.getUsername());
    }

    @Test
    void unknownUsernameIsNotFound() {
        userRepo.createUser("liisa", "password");
        var e = assertThrows(NotFoundException.class, () -> userRepo.getUserByUsername("nobody"));
        assertEquals("User with username nobody was not found", e.getMessage());
    }

    @Test
    void badDatabaseIsReported() {
        var badRepo = new UserRepository("jdbc:sqlite:/Z:/fake_directory/app.db");
        assertThrows(DatabaseOpenException.class, () -> badRepo.getUserByUsername("liisa"));
    }

    @Test
    void rowThatCannotBeMappedIsReported() {
        execute("DROP TABLE users;",
                "CREATE TABLE users (id INTEGER, username TEXT);",
                "INSERT INTO users (id, username) VALUES (1, 'liisa');");
        assertThrows(MappingException.class, () -> userRepo.getUserByUsername("liisa"));
    }
}