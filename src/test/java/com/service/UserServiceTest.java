package com.service;

import com.domain.User;
import com.exceptions.BusinessRuleException;
import com.infrastructure.PasswordHasher;
import com.support.DbTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class UserServiceTest extends DbTestBase {
    UserService userService;

    @BeforeEach
    void wireServices() {
        userService = new UserService(userRepo, logger);
    }

    @Test
    void shouldRegisterUser() {
        User user = userService.register("Alex", "Password123");
        assertEquals("Alex", user.getUsername());
    }

    @Test
    void registrationStoresHashedPassword() {

        String password = "Test123";
        User user = userService.register("Vlad", password);

        int id = user.getId();
        String hash = text("SELECT password FROM users WHERE id = ?", id);

        boolean correct = PasswordHasher.verify(password, hash);
        assertTrue(correct);
        assertNotEquals(password, hash);
    }

    @Test
    void samePasswordsProduceDifferentHashes() {

        String password = "Test123";
        User user1 = userService.register("Vlad", password);
        User user2 = userService.register("Maks", password);

        int id1 = user1.getId();
        String hash1 = text("SELECT password FROM users WHERE id = ?", id1);
        int id2 = user2.getId();
        String hash2 = text("SELECT password FROM users WHERE id = ?", id2);

        assertNotEquals(hash1, hash2);
        assertTrue(PasswordHasher.verify(password, hash1));
        assertTrue(PasswordHasher.verify(password, hash2));
    }

    @Test
    void loginRejectsIncorrectPassword() {

        String password = "Test123";
        userService.register("Vlad", password);

        assertThrows(BusinessRuleException.class,
                () -> userService.login("Vlad", "Ne test123"));

    }

    @Test
    void loginRejectsUnknownUsername() {

        String password = "Test123";
        userService.register("Vlad", password);

        assertThrows(BusinessRuleException.class,
                () -> userService.login("Maks", password));
    }

    @Test
    void registrationRejectsDuplicateUsername() {

        userService.register("Vlad", "Test123");

        assertThrows(BusinessRuleException.class,
                () -> userService.register("Vlad", "TEst 123"));
        assertEquals(1, count("SELECT COUNT(*) FROM users"));
    }

    @Test
    void registrationRejectsInvalidPassword() {

        assertThrows(BusinessRuleException.class,
                () -> userService.register("Vlad", ""));

        assertThrows(BusinessRuleException.class,
                () -> userService.register("Vlad", "   "));

        assertThrows(BusinessRuleException.class,
                () -> userService.register("Vlad", null));

        assertEquals(0, count("SELECT COUNT(*) FROM users"));
    }

    @Test
    void registrationRejectsPasswordLongerThan72Bytes() {

        String password = "a".repeat(73);

        assertThrows(BusinessRuleException.class,
                () -> userService.register("Vlad", password));

        assertEquals(0, count("SELECT COUNT(*) FROM users"));
    }

    @Test
    void loginRejectsInvalidCredentials() {

        userService.register("Vlad", "Test123");

        assertThrows(BusinessRuleException.class,
                () -> userService.login("Vlad", ""));

        assertThrows(BusinessRuleException.class,
                () -> userService.login("", "Test123"));
    }

    @Test
    void registrationIsLogged() throws IOException {

        String password = "Test123";
        User user = userService.register("Vlad", password);

        File file = new File(tempDir, "test.log");
        Path path = file.toPath();
        String logs = Files.readString(path);

        assertTrue(logs.contains("register.success"));
        assertFalse(logs.contains(password));
        assertFalse(logs.contains(user.getPassword()));
    }

    @Test
    void failedLoginIsLogged() throws IOException {

        String password = "Test123";
        String wrongPassword = "Wrong123";

        User user = userService.register("Vlad", password);

        assertThrows(BusinessRuleException.class,
                () -> userService.login("Vlad", wrongPassword));

        File file = new File(tempDir, "test.log");
        Path path = file.toPath();
        String logs = Files.readString(path);

        assertTrue(logs.contains("WARN  | login.failed"));
        assertTrue(logs.contains("reason=incorrect_password"));

        assertFalse(logs.contains(password));
        assertFalse(logs.contains(wrongPassword));
        assertFalse(logs.contains(user.getPassword()));
    }

    @Test
    void shouldLoginWithCorrectCredentials() {
        User registered = userService.register("Vlad", "Test123");

        User loggedIn = userService.login("Vlad", "Test123");

        assertEquals(registered.getId(), loggedIn.getId());
        assertEquals(registered.getUsername(), loggedIn.getUsername());
    }
}
