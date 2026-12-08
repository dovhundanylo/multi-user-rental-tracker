package com.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exceptions.BusinessRuleException;
import com.exceptions.NotFoundException;
import com.support.DbTestBase;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class BusinessRulesTest extends DbTestBase {
    static final Clock FIXED = Clock.fixed(Instant.parse("2026-06-16T14:30:00Z"), ZoneOffset.UTC);

    UserService userService;
    ItemService itemService;
    RentalService rentalService;

    @BeforeEach
    void wireServices() {
        userService = new UserService(userRepo);
        itemService = new ItemService(itemRepo, rentalRepo);
        rentalService = new RentalService(itemRepo, rentalRepo, userService, FIXED);
    }

    @Test
    void anAlreadyRentedItemCannotBeRentedAgain() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        rentalService.recordRental(1, "meelis", 3);

        var e = assertThrows(BusinessRuleException.class, () -> rentalService.recordRental(1, "marili", 2));
        assertEquals("Invalid status change: rented -> rented", e.getMessage());

        assertEquals(1, count("SELECT COUNT(*) FROM rentals"));
        assertEquals(0, count("SELECT COUNT(*) FROM users WHERE username = 'marili'"));
    }

    @Test
    void aDelistedItemCannotBeSelectedForRental() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        itemService.delist(1);

        assertTrue(itemService.availableItems(owner).isEmpty());
        assertThrows(BusinessRuleException.class, () -> rentalService.recordRental(1, "meelis", 3));
        assertEquals(0, count("SELECT COUNT(*) FROM rentals"));
        assertEquals("unlisted", text("SELECT status FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void rentingToAnExistingUsernameReusesThatRecord() {
        int owner = createOwner();
        userRepo.createUser("meelis", "password");
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        itemRepo.createItem(owner, "Drill", "cordless", 8);
        int usersBefore = count("SELECT COUNT(*) FROM users");

        rentalService.recordRental(1, "meelis", 3);
        rentalService.recordRental(2, " meelis ", 2);

        assertEquals(usersBefore, count("SELECT COUNT(*) FROM users"));
        assertEquals(2, count("SELECT COUNT(*) FROM rentals WHERE renter_id = "
                + "(SELECT id FROM users WHERE username = 'meelis')"));
    }

    @Test
    void rentingToANewNameCreatesTheRenter() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);

        rentalService.recordRental(1, "siim", 3);

        assertEquals(1, count("SELECT COUNT(*) FROM users WHERE username = 'siim'"));
        assertEquals(2, count("SELECT COUNT(*) FROM users"));
    }

    @Test
    void endTimeEqualsStartTimePlusTheNumberOfDays() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);

        rentalService.recordRental(1, "meelis", 3);

        assertEquals("2026-06-16 14:30:00", text("SELECT start_time FROM rentals WHERE rental_id = 1"));
        assertEquals("2026-06-19 14:30:00", text("SELECT end_time FROM rentals WHERE rental_id = 1"));
    }

    @Test
    void aDurationBelowOneDayIsRejected() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);

        assertThrows(BusinessRuleException.class, () -> rentalService.recordRental(1, "meelis", 0));
        assertThrows(BusinessRuleException.class, () -> rentalService.recordRental(1, "meelis", -2));
        assertEquals(0, count("SELECT COUNT(*) FROM rentals"));
        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void aBlankRenterNameIsRejected() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);

        assertThrows(BusinessRuleException.class, () -> rentalService.recordRental(1, "  ", 3));
        assertEquals(0, count("SELECT COUNT(*) FROM rentals"));
        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void rentingAnUnknownItemIsNotFound() {
        createOwner();
        assertThrows(NotFoundException.class, () -> rentalService.recordRental(42, "meelis", 3));
    }

    @Test
    void theDefaultClockProducesAnEndTimeAfterTheStartTime() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        var realClock = new RentalService(itemRepo, rentalRepo, userService);

        realClock.recordRental(1, "meelis", 1);

        assertEquals(1, count("SELECT COUNT(*) FROM rentals WHERE end_time > start_time"));
    }

    @Test
    void aRentalThatIsAlreadyClosedCannotBeReturnedTwice() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        rentalService.recordRental(1, "meelis", 3);
        rentalService.confirmReturn(1);

        assertThrows(BusinessRuleException.class, () -> rentalService.confirmReturn(1));
        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void returningAnUnknownRentalIsNotFound() {
        assertThrows(NotFoundException.class, () -> rentalService.confirmReturn(42));
    }

    @Test
    void availableItemsLeaveOutRentedAndUnlistedOnes() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        itemRepo.createItem(owner, "Drill", "cordless", 8);
        itemRepo.createItem(owner, "Tent", "2-person", 4);
        rentalService.recordRental(1, "meelis", 3);
        itemService.delist(3);

        var names = itemService.availableItems(owner).stream().map(i -> i.getItem_name()).toList();

        assertEquals(List.of("Drill"), names);
        assertEquals(3, itemService.inventory(owner).size());
    }

    @Test
    void activeRentalsAreOnlyThisOwnersOpenRentalsSortedByDueDate() {
        int owner = createOwner();
        userRepo.createUser("other-owner", "password");
        int other = userRepo.getUserByUsername("other-owner").getId();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);   // item 1, due in 5 days
        itemRepo.createItem(owner, "Drill", "cordless", 8);  // item 2, due in 1 day
        itemRepo.createItem(owner, "Tent", "2-person", 4);   // item 3, already returned
        itemRepo.createItem(other, "Saw", "hand saw", 2);    // item 4, someone else's

        rentalService.recordRental(1, "meelis", 5);
        rentalService.recordRental(2, "marili", 1);
        rentalService.recordRental(3, "siim", 2);
        rentalService.confirmReturn(3);
        rentalService.recordRental(4, "siim", 1);

        List<RentalDetails> active = rentalService.activeRentals(owner);

        assertEquals(2, active.size());
        assertEquals("Drill", active.get(0).item().getItem_name());
        assertEquals("marili", active.get(0).renter().getUsername());
        assertEquals("Ladder", active.get(1).item().getItem_name());
        assertEquals("meelis", active.get(1).renter().getUsername());
    }

    @Test
    void anItemNeedsANameAndAPositiveCost() {
        int owner = createOwner();

        assertThrows(BusinessRuleException.class, () -> itemService.listItem(owner, " ", "x", 5));
        assertThrows(BusinessRuleException.class, () -> itemService.listItem(owner, null, "x", 5));
        assertThrows(BusinessRuleException.class, () -> itemService.listItem(owner, "Ladder", "x", 0));
        assertEquals(0, count("SELECT COUNT(*) FROM listed_items"));
    }

    @Test
    void aMissingDescriptionIsStoredAsEmptyText() {
        int owner = createOwner();

        itemService.listItem(owner, " Ladder ", null, 5);

        assertEquals("Ladder", text("SELECT item_name FROM listed_items WHERE item_id = 1"));
        assertEquals("", text("SELECT description FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void getItemReturnsTheStoredItem() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);

        assertEquals("Ladder", itemService.getItem(1).getItem_name());
        assertEquals("liisa", userService.getById(owner).getUsername());
    }
}