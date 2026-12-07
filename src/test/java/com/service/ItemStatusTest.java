package com.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exceptions.BusinessRuleException;

import org.junit.jupiter.api.Test;

public class ItemStatusTest {
    private static final ItemStatus A = ItemStatus.AVAILABLE;
    private static final ItemStatus R = ItemStatus.RENTED;
    private static final ItemStatus U = ItemStatus.UNLISTED;

    @Test
    void allowedMovesAreExactlyTheOnesInTheStateMachine() {
        assertFalse(A.canMoveTo(A));
        assertTrue(A.canMoveTo(R));
        assertTrue(A.canMoveTo(U));

        assertTrue(R.canMoveTo(A));
        assertFalse(R.canMoveTo(R));
        assertTrue(R.canMoveTo(U));

        assertTrue(U.canMoveTo(A));
        assertFalse(U.canMoveTo(R));
        assertFalse(U.canMoveTo(U));
    }

    @Test
    void forbiddenMoveThrows() {
        var e = assertThrows(BusinessRuleException.class, () -> U.requireMoveTo(R));
        assertEquals("Invalid status change: unlisted -> rented", e.getMessage());
    }

    @Test
    void allowedMoveDoesNotThrow() {
        A.requireMoveTo(R);
    }

    @Test
    void mapsDatabaseTextToTheEnum() {
        assertEquals(A, ItemStatus.fromDb("available"));
        assertEquals(R, ItemStatus.fromDb("rented"));
        assertEquals(U, ItemStatus.fromDb("unlisted"));
        assertEquals("rented", R.getDbValue());
    }

    @Test
    void unknownDatabaseTextThrows() {
        assertThrows(BusinessRuleException.class, () -> ItemStatus.fromDb("lost"));
    }

    @Test
    void rentalStatusValuesMatchTheDatabase() {
        assertEquals("active", RentalStatus.ACTIVE.getDbValue());
        assertEquals("closed", RentalStatus.CLOSED.getDbValue());
    }
}