package com.support;

import com.infrastructure.Database;
import com.repository.ItemRepository;
import com.repository.RentalRepository;
import com.repository.UserRepository;
import com.infrastructure.Logger;
import java.io.File;
import java.sql.DriverManager;
import java.sql.SQLException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

public abstract class DbTestBase {
    @TempDir
    protected File tempDir;

    protected String dbUrl;
    protected UserRepository userRepo;
    protected ItemRepository itemRepo;
    protected RentalRepository rentalRepo;
    protected Logger logger;

    @BeforeEach
    protected void setUpDatabase() {
        dbUrl = "jdbc:sqlite:" + new File(tempDir, "test.db").getAbsolutePath();
        Database.initSchema(dbUrl);
        logger = new Logger(new File(tempDir, "test.log").getAbsolutePath());
        userRepo = new UserRepository(dbUrl, logger);
        itemRepo = new ItemRepository(dbUrl, logger);
        rentalRepo = new RentalRepository(dbUrl, logger);

    }

    protected Object scalar(String sql, Object... params) {
        try (var conn = DriverManager.getConnection(dbUrl);
                var ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (var rs = ps.executeQuery()) {
                return rs.next() ? rs.getObject(1) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    protected int count(String sql, Object... params) {
        return ((Number) scalar(sql, params)).intValue();
    }

    protected String text(String sql, Object... params) {
        Object value = scalar(sql, params);
        return value == null ? null : value.toString();
    }

    protected void execute(String... statements) {
        try (var conn = DriverManager.getConnection(dbUrl);
                var stmt = conn.createStatement()) {
            for (String sql : statements) {
                stmt.execute(sql);
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    protected int createOwner() {
        userRepo.createUser("liisa", "password");
        return userRepo.getUserByUsername("liisa").getId();
    }
}