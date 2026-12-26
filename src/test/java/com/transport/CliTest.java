package com.transport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.service.ItemService;
import com.service.RentalService;
import com.service.UserService;
import com.support.DbTestBase;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

public class CliTest extends DbTestBase {

    private String run(String... lines) {
        String input = lines.length == 0 ? "" : String.join("\n", lines) + "\n";
        return runWith(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
    }

    private String runWith(InputStream in) {
        var buffer = new ByteArrayOutputStream();
        var out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        var userService = new UserService(userRepo, logger);
        var itemService = new ItemService(itemRepo, rentalRepo);
        var rentalService = new RentalService(itemRepo, rentalRepo, userService);
        new Cli(in, out, userService, itemService, rentalService).run();
        return buffer.toString(StandardCharsets.UTF_8);
    }

    private int seedItems(int owner, int howMany) {
        for (int i = 1; i <= howMany; i++) {
            itemRepo.createItem(owner, "Item" + i, "description " + i, i);
        }
        return howMany;
    }

    @Test
    void firstLaunchAsksForAUsernameStoresItAndShowsTheMenu() {
        String output = run("liisa", "5");

        assertTrue(output.contains("Choose a username: "));
        assertTrue(output.contains("=== Rental tracker ==="));
        assertTrue(output.contains("1) List an item"));
        assertTrue(output.contains("5) Exit"));
        assertTrue(output.contains("Goodbye!"));
        assertEquals("liisa", text("SELECT username FROM users WHERE id = 1"));
    }

    @Test
    void aBlankUsernameIsAskedAgain() {
        String output = run("", "liisa", "5");

        assertTrue(output.contains("Error: Username must not be empty"));
        assertEquals(1, count("SELECT COUNT(*) FROM users"));
    }

    @Test
    void laterLaunchesLoadTheAccountWithoutAsking() {
        createOwner();

        String output = run("5");

        assertFalse(output.contains("Choose a username"));
        assertTrue(output.contains("Logged in as liisa"));
        assertEquals(1, count("SELECT COUNT(*) FROM users"));
    }

    @Test
    void anUnknownMenuChoiceIsAnswered() {
        createOwner();

        String output = run("9", "abc", "5");

        assertTrue(output.contains("Please enter a number from 1 to 5."));
        assertTrue(output.contains("Goodbye!"));
    }

    @Test
    void listingAnItemStoresItAsAvailable() {
        createOwner();

        String output = run("1", "Ladder", "6-step aluminium ladder", "5", "5");

        assertTrue(output.contains("Item listed."));
        assertEquals("available", text("SELECT status FROM listed_items WHERE item_name = 'Ladder'"));
        assertEquals(1, count("SELECT owner_id FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void aCostThatIsNotANumberIsAskedAgain() {
        createOwner();

        String output = run("1", "Ladder", "6-step", "abc", "5", "5");

        assertTrue(output.contains("Please enter a whole number."));
        assertEquals(5, count("SELECT cost_per_day FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void aRefusedListingShowsTheErrorAndReturnsToTheMenu() {
        createOwner();

        String output = run("1", "Ladder", "6-step", "0", "5");

        assertTrue(output.contains("Error: Cost per day must be greater than 0"));
        assertTrue(output.contains("Goodbye!"));
        assertEquals(0, count("SELECT COUNT(*) FROM listed_items"));
    }

    @Test
    void anEmptyInventoryIsShownAsEmpty() {
        createOwner();

        String output = run("2", "1", "5");

        assertTrue(output.contains("=== My inventory ==="));
        assertTrue(output.contains("(nothing here yet)"));
    }

    @Test
    void inventoryShowsNameAndStatusAndPagesPastFiveItems() {
        int owner = createOwner();
        seedItems(owner, 7);
        itemRepo.updateItem(2, "rented");

        // 2 = inventory, 6 = next page, 3 = previous page, 7 = back, 5 = exit
        String output = run("2", "6", "3", "7", "5");

        assertTrue(output.contains("1) Item1            available"));
        assertTrue(output.contains("2) Item2            rented"));
        assertTrue(output.contains("6) Next page"));
        assertTrue(output.contains("7) Back to menu"));
        assertTrue(output.contains("3) Previous page"));
        assertTrue(output.contains("1) Item6"));
        assertTrue(output.contains("2) Item7"));
        // the first page has no "Previous page", the last page has no "Next page"
        int firstPageEnd = output.indexOf("7) Back to menu");
        assertFalse(output.substring(0, firstPageEnd).contains("Previous page"));
        assertEquals(2, occurrences(output, "Next page"));
    }

    @Test
    void aNumberOutsideTheListIsAnswered() {
        int owner = createOwner();
        seedItems(owner, 7);

        // 2 = inventory, two bad numbers, 7 = back to menu, 5 = exit
        String output = run("2", "99", "-1", "7", "5");

        assertEquals(2, occurrences(output, "Please choose one of the listed numbers."));
    }

    @Test
    void theDetailViewShowsTheItemAndDelistingChangesItsStatus() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step aluminium ladder", 5);

        // 2 = inventory, 1 = open Ladder, 1 = delist, 2 = back to menu, 5 = exit
        String output = run("2", "1", "1", "2", "5");

        assertTrue(output.contains("=== Ladder ==="));
        assertTrue(output.contains("description    6-step aluminium ladder"));
        assertTrue(output.contains("cost per day   5"));
        assertTrue(output.contains("status         available"));
        assertTrue(output.contains("owner          liisa"));
        assertTrue(output.contains("listed         "));
        assertTrue(output.contains("1) Delist"));
        assertTrue(output.contains("Item delisted."));
        assertEquals("unlisted", text("SELECT status FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void anUnlistedItemCanBeRelistedFromItsDetailView() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        itemRepo.updateItem(1, "unlisted");

        String output = run("2", "1", "1", "2", "5");

        assertTrue(output.contains("1) Relist"));
        assertTrue(output.contains("Item relisted."));
        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void goingBackFromTheDetailViewChangesNothing() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);

        run("2", "1", "2", "2", "5");

        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void anItemStillOutCannotBeRelistedAndTheUserStaysInTheList() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        userRepo.createUser("meelis", "password");
        rentalRepo.createRental(1, 2, "2026-06-16 14:30:00", "2026-06-19 14:30:00");
        itemRepo.updateItem(1, "unlisted");

        String output = run("2", "1", "1", "2", "5");

        assertTrue(output.contains("Error: Item is still out on a rental, confirm its return first"));
        assertEquals("unlisted", text("SELECT status FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void recordingARentalWithANewRenterFlipsTheItemToRented() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);

        // 3 = record a rental, 1 = open Ladder, 1 = rent out, name, days, then the list
        // is empty: 1 = back
        String output = run("3", "1", "1", "meelis", "3", "1", "5");

        assertTrue(output.contains("=== Record a rental ==="));
        assertTrue(output.contains("1) Ladder           5 per day"));
        assertTrue(output.contains("Rental recorded."));
        assertTrue(output.contains("(nothing here yet)"));
        assertEquals("rented", text("SELECT status FROM listed_items WHERE item_id = 1"));
        assertEquals("meelis", text("SELECT username FROM users WHERE id = 2"));
        assertEquals(1, count("SELECT COUNT(*) FROM rentals WHERE item_id = 1 AND renter_id = 2"));
    }

    @Test
    void goingBackFromTheRentDetailRentsNothing() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);

        run("3", "1", "2", "2", "5");

        assertEquals(0, count("SELECT COUNT(*) FROM rentals"));
    }

    @Test
    void aRefusedRentalShowsTheErrorAndKeepsTheUserInTheList() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);

        String output = run("3", "1", "1", "meelis", "0", "2", "5");

        assertTrue(output.contains("Error: Duration must be greater than 0"));
        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = 1"));
        assertEquals(0, count("SELECT COUNT(*) FROM rentals"));
    }

    @Test
    void theListStaysOnAValidPageWhenItShrinks() {
        int owner = createOwner();
        seedItems(owner, 6);

        // 3 = record a rental, 6 = next page (only Item6), 1 = open it, 1 = rent out,
        // name, days,
        // the list now has 5 items on one page: 6 = back to menu, 5 = exit
        String output = run("3", "6", "1", "1", "meelis", "2", "6", "5");

        assertTrue(output.contains("Rental recorded."));
        assertEquals("rented", text("SELECT status FROM listed_items WHERE item_name = 'Item6'"));
        assertTrue(output.contains("Goodbye!"));
    }

    @Test
    void confirmingAReturnClosesTheRentalAndFreesTheItem() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        userRepo.createUser("meelis", "password");
        rentalRepo.createRental(1, 2, "2026-06-16 14:30:00", "2026-06-19 14:30:00");
        itemRepo.updateItem(1, "rented");

        // 4 = confirm a return, 1 = open Ladder, 1 = confirm, then the list is empty: 1
        // = back
        String output = run("4", "1", "1", "1", "5");

        assertTrue(output.contains("=== Confirm a return ==="));
        assertTrue(output.contains("1) Ladder           meelis"));
        assertTrue(output.contains("renter   meelis"));
        assertTrue(output.contains("start    2026-06-16 14:30:00"));
        assertTrue(output.contains("end      2026-06-19 14:30:00"));
        assertTrue(output.contains("status   active"));
        assertTrue(output.contains("Return confirmed."));
        assertEquals("closed", text("SELECT status FROM rentals WHERE rental_id = 1"));
        assertEquals("available", text("SELECT status FROM listed_items WHERE item_id = 1"));
    }

    @Test
    void theReturnListIsSortedByDueDate() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        itemRepo.createItem(owner, "Drill", "cordless", 8);
        userRepo.createUser("meelis", "password");
        rentalRepo.createRental(1, 2, "2026-06-16 14:30:00", "2026-06-25 14:30:00");
        rentalRepo.createRental(2, 2, "2026-06-16 14:30:00", "2026-06-18 14:30:00");
        itemRepo.updateItem(1, "rented");
        itemRepo.updateItem(2, "rented");

        String output = run("4", "3", "5");

        assertTrue(output.indexOf("1) Drill") < output.indexOf("2) Ladder"));
    }

    @Test
    void goingBackFromTheReturnDetailChangesNothing() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);
        userRepo.createUser("meelis", "password");
        rentalRepo.createRental(1, 2, "2026-06-16 14:30:00", "2026-06-19 14:30:00");
        itemRepo.updateItem(1, "rented");

        run("4", "1", "2", "2", "5");

        assertEquals("active", text("SELECT status FROM rentals WHERE rental_id = 1"));
        assertEquals("rented", text("SELECT status FROM listed_items WHERE item_id = 1"));
    }

    // ---- failures and end of input ----

    @Test
    void anUnexpectedDatabaseFailureIsShownAndTheMenuKeepsWorking() {
        createOwner();
        execute("DROP TABLE listed_items;");

        String output = run("2", "5");

        assertTrue(output.contains("Error: "));
        assertTrue(output.contains("Goodbye!"));
    }

    @Test
    void aDatabaseFailureAtStartUpIsShownInsteadOfCrashing() {
        execute("DROP TABLE users;");

        String output = run("5");

        assertTrue(output.contains("Error: "));
        assertFalse(output.contains("=== Rental tracker ==="));
    }

    @Test
    void endOfInputAtTheMenuLeavesCleanly() {
        createOwner();

        String output = run();

        assertTrue(output.contains("Input closed. Goodbye!"));
    }

    @Test
    void endOfInputInTheMiddleOfAPromptStoresNothing() {
        createOwner();

        String output = run("1", "Ladder");

        assertTrue(output.contains("Input closed. Goodbye!"));
        assertEquals(0, count("SELECT COUNT(*) FROM listed_items"));
    }

    @Test
    void endOfInputInsideADetailViewLeavesCleanly() {
        int owner = createOwner();
        itemRepo.createItem(owner, "Ladder", "6-step", 5);

        String output = run("2", "1");

        assertTrue(output.contains("Input closed. Goodbye!"));
    }

    @Test
    void aBrokenInputStreamIsTreatedAsEndOfInput() {
        createOwner();
        InputStream broken = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("keyboard unplugged");
            }
        };

        String output = runWith(broken);

        assertTrue(output.contains("Input closed. Goodbye!"));
    }

    private static int occurrences(String text, String part) {
        int count = 0;
        for (int i = text.indexOf(part); i >= 0; i = text.indexOf(part, i + part.length())) {
            count++;
        }
        return count;
    }
}