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
        userService = new UserService(userRepo, logger);
        itemService = new ItemService(itemRepo, rentalRepo);
        rentalService = new RentalService(itemRepo, rentalRepo, userService, FIXED);
    }

    @Test
    void anAlreadyRentedItemCannotBeRentedAgain() {

        int owner = createOwner();

        userRepo.createUser("Meelis", "Test123");
        int meelisId = userRepo.getUserByUsername("Meelis").getId();

        userRepo.createUser("Marili", "Test123");
        int mariliId = userRepo.getUserByUsername("Marili").getId();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();

        rentalService.rent(meelisId, itemId, 3);

        var e = assertThrows(BusinessRuleException.class, () -> rentalService.rent(mariliId, itemId, 3));
        assertEquals("Invalid status change: rented -> rented", e.getMessage());

        assertEquals(1, count("SELECT COUNT(*) FROM rentals"));

    }

    @Test
    void aDelistedItemCannotBeSelectedForRental() {

        int owner = createOwner();

        userRepo.createUser("Meelis", "Test123");
        int meelisId = userRepo.getUserByUsername("Meelis").getId();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();

        itemService.delist(owner, itemId);

        assertTrue(itemService.browseListings(meelisId).isEmpty());
        assertThrows(BusinessRuleException.class,
                () -> rentalService.rent(meelisId, itemId, 3));
        assertEquals(0, count("SELECT COUNT(*) FROM rentals"));

        assertEquals("unlisted", text("SELECT status FROM listed_items WHERE item_id = ?", itemId));
    }

    @Test
    void rentingMultipleItemsUsesTheSameRenter() {

        int owner = createOwner();

        userRepo.createUser("Meelis", "Test123");
        int meelisId = userRepo.getUserByUsername("Meelis").getId();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        itemRepo.createItem(owner, "Drill", "cordless", 8);

        var items = itemRepo.getItemByOwnerId(owner);

        int firstItemId = items.get(0).getItem_id();
        int secondItemId = items.get(1).getItem_id();

        int usersBefore = count("SELECT COUNT(*) FROM users");

        rentalService.rent(meelisId, firstItemId, 3);
        rentalService.rent(meelisId, secondItemId, 2);

        assertEquals(usersBefore, count("SELECT COUNT(*) FROM users"));

        assertEquals(2, count("SELECT COUNT(*) FROM rentals WHERE renter_id = ?", meelisId));
    }

    @Test
    void rentingByAnUnknownUserIsRejected() {

        int owner = createOwner();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();

        assertThrows(NotFoundException.class,
                () -> rentalService.rent(42, itemId, 3));

        assertEquals(0, count("SELECT COUNT(*) FROM rentals"));
        assertEquals("available", text(
                "SELECT status FROM listed_items WHERE item_id = ?", itemId));
    }

    @Test
    void endTimeEqualsStartTimePlusTheNumberOfDays() {

        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();

        userRepo.createUser("Meelis", "Test123");
        int meelisId = userRepo.getUserByUsername("Meelis").getId();

        rentalService.rent(meelisId, itemId, 3);

        var rentalList = rentalRepo.getRentalByItemId(itemId);
        var first = rentalList.get(0);
        int rentalId = first.getRental_id();

        assertEquals("2026-06-16 14:30:00", text("SELECT start_time FROM rentals WHERE rental_id = ?", rentalId));
        assertEquals("2026-06-19 14:30:00", text("SELECT end_time FROM rentals WHERE rental_id = ?", rentalId));
    }

    @Test
    void aDurationBelowOneDayIsRejected() {

        int owner = createOwner();

        userRepo.createUser("Meelis", "Test123");
        int meelisId = userRepo.getUserByUsername("Meelis").getId();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();

        assertThrows(BusinessRuleException.class,
                () -> rentalService.rent(meelisId, itemId, 0));

        assertThrows(BusinessRuleException.class,
                () -> rentalService.rent(meelisId, itemId, -2));

        assertEquals(0, count("SELECT COUNT(*) FROM rentals"));
        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = ?", itemId));
    }

    @Test
    void rentingAnUnknownItemIsNotFound() {

        userRepo.createUser("Meelis", "Test123");
        int meelisId = userRepo.getUserByUsername("Meelis").getId();

        assertThrows(NotFoundException.class,
                () -> rentalService.rent(meelisId, 42, 3));
    }

    @Test
    void theDefaultClockProducesAnEndTimeAfterTheStartTime() {

        int owner = createOwner();

        userRepo.createUser("Meelis", "Test123");
        int meelisId = userRepo.getUserByUsername("Meelis").getId();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();

        var realClock = new RentalService(itemRepo, rentalRepo, userService);

        realClock.rent(meelisId, itemId, 1);

        assertEquals(1, count("SELECT COUNT(*) FROM rentals WHERE end_time > start_time"));
    }

    @Test
    void aRentalThatIsAlreadyClosedCannotBeReturnedTwice() {

        int owner = createOwner();

        userRepo.createUser("Meelis", "Test123");
        int meelisId = userRepo.getUserByUsername("Meelis").getId();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();

        rentalService.rent(meelisId, itemId, 3);
        int rentalId = rentalRepo.getRentalByItemId(itemId)
                .get(0).getRental_id();
        rentalService.confirmReturn(owner, rentalId);
        assertThrows(BusinessRuleException.class, () -> rentalService.confirmReturn(owner, rentalId));
        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = ?", itemId));
    }

    @Test
    void returningAnUnknownRentalIsNotFound() {
        int owner = createOwner();
        assertThrows(NotFoundException.class, () -> rentalService.confirmReturn(owner, 42));
    }

    @Test
    void availableItemsLeaveOutRentedAndUnlistedOnes() {

        int owner = createOwner();

        userRepo.createUser("Meelis", "Test123");
        int meelisId = userRepo.getUserByUsername("Meelis").getId();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        itemRepo.createItem(owner, "Drill", "cordless", 8);
        itemRepo.createItem(owner, "Tent", "2-person", 4);

        var items = itemRepo.getItemByOwnerId(owner);

        int ladderId = items.stream()
                .filter(i -> i.getItem_name().equals("Ladder"))
                .findFirst().orElseThrow().getItem_id();

        int tentId = items.stream()
                .filter(i -> i.getItem_name().equals("Tent"))
                .findFirst().orElseThrow().getItem_id();

        rentalService.rent(meelisId, ladderId, 3);
        itemService.delist(owner, tentId);

        var names = itemService.browseListings(meelisId).stream().map(i -> i.getItem_name()).toList();

        assertEquals(List.of("Drill"), names);
        assertEquals(3, itemService.inventory(owner).size());
    }

    @Test
    void activeRentalsAreOnlyThisOwnersOpenRentalsSortedByDueDate() {
        int owner = createOwner();

        userRepo.createUser("other-owner", "password");
        int other = userRepo.getUserByUsername("other-owner").getId();

        userRepo.createUser("meelis", "Test123");
        int meelisId = userRepo.getUserByUsername("meelis").getId();

        userRepo.createUser("marili", "Test123");
        int mariliId = userRepo.getUserByUsername("marili").getId();

        userRepo.createUser("vlad", "Test123");
        int vladId = userRepo.getUserByUsername("vlad").getId();

        itemRepo.createItem(owner, "Ladder", "6-step", 5); // item 1, due in 5 days
        itemRepo.createItem(owner, "Drill", "cordless", 8); // item 2, due in 1 day
        itemRepo.createItem(owner, "Tent", "2-person", 4); // item 3, already returned
        itemRepo.createItem(other, "Saw", "hand saw", 2); // item 4, someone else's

        var items = itemRepo.getItemByOwnerId(owner);

        int ladderId = items.stream()
                .filter(item -> item.getItem_name().equals("Ladder"))
                .findFirst().orElseThrow().getItem_id();

        int drillId = items.stream()
                .filter(item -> item.getItem_name().equals("Drill"))
                .findFirst().orElseThrow().getItem_id();

        int tentId = items.stream()
                .filter(item -> item.getItem_name().equals("Tent"))
                .findFirst().orElseThrow().getItem_id();

        int sawId = itemRepo.getItemByOwnerId(other)
                .get(0).getItem_id();

        rentalService.rent(meelisId, ladderId, 5);
        rentalService.rent(mariliId, drillId, 1);
        rentalService.rent(vladId, tentId, 2);
        rentalService.rent(vladId, sawId, 1);

        int tentRentalId = rentalRepo.getRentalByItemId(tentId)
                .get(0).getRental_id();

        rentalService.confirmReturn(owner, tentRentalId);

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