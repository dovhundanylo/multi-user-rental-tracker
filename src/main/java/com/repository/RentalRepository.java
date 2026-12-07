package com.repository;

import java.sql.SQLException;
import java.util.ArrayList;

import com.domain.Rental;
import com.exceptions.CheckException;
import com.exceptions.DatabaseOpenException;
import com.exceptions.ForeignKeyException;
import com.exceptions.MappingException;
import com.exceptions.NotFoundException;
import com.exceptions.NotNullException;
import com.exceptions.UniqueException;
import com.infrastructure.Database;

public class RentalRepository {
    private String dbUrl;
    
    public RentalRepository() {
        this.dbUrl = Database.DEFAULT_URL;
    }

    public RentalRepository(String dbUrl) {
        this.dbUrl = dbUrl;
    } 

    public void createRental(Integer item_id, Integer renter_id) {
        var sql = "INSERT INTO rentals (item_id, renter_id) VALUES(?,?)";
        try(var conn = Database.connect(dbUrl);
            var pstmt = conn.prepareStatement(sql)) {
            pstmt.setObject(1, item_id);
            pstmt.setObject(2, renter_id);
            pstmt.executeUpdate();
        } catch(SQLException e) {
            throw handleDatabaseError(e);
        }
    }

    public void createRental(Integer item_id, Integer renter_id, String start_time, String end_time) {
    var sql = "INSERT INTO rentals (item_id, renter_id, start_time, end_time) VALUES(?,?,?,?)";
    try(var conn = Database.connect(dbUrl);
        var pstmt = conn.prepareStatement(sql)) {
        pstmt.setObject(1, item_id);
        pstmt.setObject(2, renter_id);
        pstmt.setString(3, start_time);
        pstmt.setString(4, end_time);
        pstmt.executeUpdate();
    } catch(SQLException e) {
        throw handleDatabaseError(e);
        }
    }

    public ArrayList<Rental> readRentals() {
        ArrayList<Rental> rentals = new ArrayList<Rental>();
        var sql = "SELECT * FROM rentals";
        try(var conn = Database.connect(dbUrl);
            var stmt = conn.createStatement();
            var rs = stmt.executeQuery(sql)) {
            while(rs.next()) {
                try {
                    Rental tempRental = new Rental(rs.getInt("rental_id"), rs.getInt("item_id"), rs.getInt("renter_id"), rs.getString("start_time"), rs.getString("end_time"), rs.getString("returned_at"), rs.getString("status"));
                    rentals.add(tempRental);
                } catch(Exception e) {
                    throw new MappingException(e);
                }
            }
            return rentals;
        } catch(SQLException e) {
            throw handleDatabaseError(e);
        }
    }
    
    public void updateRental(Integer rental_id, String status) {
        var sql = "UPDATE rentals SET returned_at = CURRENT_TIMESTAMP, status = ? WHERE rental_id = ?";
        try(var conn = Database.connect(dbUrl);
            var pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, status);
            pstmt.setObject(2, rental_id);
            if(pstmt.executeUpdate() == 0) {
                throw new NotFoundException("Rental with id " + rental_id + " can't be found");
            };
        } catch(SQLException e) {
            throw handleDatabaseError(e);
        }
    }

    public Rental getRentalByRentalId(Integer rental_id) {
        var sql = "SELECT * FROM rentals WHERE rental_id = ?";
        try(var conn = Database.connect(dbUrl);
            var pstmt = conn.prepareStatement(sql)) {
            pstmt.setObject(1, rental_id);
            try(var rs = pstmt.executeQuery()) {
                if(rs.next()) {
                    try {
                        Rental rental = new Rental(rs.getInt("rental_id"), rs.getInt("item_id"), rs.getInt("renter_id"), rs.getString("start_time"), rs.getString("end_time"), rs.getString("returned_at"), rs.getString("status"));
                        return rental;
                    } catch(Exception e) {
                        throw new MappingException(e);
                    }
                }
                throw new NotFoundException("Rental with id " + rental_id + " can't be found"); 
            }
        } catch(SQLException e) {
            throw handleDatabaseError(e);
        }
    }

    public ArrayList<Rental> getRentalByItemId(Integer item_id) {
        ArrayList<Rental> rentals = new ArrayList<Rental>();
        var sql = "SELECT * FROM rentals WHERE item_id = ?";
        try(var conn = Database.connect(dbUrl);
            var pstmt = conn.prepareStatement(sql)) {
            pstmt.setObject(1, item_id);
            try(var rs = pstmt.executeQuery()) {
                while(rs.next()) {
                    try {
                        Rental rental = new Rental(rs.getInt("rental_id"), rs.getInt("item_id"), rs.getInt("renter_id"), rs.getString("start_time"), rs.getString("end_time"), rs.getString("returned_at"), rs.getString("status"));
                        rentals.add(rental);
                    } catch(Exception e) {
                        throw new MappingException(e);
                    }
                }
                return rentals;
            }
        } catch(SQLException e) {
            throw handleDatabaseError(e);
        }
    }

    public ArrayList<Rental> getRentalByRenterId(Integer renter_id) {
        ArrayList<Rental> rentals = new ArrayList<Rental>();
        var sql = "SELECT * FROM rentals WHERE renter_id = ?";
        try(var conn = Database.connect(dbUrl);
            var pstmt = conn.prepareStatement(sql)) {
            pstmt.setObject(1, renter_id);
            try(var rs = pstmt.executeQuery()) {
                while(rs.next()) {
                    try {
                        Rental rental = new Rental(rs.getInt("rental_id"), rs.getInt("item_id"), rs.getInt("renter_id"), rs.getString("start_time"), rs.getString("end_time"), rs.getString("returned_at"), rs.getString("status"));
                        rentals.add(rental);
                    } catch(Exception e) {
                        throw new MappingException(e);
                    }
                }
                return rentals;
            }
        } catch(SQLException e) {
            throw handleDatabaseError(e);
        }
    }

    public ArrayList<Rental> getRentalByStatus(String status) {
        ArrayList<Rental> rentals = new ArrayList<Rental>();
        var sql = "SELECT * FROM rentals WHERE status = ?";
        try(var conn = Database.connect(dbUrl);
            var pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, status);
            try(var rs = pstmt.executeQuery()) {
                while(rs.next()) {
                    try {
                        Rental rental = new Rental(rs.getInt("rental_id"), rs.getInt("item_id"), rs.getInt("renter_id"), rs.getString("start_time"), rs.getString("end_time"), rs.getString("returned_at"), rs.getString("status"));
                        rentals.add(rental);
                    } catch(Exception e) {
                        throw new MappingException(e);
                    }
                }
                return rentals;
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
