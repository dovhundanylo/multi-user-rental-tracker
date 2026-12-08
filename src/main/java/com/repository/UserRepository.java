package com.repository;

import com.domain.User;
import com.exceptions.*;
import com.infrastructure.Database;

import java.util.ArrayList;
import java.sql.SQLException;

public class UserRepository {
    private String dbUrl;
    
    public UserRepository() {
        this.dbUrl = Database.DEFAULT_URL;
    }

    public UserRepository(String dbUrl) {
        this.dbUrl = dbUrl;
    }

    public void createUser(String username, String password) {
        var sql = "INSERT INTO users(username, password) VALUES(?,?)";
        try(var conn = Database.connect(dbUrl);
            var pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            pstmt.executeUpdate();
        } catch(SQLException e) {
            throw handleDatabaseError(e);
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
                    throw new MappingException(e);
                }
            }
            return users;
        } catch(SQLException e) {
            throw handleDatabaseError(e);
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
                        throw new MappingException(e);
                    }
                }
                throw new NotFoundException("User with id " + id + " was not found");
            }
        } catch(SQLException e) {
            throw handleDatabaseError(e);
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
                    throw new MappingException(e);
                }
            }
            throw new NotFoundException("User with username " + username + " was not found");
        }
    } catch(SQLException e) {
        throw handleDatabaseError(e);
        }
    }

    public RuntimeException handleDatabaseError(SQLException e) {
        String msg = e.getMessage().toLowerCase();
        if(msg.contains("does not exist") || msg.contains("cannot open") || msg.contains("unable to open")) {
            return new DatabaseOpenException(e);
        } else if(msg.contains("unique")) {
            return new UniqueException(e);
        } else if(msg.contains("null")) {
            return new NotNullException(e);
        } else if(msg.contains("foreign key")) {
            return new ForeignKeyException(e);
        } else if(msg.contains("check")) {
            return new CheckException(e);
        } else {
            return new RuntimeException("Unexpected error: " + e.getMessage(), e);
        }
    }
}
