package com.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.domain.User;
import com.exceptions.BusinessRuleException;
import com.support.DbTestBase;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class StateTransitionTest extends DbTestBase {
    UserService userService;
    ItemService itemService;
    RentalService rentalService;

    @BeforeEach
    void wireServices() {
        userService = new UserService(userRepo);
        itemService = new ItemService(itemRepo, rentalRepo);
        rentalService = new RentalService(itemRepo, rentalRepo, userService);
    }

    @Test
    void firstLaunchCreatesTheUser() {
        AtomicInteger asked = new AtomicInteger();
        User user = userService.getOrCreateAccount(() -> {
            asked.incrementAndGet();
            return "liisa";
        });

        assertEquals(1, asked.get());
        assertEquals("liisa", user.getUsername());
        assertEquals(1, count("SELECT COUNT(*) FROM users"));
        assertEquals("liisa", text("SELECT username FROM users WHERE id = 1"));
    }

    @Test
    void secondRunLoadsTheSameAccountInsteadOfCreatingANewOne() {
        User first = userService.getOrCreateAccount(() -> "liisa");

        UserService secondRun = new UserService(new com.repository.UserRepository(dbUrl));
        User second = secondRun.getOrCreateAccount(() -> {
            throw new AssertionError("the app must not ask for a username again");
        });

        assertEquals(first.getId(), second.getId());
        assertEquals("liisa", second.getUsername());
        assertEquals(1, count("SELECT COUNT(*) FROM users"));
    }

    @Test
    void blankUsernameIsRejectedAndNothingIsStored() {
        assertThrows(BusinessRuleException.class, () -> userService.getOrCreateAccount(() -> "   "));
        assertThrows(BusinessRuleException.class, () -> userService.getOrCreateAccount(() -> null));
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
        itemRepo.createItem(owner, "Ladder", "6-step", 5);

        rentalService.recordRental(1, "meelis", 3);

        assertEquals("rented", text("SELECT status FROM listed_items WHERE item_id = 1"));
        assertEquals(1, count("SELECT COUNT(*) FROM rentals WHERE item_id = 1 AND status = 'active'"));
    }

    @Test
    void confirmingAReturnSetsTheItemBackToAvailable() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        rentalService.recordRental(1, "meelis", 3);

        rentalService.confirmReturn(1);

        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = 1"));
        assertEquals("closed", text("SELECT status FROM rentals WHERE rental_id = 1"));
        assertNotNull(scalar("SELECT returned_at FROM rentals WHERE rental_id = 1"));
        assertEquals(1, count("SELECT COUNT(*) FROM rentals"));
    }

    @Test
    void anItemDelistedWhileOutStaysUnlistedAfterTheReturn() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        rentalService.recordRental(1, "meelis", 3);
        itemService.delist(1);
        assertEquals("unlisted", text("SELECT status FROM listed_items WHERE item_id = 1"));

        rentalService.confirmReturn(1);

        assertEquals("unlisted", text("SELECT status FROM listed_items WHERE item_id = 1"));
        assertEquals("closed", text("SELECT status FROM rentals WHERE rental_id = 1"));
        assertNotNull(scalar("SELECT returned_at FROM rentals WHERE rental_id = 1"));
    }

    @Test
    void delistingAnAvailableItemMakesItUnlisted() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);

        itemService.delist(1);

        assertEquals("unlisted", text("SELECT status FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void relistingAnUnlistedItemMakesItAvailable() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        itemRepo.updateItem(1, "unlisted");

        itemService.relist(1);

        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void anItemStillOutCannotBeRelistedUntilItIsReturned() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        rentalService.recordRental(1, "meelis", 3);
        itemService.delist(1);

        var e = assertThrows(BusinessRuleException.class, () -> itemService.relist(1));
        assertEquals("Item is still out on a rental, confirm its return first", e.getMessage());
        assertEquals("unlisted", text("SELECT status FROM listed_items WHERE item_id = 1"));

        rentalService.confirmReturn(1);
        itemService.relist(1);
        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void relistingAnItemThatIsNotUnlistedIsRejected() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);

        assertThrows(BusinessRuleException.class, () -> itemService.relist(1));
        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void delistingAnAlreadyUnlistedItemIsRejected() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        itemRepo.updateItem(1, "unlisted");

        assertThrows(BusinessRuleException.class, () -> itemService.delist(1));
    }

    @Test
    void anActiveRentalHasNoReturnTimestamp() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        rentalService.recordRental(1, "meelis", 3);

        assertNull(scalar("SELECT returned_at FROM rentals WHERE rental_id = 1"));
    }
}