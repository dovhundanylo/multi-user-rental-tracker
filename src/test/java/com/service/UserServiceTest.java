package com.service;

import com.domain.User;
import com.support.DbTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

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

}
