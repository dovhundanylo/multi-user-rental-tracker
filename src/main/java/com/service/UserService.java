package com.service;

import com.domain.User;
import com.exceptions.NotFoundException;
import com.repository.UserRepository;

import java.util.List;
import java.util.function.Supplier;

public class UserService {
    private final UserRepository users;

    public UserService(UserRepository users) {
        this.users = users;
    }

    public User getOrCreateAccount(Supplier<String> usernamePrompt) {
        List<User> existing = users.readUsers();
        if (!existing.isEmpty()) {
            return existing.get(0);
        }
        String username = Validation.requireText(usernamePrompt.get(), "Username");
        users.createUser(username, "");
        return users.getUserByUsername(username);
    }

    public User findOrCreateByUsername(String username) {
        String name = Validation.requireText(username, "Renter name");
        try {
            return users.getUserByUsername(name);
        } catch (NotFoundException e) {
            users.createUser(name, "");
            return users.getUserByUsername(name);
        }
    }

    public User getById(int id) {
        return users.getUserById(id);
    }

    public User register(String username, String password) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public User login(String username, String password) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}