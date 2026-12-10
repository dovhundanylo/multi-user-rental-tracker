package com.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.domain.Item;
import com.exceptions.CheckException;
import com.exceptions.DatabaseOpenException;
import com.exceptions.ForeignKeyException;
import com.exceptions.MappingException;
import com.exceptions.NotFoundException;
import com.exceptions.NotNullException;
import com.exceptions.UniqueException;
import com.infrastructure.Database;
import com.infrastructure.Logger;

public class ItemRepositoryTest {
    @TempDir
    File tempDb;
    @TempDir
    File tempLg;

    ItemRepository itemRepo;
    UserRepository userRepo;
    private String dbUrl;

    @BeforeEach
    void initDb() throws Exception {
        File testDb = new File(tempDb, "test.db");
        dbUrl = "jdbc:sqlite:" + testDb.getAbsolutePath();
        Database.initSchema(dbUrl);
        itemRepo = new ItemRepository(dbUrl);
        userRepo = new UserRepository(dbUrl);
    }

    @Test 
    void testDefaultConstructor() {
        ItemRepository defRepo = new ItemRepository();
        assertNotNull(defRepo);
    }

    @Test
    void testSecondConstructor() {
        ItemRepository defRepo = new ItemRepository("test.db", new Logger());
        assertNotNull(defRepo);
    }

    @Test
    void testLogException() throws IOException {
        File testLg = new File(tempLg, "test.log");
        String lgUrl = testLg.getAbsolutePath();
        Logger loggerTest = new Logger(lgUrl);
        itemRepo = new ItemRepository(dbUrl, loggerTest);
        assertThrows(NotFoundException.class, () -> itemRepo.getItemByItemId(0));
        List<String> lines = Files.readAllLines(Path.of(lgUrl));
        assertTrue(lines.get(lines.size() - 1).contains("WARN"));
        assertTrue(lines.get(lines.size() - 1).contains("db.query"));
        assertTrue(lines.get(lines.size() - 1).contains("op=item.getById"));
        assertTrue(lines.get(lines.size() - 1).contains("error=not_found"));
    }

    @Test 
    void testCreateItem() {
        userRepo.createUser("test_user", "password");
        itemRepo.createItem(1, "test_name", "test_description", 5);
        List<Item> items = itemRepo.readItems();
        assertEquals(1, items.size());
        Item item = items.get(0);
        assertEquals(1, item.getItem_id());
        assertEquals(1, item.getOwner_id());
        assertEquals("test_name", item.getItem_name());
        assertEquals("test_description", item.getDescription());
        assertEquals(5, item.getCost_per_day());
        assertEquals("available", item.getStatus());
        assertNotNull(item.getCreated_at());
    }

    @Test 
    void testGetItemByItemId() {
        userRepo.createUser("test_user1", "password");
        userRepo.createUser("test_user2", "password");
        itemRepo.createItem(1, "test_name1", "test_description1", 5);
        itemRepo.createItem(2, "test_name2", "test_description2", 5);
        assertEquals("test_name1", itemRepo.getItemByItemId(1).getItem_name());
        assertEquals("test_description2", itemRepo.getItemByItemId(2).getDescription());
        Integer wrongId = 3;
        Throwable exception = assertThrows(NotFoundException.class, () -> itemRepo.getItemByItemId(wrongId));
        assertEquals("Item with id " + wrongId + " can't be found", exception.getMessage());
    }

    @Test 
    void testUpdateItem() {
        userRepo.createUser("test_user", "password");
        itemRepo.createItem(1, "test_item", "test_description", 5);
        assertEquals("available", itemRepo.readItems().get(0).getStatus());
        itemRepo.updateItem(1, "unlisted");
        assertEquals("unlisted", itemRepo.readItems().get(0).getStatus());
    }

    @Test 
    void testUpdateWrongItem() {
        Integer wrongId = 1;
        Throwable exception = assertThrows(NotFoundException.class, () -> itemRepo.updateItem(wrongId, "rented"));
        assertEquals("Item with id " + wrongId + " can't be found", exception.getMessage());
    }

    @Test 
    void testGetItemByOwnerId() {
        userRepo.createUser("test_user1", "password");
        itemRepo.createItem(1, "test_name1", "test_description1", 5);
        itemRepo.createItem(1, "test_name2", "test_description2", 5);
        assertEquals(2, itemRepo.getItemByOwnerId(1).size());
        assertEquals(0, itemRepo.getItemByOwnerId(2).size());
        assertEquals("test_name1", itemRepo.getItemByOwnerId(1).get(0).getItem_name());
    }

    @Test 
    void testGetItemByStatus() {
        userRepo.createUser("test_user1", "password");
        itemRepo.createItem(1, "test_name1", "test_description1", 5);
        itemRepo.createItem(1, "test_name2", "test_description2", 5);
        itemRepo.createItem(1, "test_name3", "test_description3", 5);
        assertEquals(3, itemRepo.getItemByStatus("available").size());
        itemRepo.updateItem(1, "rented");
        itemRepo.updateItem(2, "rented");
        itemRepo.updateItem(3, "unlisted");
        assertEquals(0, itemRepo.getItemByStatus("available").size());
        assertEquals(2, itemRepo.getItemByStatus("rented").size());
        assertEquals(1, itemRepo.getItemByStatus("unlisted").size());
        assertEquals("test_name1", itemRepo.getItemByStatus("rented").get(0).getItem_name());
        assertEquals("test_name2", itemRepo.getItemByStatus("rented").get(1).getItem_name());
        assertEquals("test_description3", itemRepo.getItemByStatus("unlisted").get(0).getDescription());
    }

    @Test 
    void testCheckField() {
        userRepo.createUser("test_user", "password");
        itemRepo.createItem(1, "test_item", "test_description", 5);
        Throwable exception = assertThrows(CheckException.class, () -> itemRepo.updateItem(1, "test"));
        assertEquals("A write breaks a CHECK rule", exception.getMessage());
    }

    @Test 
    void testRequiredField() {
        userRepo.createUser("test_user", "password");
        Throwable exception = assertThrows(NotNullException.class, () -> itemRepo.createItem(1, null, "test_description", null));
        assertEquals("A write breaks a NOT NULL rule", exception.getMessage());
    }

    @Test 
    void testForeignKeyField() {
        Integer wrongId = 1;
        Throwable exception = assertThrows(ForeignKeyException.class, () -> itemRepo.createItem(wrongId, "test_name", "test_description", 5));
        assertEquals("A write breaks a FOREIGN KEY rule", exception.getMessage());
    }

    @Test 
    void testBrowseListings() {
        userRepo.createUser("user1", "password");
        userRepo.createUser("user2", "password");
        itemRepo.createItem(1, "test_name1", "test_description1", 5);
        itemRepo.createItem(2, "test_name2", "test_description2", 5);
        itemRepo.createItem(2, "test_name3", "test_description3", 5);
        assertEquals(2, itemRepo.browseListings(1).size());
    }

    @Test 
    void testBadDatabase() {
        String badUrl = "jdbc:sqlite:/Z:/fake_directory/app.db";
        ItemRepository badRepo = new ItemRepository(badUrl);
        Throwable exception = assertThrows(DatabaseOpenException.class, () -> badRepo.readItems());
        assertEquals("Database can't be opened", exception.getMessage());
        Throwable exception_getItemByItemId = assertThrows(DatabaseOpenException.class, () -> badRepo.getItemByItemId(1));
        assertEquals("Database can't be opened", exception_getItemByItemId.getMessage());
        Throwable exception_getItemByOwnerId = assertThrows(DatabaseOpenException.class, () -> badRepo.getItemByOwnerId(1));
        assertEquals("Database can't be opened", exception_getItemByOwnerId.getMessage());
        Throwable exception_getItemByStatus = assertThrows(DatabaseOpenException.class, () -> badRepo.getItemByStatus("available"));
        assertEquals("Database can't be opened", exception_getItemByStatus.getMessage());
        Throwable exception_browseListings = assertThrows(DatabaseOpenException.class, () -> badRepo.browseListings(1));
        assertEquals("Database can't be opened", exception_browseListings.getMessage());
    }

    @Test 
    void testMappingException() throws Exception {
        try(var conn = DriverManager.getConnection(dbUrl);
            var stmt = conn.createStatement()) {
            stmt.execute("DROP TABLE listed_items;");
            stmt.execute("CREATE TABLE listed_items (item_id INTEGER, owner_id INTEGER, status TEXT);");
            stmt.execute("INSERT INTO listed_items (item_id, owner_id, status) VALUES (1, 1, 'available');");
        }
        Throwable exception = assertThrows(MappingException.class, () -> itemRepo.readItems());
        assertEquals("Row can't be mapped to object", exception.getMessage());
        Throwable exception_getItemByItemId = assertThrows(MappingException.class, () -> itemRepo.getItemByItemId(1));
        assertEquals("Row can't be mapped to object", exception_getItemByItemId.getMessage());
        Throwable exception_getItemByOwnerId = assertThrows(MappingException.class, () -> itemRepo.getItemByOwnerId(1));
        assertEquals("Row can't be mapped to object", exception_getItemByOwnerId.getMessage());
        Throwable exception_getItemByStatus = assertThrows(MappingException.class, () -> itemRepo.getItemByStatus("available"));
        assertEquals("Row can't be mapped to object", exception_getItemByStatus.getMessage());
        Throwable exception_browseListings = assertThrows(MappingException.class, () -> itemRepo.browseListings(2));
        assertEquals("Row can't be mapped to object", exception_browseListings.getMessage());
    }

    @Test 
    void testDatabaseExceptions() {
        RuntimeException exception = itemRepo.handleDatabaseError(new SQLException("cannot open"), null);
        assertTrue(exception instanceof DatabaseOpenException);
        exception = itemRepo.handleDatabaseError(new SQLException("unable to open"), null);
        assertTrue(exception instanceof DatabaseOpenException);
        RuntimeException exceptionUnique = itemRepo.handleDatabaseError(new SQLException("unique"), null);
        assertTrue(exceptionUnique instanceof UniqueException);
        RuntimeException exceptionElse = itemRepo.handleDatabaseError(new SQLException("unexpected"), null);
        assertTrue(exceptionElse instanceof RuntimeException);
        assertEquals("Unexpected error: unexpected", exceptionElse.getMessage());
    }
}
