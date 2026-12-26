package com.service;

import java.util.Map;

import com.domain.User;
import com.exceptions.BusinessRuleException;
import com.exceptions.NotFoundException;
import com.exceptions.UniqueException;
import com.infrastructure.Logger;
import com.infrastructure.PasswordHasher;
import com.repository.UserRepository;

public class UserService {
    private final UserRepository users;
    private final Logger logger;

    public User getById(int id) {
        return users.getUserById(id);
    }

    public UserService(UserRepository users, Logger logger) {
        this.users = users;
        this.logger = logger;
    }

    public User register(String username, String password) {
        String name;

        try {
            name = Validation.requireText(username, "Username");
            Validation.requirePassword(password);

        } catch (BusinessRuleException e) {
            logger.warn("validation.failed", Map.of("entity", "User", "op", "register", "reason", e.getMessage()));

            throw e;
        }

        String hash = PasswordHasher.hash(password);

        try {
            users.createUser(name, hash);

        } catch (UniqueException e) {
            logger.warn("register.failed", Map.of("reason", "duplicate_username"));

            throw new BusinessRuleException("Username already exists");
        }

        User user = users.getUserByUsername(name);
        logger.info("register.success", Map.of("user_id", user.getId()));
        return user;
    }

    public User login(String username, String password) {

        String name;

        try {
            name = Validation.requireText(username, "Username");
            Validation.requirePassword(password);
        } catch (BusinessRuleException e) {
            logger.warn("validation.failed", Map.of("entity", "User", "op", "login", "reason", e.getMessage()));

            throw e;
        }

        User user;

        try {
            user = users.getUserByUsername(name);

        } catch (NotFoundException e) {
            logger.warn("login.failed", Map.of("reason", "user_not_found"));

            throw new BusinessRuleException("Invalid username or password");
        }

        String hash = user.getPassword();
        boolean correct = PasswordHasher.verify(password, hash);

        if (correct) {
            logger.info("login.success", Map.of("user_id", user.getId()));
            return user;
        }

        logger.warn("login.failed", Map.of("reason", "incorrect_password", "user_id", user.getId()));
        throw new BusinessRuleException("Invalid username or password");

    }

}