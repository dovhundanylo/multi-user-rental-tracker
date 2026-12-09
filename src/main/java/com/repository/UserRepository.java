package com.repository;

import com.domain.User;
import com.exceptions.*;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

import com.infrastructure.*;
import java.sql.SQLException;

public class UserRepository {
    private String dbUrl;
    private Logger logger;
    
    public UserRepository() {
        this.dbUrl = Database.DEFAULT_URL;
        this.logger = new Logger();
    }

    public UserRepository(String dbUrl) {
        this.dbUrl = dbUrl;
        this.logger = new Logger();
    }

    public UserRepository(String dbUrl, Logger logger) {
        this.dbUrl = dbUrl;
        this.logger = logger;
    }

    public void createUser(String username, String password) {
        var sql = "INSERT INTO users(username, password) VALUES(?,?)";
        try(var conn = Database.connect(dbUrl);
            var pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            pstmt.executeUpdate();
        } catch(SQLException e) {
            throw handleDatabaseError(e, "user.create");
        }
    }

    public ArrayList<User> readUsers() {
        ArrayList<User> users = new ArrayList<User>();
        var sql = "SELECT * FROM users";
        try(var conn = Database.connect(dbUrl);
            var stmt = conn.createStatement();
            var rs = stmt.executeQuery(sql)) {
            while(rs.next()) {
                try {
                    User tempUser = new User(rs.getInt("id"), rs.getString("username"), rs.getString("password"), rs.getString("created_at"));
                    users.add(tempUser);
                } catch(Exception e) {
                    Map<String, Object> f = new LinkedHashMap<>();
                    f.put("op", "user.read");
                    f.put("error", e.getClass().getSimpleName());
                    logger.error("db.query", f);
                    throw new MappingException(e);
                }
            }
            return users;
        } catch(SQLException e) {
            throw handleDatabaseError(e, "user.read");
        }
    }
    public User getUserById(Integer id) {
        var sql = "SELECT * FROM users WHERE id = ?";
        try(var conn = Database.connect(dbUrl);
            var pstmt = conn.prepareStatement(sql)) {
            pstmt.setObject(1, id);
            try(var rs = pstmt.executeQuery()) {
                if(rs.next()) {
                    try {
                        User user = new User(rs.getInt("id"), rs.getString("username"), rs.getString("password"), rs.getString("created_at"));
                        return user;
                    } catch(Exception e) {
                        Map<String, Object> f = new LinkedHashMap<>();
                        f.put("op", "user.getById");
                        f.put("error", e.getClass().getSimpleName());
                        logger.error("db.query", f);
                        throw new MappingException(e);
                    }
                }
                Map<String, Object> f = new LinkedHashMap<>();
                f.put("op", "user.getById");
                f.put("error", "not_found");
                logger.warn("db.query", f);
                throw new NotFoundException("User with id " + id + " was not found");
            }
        } catch(SQLException e) {
            throw handleDatabaseError(e, "user.getById");
        }
    }

    public User getUserByUsername(String username) {
    var sql = "SELECT * FROM users WHERE username = ?";
    try(var conn = Database.connect(dbUrl);
        var pstmt = conn.prepareStatement(sql)) {
        pstmt.setString(1, username);
        try(var rs = pstmt.executeQuery()) {
            if(rs.next()) {
                try {
                    User user = new User(rs.getInt("id"), rs.getString("username"), rs.getString("password"), rs.getString("created_at"));
                    return user;
                } catch(Exception e) {
                    Map<String, Object> f = new LinkedHashMap<>();
                    f.put("op", "user.getByUsername");
                    f.put("error", e.getClass().getSimpleName());
                    logger.error("db.query", f);
                    throw new MappingException(e);
                }
            }
            Map<String, Object> f = new LinkedHashMap<>();
            f.put("op", "user.getByUsername");
            f.put("error", "not_found");
            logger.warn("db.query", f);
            throw new NotFoundException("User with username " + username + " was not found");
        }
    } catch(SQLException e) {
        throw handleDatabaseError(e, "user.getByUsername");
        }
    }

    public RuntimeException handleDatabaseError(SQLException e, String op) {
        String msg = e.getMessage().toLowerCase();
        RuntimeException ex;
        if(msg.contains("does not exist") || msg.contains("cannot open") || msg.contains("unable to open")) {
            ex = new DatabaseOpenException(e);
        } else if(msg.contains("unique")) {
            ex = new UniqueException(e);
        } else if(msg.contains("null")) {
            ex = new NotNullException(e);
        } else if(msg.contains("foreign key")) {
            ex = new ForeignKeyException(e);
        } else if(msg.contains("check")) {
            ex = new CheckException(e);
        } else {
            ex = new RuntimeException("Unexpected error: " + e.getMessage(), e);
        }
        Map<String, Object> f = new LinkedHashMap<>();
        f.put("op", op);
        f.put("error", ex.getClass().getSimpleName());
        logger.error("db.query", f);
        return ex;
    }
}
