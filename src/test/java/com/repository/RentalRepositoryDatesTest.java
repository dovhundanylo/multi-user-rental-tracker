package com.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.exceptions.DatabaseOpenException;
import com.exceptions.ForeignKeyException;
import com.support.DbTestBase;

import org.junit.jupiter.api.Test;

public class RentalRepositoryDatesTest extends DbTestBase {

    @Test
    void storesTheGivenStartAndEndTime() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        rentalRepo.createRental(1, owner, "2026-06-16 14:30:00", "2026-06-19 14:30:00");
        assertEquals("2026-06-16 14:30:00", text("SELECT start_time FROM rentals WHERE rental_id = 1"));
        assertEquals("2026-06-19 14:30:00", text("SELECT end_time FROM rentals WHERE rental_id = 1"));
        assertEquals("active", text("SELECT status FROM rentals WHERE rental_id = 1"));
    }

    @Test
    void rentalForAMissingItemBreaksTheForeignKey() {
        int owner = createOwner();
        assertThrows(ForeignKeyException.class,
                () -> rentalRepo.createRental(99, owner, "2026-06-16 14:30:00", "2026-06-19 14:30:00"));
    }

    @Test
    void badDatabaseIsReported() {
        var badRepo = new RentalRepository("jdbc:sqlite:/Z:/fake_directory/app.db");
        assertThrows(DatabaseOpenException.class,
                () -> badRepo.createRental(1, 1, "2026-06-16 14:30:00", "2026-06-19 14:30:00"));
    }
}