package com.service;

import com.domain.User;
import com.exceptions.BusinessRuleException;
import com.exceptions.NotFoundException;
import com.repository.UserRepository;
import com.password4j.Password;
import java.util.List;
import java.util.function.Supplier;

public class UserService {
    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    public User register(String username, String password) {
        String name = Validation.requireText(username, "Username");

        if (password == null || password.isBlank()) {
            throw new BusinessRuleException("Password must not be empty");
        }

        String hash = Password.hash(password)
                .withBcrypt()
                .getResult();

        users.createUser(name, hash);
        return users.getUserByUsername(name);
    }
}