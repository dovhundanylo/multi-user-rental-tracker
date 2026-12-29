package com.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.domain.User;
import com.exceptions.BusinessRuleException;
import com.support.DbTestBase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class StateTransitionTest extends DbTestBase {
    UserService userService;
    ItemService itemService;
    RentalService rentalService;

    @BeforeEach
    void wireServices() {
        userService = new UserService(userRepo, logger);
        itemService = new ItemService(itemRepo, rentalRepo);
        rentalService = new RentalService(itemRepo, rentalRepo, userService);
    }

    @Test
    void registrationCreatesTheUser() {
        User user = userService.register("liisa", "Test123");

        assertEquals("liisa", user.getUsername());
        assertEquals(1, count("SELECT COUNT(*) FROM users"));
        assertEquals("liisa", text("SELECT username FROM users WHERE id = 1"));
    }

    @Test
    void loginReturnsExistingAccount() {
        User first = userService.register("liisa", "Test123");

        UserService secondRun = new UserService(
                new com.repository.UserRepository(dbUrl, logger),
                logger);

        User second = secondRun.login("liisa", "Test123");

        assertEquals(first.getId(), second.getId());
        assertEquals("liisa", second.getUsername());
        assertEquals(1, count("SELECT COUNT(*) FROM users"));
    }

    @Test
    void blankUsernameIsRejectedAndNothingIsStored() {
        assertThrows(BusinessRuleException.class,
                () -> userService.register("   ", "Test123"));

        assertThrows(BusinessRuleException.class,
                () -> userService.register(null, "Test123"));

        assertEquals(0, count("SELECT COUNT(*) FROM users"));
    }

    @Test
    void listingSetsTheItemToAvailable() {
        int owner = createOwner();

        itemService.listItem(owner, "Ladder", "6-step aluminium ladder", 5);

        assertEquals(1, count("SELECT COUNT(*) FROM listed_items"));
        assertEquals("available", text("SELECT status FROM listed_items WHERE item_name = 'Ladder'"));
        assertEquals("6-step aluminium ladder", text("SELECT description FROM listed_items WHERE item_id = 1"));
        assertEquals(5, count("SELECT cost_per_day FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void recordingARentalSetsTheItemToRented() {
        int owner = createOwner();

        userRepo.createUser("meelis", "Test123");
        int meelisId = userRepo.getUserByUsername("meelis").getId();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();

        rentalService.rent(meelisId, itemId, 3);

        assertEquals("rented", text("SELECT status FROM listed_items WHERE item_id = ?", itemId));
        assertEquals(1, count("SELECT COUNT(*) FROM rentals WHERE item_id = ? AND status = 'active'", itemId));
    }

    @Test
    void confirmingAReturnSetsTheItemBackToAvailable() {
        int owner = createOwner();

        userRepo.createUser("meelis", "Test123");
        int meelisId = userRepo.getUserByUsername("meelis").getId();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();

        rentalService.rent(meelisId, itemId, 3);

        int rentalId = rentalRepo.getRentalByItemId(itemId)
                .get(0).getRental_id();

        rentalService.confirmReturn(owner, rentalId);

        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = ?", itemId));
        assertEquals("closed", text("SELECT status FROM rentals WHERE rental_id = ?", rentalId));
        assertNotNull(scalar("SELECT returned_at FROM rentals WHERE rental_id = ?", rentalId));
        assertEquals(1, count("SELECT COUNT(*) FROM rentals"));
    }

    @Test
    void anItemDelistedWhileOutStaysUnlistedAfterTheReturn() {

        int owner = createOwner();

        userRepo.createUser("meelis", "Test123");
        int meelisId = userRepo.getUserByUsername("meelis").getId();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();

        rentalService.rent(meelisId, itemId, 3);
        itemService.delist(owner, itemId);

        assertEquals("unlisted", text("SELECT status FROM listed_items WHERE item_id = ?", itemId));

        int rentalId = rentalRepo.getRentalByItemId(itemId)
                .get(0).getRental_id();

        rentalService.confirmReturn(owner, rentalId);

        assertEquals("unlisted", text("SELECT status FROM listed_items WHERE item_id = ?", itemId));
        assertEquals("closed", text("SELECT status FROM rentals WHERE rental_id = ?", rentalId));
        assertNotNull(scalar("SELECT returned_at FROM rentals WHERE rental_id = ?", rentalId));
    }

    @Test
    void delistingAnAvailableItemMakesItUnlisted() {
        int owner = createOwner();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();

        itemService.delist(owner, itemId);

        assertEquals("unlisted", text("SELECT status FROM listed_items WHERE item_id = ?", itemId));
    }

    @Test
    void relistingAnUnlistedItemMakesItAvailable() {
        int owner = createOwner();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();

        itemRepo.updateItem(itemId, "unlisted");
        itemService.relist(owner, itemId);

        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = ?", itemId));
    }

    @Test
    void anItemStillOutCannotBeRelistedUntilItIsReturned() {

        int owner = createOwner();

        userRepo.createUser("meelis", "Test123");
        int meelisId = userRepo.getUserByUsername("meelis").getId();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();

        rentalService.rent(meelisId, itemId, 3);

        int rentalId = rentalRepo.getRentalByItemId(itemId)
                .get(0).getRental_id();

        itemService.delist(owner, itemId);

        var e = assertThrows(BusinessRuleException.class, () -> itemService.relist(owner, itemId));

        assertEquals("Item is still out on a rental, confirm its return first", e.getMessage());
        assertEquals("unlisted", text("SELECT status FROM listed_items WHERE item_id = ?", itemId));

        rentalService.confirmReturn(owner, rentalId);
        itemService.relist(owner, itemId);
        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = ?", itemId));
    }

    @Test
    void relistingAnItemThatIsNotUnlistedIsRejected() {
        int owner = createOwner();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();

        assertThrows(BusinessRuleException.class, () -> itemService.relist(owner, itemId));
        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = ?", itemId));
    }

    @Test
    void delistingAnAlreadyUnlistedItemIsRejected() {
        int owner = createOwner();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();
        itemRepo.updateItem(itemId, "unlisted");

        assertThrows(BusinessRuleException.class, () -> itemService.delist(owner, itemId));
    }

    @Test
    void anActiveRentalHasNoReturnTimestamp() {
        int owner = createOwner();

        userRepo.createUser("meelis", "Test123");
        int meelisId = userRepo.getUserByUsername("meelis").getId();

        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        int itemId = itemRepo.getItemByOwnerId(owner).get(0).getItem_id();

        rentalService.rent(meelisId, itemId, 3);
        int rentalId = rentalRepo.getRentalByItemId(itemId)
                .get(0).getRental_id();

        assertNull(scalar("SELECT returned_at FROM rentals WHERE rental_id = ?", rentalId));
    }
}