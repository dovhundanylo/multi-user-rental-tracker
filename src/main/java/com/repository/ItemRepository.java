package com.repository;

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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.sql.SQLException;

public class ItemRepository {
    private String dbUrl;
    private Logger logger;
    
    public ItemRepository() {
        this.dbUrl = Database.DEFAULT_URL;
        this.logger = new Logger();
    }

    public ItemRepository(String dbUrl) {
        this.dbUrl = dbUrl;
        this.logger = new Logger();
    }

    public ItemRepository(String dbUrl, Logger logger) {
        this.dbUrl = dbUrl;
        this.logger = logger;
    }

    public void createItem(Integer owner_id, String item_name, String description, Integer cost_per_day) {
        var sql = "INSERT INTO listed_items(owner_id, item_name, description, cost_per_day) VALUES(?,?,?,?)";
        try(var conn = Database.connect(dbUrl);
            var pstmt = conn.prepareStatement(sql)) {
            pstmt.setObject(1, owner_id);
            pstmt.setString(2, item_name);
            pstmt.setString(3, description);
            pstmt.setObject(4, cost_per_day);
            pstmt.executeUpdate();
        } catch(SQLException e) {
            throw handleDatabaseError(e, "item.create");
        }
    }

    public ArrayList<Item> readItems() {
        ArrayList<Item> items = new ArrayList<Item>();
        var sql = "SELECT * FROM listed_items";
        try(var conn = Database.connect(dbUrl);
            var stmt = conn.createStatement();
            var rs = stmt.executeQuery(sql)) {
            while(rs.next()) {
                try {
                    Item tempItem = new Item(rs.getInt("item_id"), rs.getInt("owner_id"), rs.getString("item_name"), rs.getString("description"), rs.getInt("cost_per_day"), rs.getString("status"), rs.getString("created_at"));
                    items.add(tempItem);
                } catch (Exception e) {
                    Map<String, Object> f = new LinkedHashMap<>();
                    f.put("op", "item.read");
                    f.put("error", e.getClass().getSimpleName());
                    logger.error("db.query", f);
                    throw new MappingException(e);
                }
            }
            return items;
        } catch(SQLException e) {
            throw handleDatabaseError(e, "item.read");
        }
    }
    
    public void updateItem(Integer item_id, String status) {
        var sql = "UPDATE listed_items SET status = ? WHERE item_id = ?";
        try(var conn = Database.connect(dbUrl);
            var pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, status);
            pstmt.setObject(2, item_id);
            if(pstmt.executeUpdate() == 0) {
                Map<String, Object> f = new LinkedHashMap<>();
                f.put("op", "item.update");
                f.put("error", "not_found");
                logger.warn("db.query", f);
                throw new NotFoundException("Item with id " + item_id + " can't be found");
            };
        } catch(SQLException e) {
            throw handleDatabaseError(e, "item.update");
        }
    }

    public Item getItemByItemId(Integer item_id) {
        var sql = "SELECT * FROM listed_items WHERE item_id = ?";
        try(var conn = Database.connect(dbUrl);
            var pstmt = conn.prepareStatement(sql)) {
            pstmt.setObject(1, item_id);
            try(var rs = pstmt.executeQuery()) {
                if(rs.next()) {
                    try {
                        Item item = new Item(rs.getInt("item_id"), rs.getInt("owner_id"), rs.getString("item_name"), rs.getString("description"), rs.getInt("cost_per_day"), rs.getString("status"), rs.getString("created_at"));
                        return item;
                    } catch(Exception e) {
                        Map<String, Object> f = new LinkedHashMap<>();
                        f.put("op", "item.getById");
                        f.put("error", e.getClass().getSimpleName());
                        logger.error("db.query", f);
                        throw new MappingException(e);
                    }
                }
                Map<String, Object> f = new LinkedHashMap<>();
                f.put("op", "item.getById");
                f.put("error", "not_found");
                logger.warn("db.query", f);
                throw new NotFoundException("Item with id " + item_id + " can't be found"); 
            }
        } catch(SQLException e) {
            throw handleDatabaseError(e, "item.getById");
        }
    }

    public ArrayList<Item> getItemByOwnerId(Integer owner_id) {
        ArrayList<Item> items = new ArrayList<Item>();
        var sql = "SELECT * FROM listed_items WHERE owner_id = ?";
        try(var conn = Database.connect(dbUrl);
            var pstmt = conn.prepareStatement(sql)) {
            pstmt.setObject(1, owner_id);
            try(var rs = pstmt.executeQuery()) {
                while(rs.next()) {
                    try {
                        Item item = new Item(rs.getInt("item_id"), rs.getInt("owner_id"), rs.getString("item_name"), rs.getString("description"), rs.getInt("cost_per_day"), rs.getString("status"), rs.getString("created_at"));
                        items.add(item);
                    } catch(Exception e) {
                        Map<String, Object> f = new LinkedHashMap<>();
                        f.put("op", "item.getByOwnerId");
                        f.put("error", e.getClass().getSimpleName());
                        logger.error("db.query", f);
                        throw new MappingException(e);
                    }
                }
                return items;
            }
        } catch(SQLException e) {
            throw handleDatabaseError(e, "item.getByOwnerId");
        }
    }

    public ArrayList<Item> getItemByStatus(String status) {
        ArrayList<Item> items = new ArrayList<Item>();
        var sql = "SELECT * FROM listed_items WHERE status = ?";
        try(var conn = Database.connect(dbUrl);
            var pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, status);
            try(var rs = pstmt.executeQuery()) {
                while(rs.next()) {
                    try {
                        Item item = new Item(rs.getInt("item_id"), rs.getInt("owner_id"), rs.getString("item_name"), rs.getString("description"), rs.getInt("cost_per_day"), rs.getString("status"), rs.getString("created_at"));
                        items.add(item);
                    } catch(Exception e) {
                        Map<String, Object> f = new LinkedHashMap<>();
                        f.put("op", "item.getByStatus");
                        f.put("error", e.getClass().getSimpleName());
                        logger.error("db.query", f);
                        throw new MappingException(e);
                    }
                }
                return items;
            }
        } catch(SQLException e) {
            throw handleDatabaseError(e, "item.getByStatus");
        }
    }

        public ArrayList<Item> browseListings(Integer owner_id) {
        ArrayList<Item> items = new ArrayList<Item>();
        var sql = "SELECT * FROM listed_items WHERE status = 'available' AND owner_id != ?";
        try(var conn = Database.connect(dbUrl);
            var pstmt = conn.prepareStatement(sql)) {
            pstmt.setObject(1, owner_id);
            try(var rs = pstmt.executeQuery()) {
                while(rs.next()) {
                    try {
                        Item item = new Item(rs.getInt("item_id"), rs.getInt("owner_id"), rs.getString("item_name"), rs.getString("description"), rs.getInt("cost_per_day"), rs.getString("status"), rs.getString("created_at"));
                        items.add(item);
                    } catch(Exception e) {
                        Map<String, Object> f = new LinkedHashMap<>();
                        f.put("op", "item.browse");
                        f.put("error", e.getClass().getSimpleName());
                        logger.error("db.query", f);
                        throw new MappingException(e);
                    }
                }
                return items;
            }
        } catch(SQLException e) {
            throw handleDatabaseError(e, "item.browse");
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
