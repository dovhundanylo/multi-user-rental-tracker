
package com.transport;

import com.domain.Item;
import com.domain.User;
import com.exceptions.BusinessRuleException;
import com.exceptions.MappingException;
import com.exceptions.NotFoundException;
import com.infrastructure.Logger;
import com.service.ItemService;
import com.service.ItemStatus;
import com.service.RentalDetails;
import com.service.RentalService;
import com.service.UserService;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class Cli {
    private static final int PAGE_SIZE = 5;

    private final BufferedReader in;
    private final PrintStream out;
    private final UserService userService;
    private final ItemService itemService;
    private final RentalService rentalService;
    private final Logger logger;
    private User currentUser;

    public Cli(InputStream in, PrintStream out, UserService userService,
        ItemService itemService, RentalService rentalService, Logger logger) {
        this.in = new BufferedReader(new InputStreamReader(in));
        this.out = out;
        this.userService = userService;
        this.itemService = itemService;
        this.rentalService = rentalService;
        this.logger = logger;
    }

    private static class InputClosedException extends RuntimeException {
    }

    public void run() {
        try {
            authenticate();
            mainMenu();
        } catch (InputClosedException e) {
            out.println();
            out.println("Input closed. Goodbye!");
        }
    }

    private void authenticate() {
        while (currentUser == null) {
            out.println();
            out.println("=== Rental tracker ===");
            out.println("Do you have an account?");
            out.println("1) Log in");
            out.println("2) Register");
            switch (ask("> ")) {
                case "1" -> guarded("user.login", this::logIn);
                case "2" -> guarded("user.register", this::register);
                default -> out.println("Please enter 1 or 2.");
            }
        }
    }

    private void logIn() {
        String username = ask("Username: ");
        String password = askPassword("Password: ");
        currentUser = userService.login(username, password);
        out.println("Logged in as " + currentUser.getUsername());
    }

    private void register() {
        String username = ask("Choose a username: ");
        String password = askPassword("Choose a password: ");
        currentUser = userService.register(username, password);
        out.println("Account created. Logged in as " + currentUser.getUsername());
    }

    private void mainMenu() {
        while (true) {
            out.println();
            out.println("=== Rental tracker ===");
            out.println("1) List an item");
            out.println("2) View my inventory");
            out.println("3) Browse listings");
            out.println("4) Confirm a return");
            out.println("5) Exit");
            switch (ask("> ")) {
                case "1" -> guarded("item.list", this::listItem);
                case "2" -> guarded("item.inventory", this::viewInventory);
                case "3" -> guarded("item.browse", this::browseListings);
                case "4" -> guarded("rental.return", this::confirmReturn);
                case "5" -> {
                    out.println("Goodbye!");
                    return;
                }
                default -> out.println("Please enter a number from 1 to 5.");
            }
        }
    }

    /** Runs one action; a failure is logged, explained to the user, and the app goes on. */
    private void guarded(String op, Runnable action) {
        try {
            action.run();
        } catch (InputClosedException e) {
            throw e;
        } catch (BusinessRuleException e) {
            logger.warn("operation.rejected", context(op, e));
            out.println("Error: " + e.getMessage());
        } catch (NotFoundException e) {
            logger.warn("operation.not_found", context(op, e));
            out.println("Error: That record no longer exists.");
        } catch (MappingException e) {
            logger.error("operation.bad_record", context(op, e));
            out.println("Error: That record is damaged and can't be shown.");
        } catch (RuntimeException e) {
            logger.error("operation.failed", context(op, e));
            out.println("Error: Something went wrong. Please try again.");
        }
    }

    private Map<String, Object> context(String op, RuntimeException e) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("op", op);
        if (currentUser != null) {
            fields.put("user_id", currentUser.getId());
        }
        fields.put("error", e.getClass().getSimpleName());
        String reason = String.valueOf(e.getCause() != null ? e.getCause().getMessage() : e.getMessage());
        fields.put("reason", "\"" + reason.replaceAll("[\\r\\n]+", " ") + "\"");
        return fields;
    }

    private void listItem() {
        String name = ask("Item name: ");
        String description = ask("Description: ");
        int cost = askInt("Cost per day: ");
        itemService.listItem(currentUser.getId(), name, description, cost);
        out.println("Item listed.");
    }

    private void viewInventory() {
        browse("My inventory", "item.inventory",
                () -> itemService.inventory(currentUser.getId()),
                item -> String.format("%-16s %s", item.getItem_name(), item.getStatus()),
                this::showInventoryDetail);
    }

    private void showInventoryDetail(Item listed) {
        Item item = itemService.getItem(listed.getItem_id());
        boolean unlisted = ItemStatus.fromDb(item.getStatus()) == ItemStatus.UNLISTED;
        printItem(item);
        out.println("1) " + (unlisted ? "Relist" : "Delist"));
        out.println("2) Back to list");
        if (ask("> ").equals("1")) {
            if (unlisted) {
                itemService.relist(currentUser.getId(), item.getItem_id());
                out.println("Item relisted.");
            } else {
                itemService.delist(currentUser.getId(), item.getItem_id());
                out.println("Item delisted.");
            }
        }
    }

    private void browseListings() {
        browse("Listings", "item.browse",
                () -> itemService.browseListings(currentUser.getId()),
                item -> String.format("%-18s %d/day   %s",
                        item.getItem_name(), item.getCost_per_day(), usernameOf(item.getOwner_id())),
                this::showListingDetail);
    }

    private void showListingDetail(Item listed) {
        Item item = itemService.getItem(listed.getItem_id());
        printItem(item);
        out.println("1) Rent");
        out.println("2) Back to list");
        if (ask("> ").equals("1")) {
            int days = askInt("Number of days: ");
            rentalService.rent(currentUser.getId(), item.getItem_id(), days);
            out.println("Rented for " + days + " day(s).");
        }
    }

    private void confirmReturn() {
        browse("Confirm a return", "rental.return",
                () -> rentalService.activeRentals(currentUser.getId()),
                d -> String.format("%-16s %s", d.item().getItem_name(), d.renter().getUsername()),
                this::showRentalDetail);
    }

    private void showRentalDetail(RentalDetails details) {
        out.println();
        out.println("=== " + details.item().getItem_name() + " ===");
        out.println(row("renter", details.renter().getUsername(), 9));
        out.println(row("start", details.rental().getStart_time(), 9));
        out.println(row("end", details.rental().getEnd_time(), 9));
        out.println(row("status", details.rental().getStatus(), 9));
        out.println("1) Confirm return");
        out.println("2) Back to list");
        if (ask("> ").equals("1")) {
            rentalService.confirmReturn(currentUser.getId(), details.rental().getRental_id());
            out.println("Return confirmed.");
        }
    }

    private void printItem(Item item) {
        out.println();
        out.println("=== " + item.getItem_name() + " ===");
        out.println(row("description", item.getDescription(), 15));
        out.println(row("cost per day", String.valueOf(item.getCost_per_day()), 15));
        out.println(row("status", item.getStatus(), 15));
        out.println(row("owner", usernameOf(item.getOwner_id()), 15));
        out.println(row("listed", item.getCreated_at(), 15));
    }

    private String usernameOf(int userId) {
        return userService.getById(userId).getUsername();
    }

    private static String row(String label, String value, int width) {
        return String.format("%-" + width + "s%s", label, value);
    }

    private <T> void browse(String title, String op, Supplier<List<T>> loader,
                            Function<T, String> label, Consumer<T> detail) {
        int page = 0;
        while (true) {
            List<T> all = loader.get();
            int pages = Math.max(1, (all.size() + PAGE_SIZE - 1) / PAGE_SIZE);
            page = Math.min(page, pages - 1);
            int from = page * PAGE_SIZE;
            List<T> shown = all.subList(from, Math.min(all.size(), from + PAGE_SIZE));

            boolean hasNext = page < pages - 1;
            boolean hasPrevious = page > 0;
            int count = shown.size();
            int nextNo = count + 1;
            int previousNo = hasNext ? count + 2 : count + 1;
            int backNo = hasPrevious ? previousNo + 1 : previousNo;

            out.println();
            out.println("=== " + title + " ===");
            if (all.isEmpty()) {
                out.println("(nothing here yet)");
            }
            for (int i = 0; i < count; i++) {
                out.println((i + 1) + ") " + label.apply(shown.get(i)));
            }
            if (hasNext) {
                out.println(nextNo + ") Next page");
            }
            if (hasPrevious) {
                out.println(previousNo + ") Previous page");
            }
            out.println(backNo + ") Back to menu");

            int choice = askInt("> ");
            if (choice == backNo) {
                return;
            } else if (hasNext && choice == nextNo) {
                page++;
            } else if (hasPrevious && choice == previousNo) {
                page--;
            } else if (choice >= 1 && choice <= count) {
                T picked = shown.get(choice - 1);
                guarded(op, () -> detail.accept(picked));
            } else {
                out.println("Please choose one of the listed numbers.");
            }
        }
    }

    private String ask(String prompt) {
        return readLine(prompt).trim();
    }

    /** Passwords are passed on exactly as typed: spaces can be part of them. */
    private String askPassword(String prompt) {
        return readLine(prompt);
    }

    private String readLine(String prompt) {
        out.print(prompt);
        out.flush();
        try {
            String line = in.readLine();
            if (line == null) {
                throw new InputClosedException();
            }
            return line;
        } catch (IOException e) {
            throw new InputClosedException();
        }
    }

    private int askInt(String prompt) {
        while (true) {
            try {
                return Integer.parseInt(ask(prompt));
            } catch (NumberFormatException e) {
                out.println("Please enter a whole number.");
            }
        }
    }
}