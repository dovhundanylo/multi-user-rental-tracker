package com.repository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.domain.Rental;
import com.exceptions.CheckException;
import com.exceptions.DatabaseOpenException;
import com.exceptions.ForeignKeyException;
import com.exceptions.MappingException;
import com.exceptions.NotFoundException;
import com.exceptions.NotNullException;
import com.exceptions.UniqueException;
import com.infrastructure.Database;
import com.infrastructure.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;

public class RentalRepositoryTest {
    @TempDir
    File tempDb;
    @TempDir
    File tempLg;

    ItemRepository itemRepo;
    UserRepository userRepo;
    RentalRepository rentalRepo;
    private String dbUrl;

    @BeforeEach
    void initDb(){
        File testDb = new File(tempDb, "test.db");
        dbUrl = "jdbc:sqlite:" + testDb.getAbsolutePath();
        Database.initSchema(dbUrl);
        itemRepo = new ItemRepository(dbUrl);
        userRepo = new UserRepository(dbUrl);
        rentalRepo = new RentalRepository(dbUrl);
    }

    @Test 
    void testDefaultConstructor() {
        RentalRepository defRepo = new RentalRepository();
        assertNotNull(defRepo);
    }

    @Test
    void testSecondConstructor() {
        RentalRepository defRepo = new RentalRepository("test.db", new Logger());
        assertNotNull(defRepo);
    }

    @Test
    void testLogException() throws IOException {
        File testLg = new File(tempLg, "test.log");
        String lgUrl = testLg.getAbsolutePath();
        Logger loggerTest = new Logger(lgUrl);
        rentalRepo = new RentalRepository(dbUrl, loggerTest);
        assertThrows(NotFoundException.class, () -> rentalRepo.getRentalByRentalId(0));
        List<String> lines = Files.readAllLines(Path.of(lgUrl));
        assertTrue(lines.get(lines.size() - 1).contains("WARN"));
        assertTrue(lines.get(lines.size() - 1).contains("db.query"));
        assertTrue(lines.get(lines.size() - 1).contains("op=rental.getById"));
        assertTrue(lines.get(lines.size() - 1).contains("error=not_found"));
    }

    @Test 
    void testCreateRental() {
        userRepo.createUser("test_user", "password");
        itemRepo.createItem(1, "test_name", "test_description", 5);
        rentalRepo.createRental(1, 1);
        ArrayList<Rental> rentals = rentalRepo.readRentals();
        assertEquals(1, rentals.size());
        Rental rental = rentals.get(0);
        assertEquals(1, rental.getRental_id());
        assertEquals(1, rental.getItem_id());
        assertEquals(1, rental.getRenter_id());
        assertEquals("active", rental.getStatus());
        assertNotNull(rental.getStart_time());
        assertNotNull(rental.getEnd_time());
        assertNull(rental.getReturned_at());
    }

    @Test 
    void testGetRentalByRentalId() {
        userRepo.createUser("test_user", "password");
        itemRepo.createItem(1, "test_name1", "test_description1", 5);
        itemRepo.createItem(1, "test_name2", "test_description2", 5);
        rentalRepo.createRental(1, 1);
        rentalRepo.createRental(2, 1);
        Rental rental1 = rentalRepo.getRentalByRentalId(1);
        Rental rental2 = rentalRepo.getRentalByRentalId(2);
        assertEquals(1, rental1.getItem_id());
        assertEquals(2, rental2.getItem_id());
        Integer wrongId = 3;
        Throwable exception = assertThrows(NotFoundException.class, () -> rentalRepo.getRentalByRentalId(wrongId));
        assertEquals("Rental with id " + wrongId + " can't be found", exception.getMessage());
    }

    @Test 
    void testGetRentalByItemId() {
        userRepo.createUser("test_user", "password");
        itemRepo.createItem(1, "test_name1", "test_description1", 5);
        itemRepo.createItem(1, "test_name2", "test_description2", 5);
        rentalRepo.createRental(1, 1);
        rentalRepo.createRental(2, 1);
        assertEquals(1, rentalRepo.getRentalByItemId(1).size());
        assertEquals(1, rentalRepo.getRentalByItemId(2).size());
        Rental rental1 = rentalRepo.getRentalByItemId(1).get(0);
        Rental rental2 = rentalRepo.getRentalByItemId(2).get(0);
        assertEquals(1, rental1.getRental_id());
        assertEquals(2, rental2.getRental_id());
    }

    @Test
    void testGetRentalByRenterId() {
        userRepo.createUser("test_user1", "password");
        userRepo.createUser("test_user2", "password");
        itemRepo.createItem(1, "test_name1", "test_description1", 5);
        itemRepo.createItem(1, "test_name2", "test_description2", 5);
        rentalRepo.createRental(1, 1);
        rentalRepo.createRental(2, 2);
        assertEquals(1, rentalRepo.getRentalByRenterId(1).size());
        assertEquals(1, rentalRepo.getRentalByRenterId(2).size());
        Rental rental1 = rentalRepo.getRentalByRenterId(1).get(0);
        Rental rental2 = rentalRepo.getRentalByRenterId(2).get(0);
        assertEquals(1, rental1.getRental_id());
        assertEquals(2, rental2.getRental_id());
    }

    @Test 
    void testUpdateRental() {
        userRepo.createUser("test_user", "password");
        itemRepo.createItem(1, "test_name", "test_description", 5);
        rentalRepo.createRental(1, 1);
        assertEquals("active", rentalRepo.readRentals().get(0).getStatus());
        rentalRepo.updateRental(1, "closed");
        assertEquals("closed", rentalRepo.readRentals().get(0).getStatus());
        assertNotNull(rentalRepo.readRentals().get(0).getReturned_at());
    }

    @Test 
    void testUpdatewrongRental() {
        Integer wrongId = 1;
        Throwable exception = assertThrows(NotFoundException.class, () -> rentalRepo.updateRental(wrongId, "closed"));
        assertEquals("Rental with id " + wrongId + " can't be found", exception.getMessage());
    }

    @Test 
    void testGetRentalByStatus() {
        userRepo.createUser("test_user", "password");
        itemRepo.createItem(1, "test_name", "test_description", 5);
        rentalRepo.createRental(1, 1);
        assertEquals(1, rentalRepo.getRentalByStatus("active").size());
        rentalRepo.updateRental(1, "closed");
        assertEquals(0, rentalRepo.getRentalByStatus("active").size());
        assertEquals(1, rentalRepo.getRentalByStatus("closed").size());
    }

    @Test 
    void testCheckField() {
        userRepo.createUser("test_user", "password");
        itemRepo.createItem(1, "test_name", "test_description", 5);
        rentalRepo.createRental(1, 1);
        Throwable exception = assertThrows(CheckException.class, () -> rentalRepo.updateRental(1, "available"));
        assertEquals("A write breaks a CHECK rule", exception.getMessage());
    }

    @Test 
    void testForeignKeyField() {
        userRepo.createUser("test_user", "password");
        Throwable exception = assertThrows(ForeignKeyException.class, () -> rentalRepo.createRental(1, 1));
        assertEquals("A write breaks a FOREIGN KEY rule", exception.getMessage());
    }

    @Test 
    void testRequiredField() {
        Throwable exception = assertThrows(NotNullException.class, () -> rentalRepo.createRental(null, null));
        assertEquals("A write breaks a NOT NULL rule", exception.getMessage());
    }

    @Test 
    void testBadDatabase() {
        String badUrl = "jdbc:sqlite:/Z:/fake_directory/app.db";
        RentalRepository badRepo = new RentalRepository(badUrl);
        Throwable exception = assertThrows(DatabaseOpenException.class, () -> badRepo.readRentals());
        assertEquals("Database can't be opened", exception.getMessage());
        exception = assertThrows(DatabaseOpenException.class, () -> badRepo.getRentalByRentalId(1));
        assertEquals("Database can't be opened", exception.getMessage());
        exception = assertThrows(DatabaseOpenException.class, () -> badRepo.getRentalByItemId(1));
        assertEquals("Database can't be opened", exception.getMessage());
        exception = assertThrows(DatabaseOpenException.class, () -> badRepo.getRentalByRenterId(1));
        assertEquals("Database can't be opened", exception.getMessage());
        exception = assertThrows(DatabaseOpenException.class, () -> badRepo.getRentalByStatus("active"));
        assertEquals("Database can't be opened", exception.getMessage());
    }

    @Test 
    void testMappingException() throws Exception {
        try(var conn = DriverManager.getConnection(dbUrl);
            var stmt = conn.createStatement()) {
            stmt.execute("DROP TABLE rentals;");
            stmt.execute("CREATE TABLE rentals (rental_id INTEGER, item_id INTEGER, renter_id INTEGER, status TEXT);");
            stmt.execute("INSERT INTO rentals (rental_id, item_id, renter_id, status) VALUES (1, 1, 1, 'active');");
        }
        Throwable exception = assertThrows(MappingException.class, () -> rentalRepo.readRentals());
        assertEquals("Row can't be mapped to object", exception.getMessage());
        exception = assertThrows(MappingException.class, () -> rentalRepo.getRentalByRentalId(1));
        assertEquals("Row can't be mapped to object", exception.getMessage());
        exception = assertThrows(MappingException.class, () -> rentalRepo.getRentalByItemId(1));
        assertEquals("Row can't be mapped to object", exception.getMessage());
        exception = assertThrows(MappingException.class, () -> rentalRepo.getRentalByRenterId(1));
        assertEquals("Row can't be mapped to object", exception.getMessage());
        exception = assertThrows(MappingException.class, () -> rentalRepo.getRentalByStatus("active"));
        assertEquals("Row can't be mapped to object", exception.getMessage());
    }

    @Test 
    void testDatabaseExceptions() {
        RuntimeException exception = rentalRepo.handleDatabaseError(new SQLException("cannot open"), null);
        assertTrue(exception instanceof DatabaseOpenException);
        exception = rentalRepo.handleDatabaseError(new SQLException("unable to open"), null);
        assertTrue(exception instanceof DatabaseOpenException);
        RuntimeException exceptionUnique = rentalRepo.handleDatabaseError(new SQLException("unique"), null);
        assertTrue(exceptionUnique instanceof UniqueException);
        RuntimeException exceptionElse = rentalRepo.handleDatabaseError(new SQLException("unexpected"), null);
        assertTrue(exceptionElse instanceof RuntimeException);
        assertEquals("Unexpected error: unexpected", exceptionElse.getMessage());
    }
}
