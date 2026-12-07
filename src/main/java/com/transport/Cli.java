package com.transport;

import com.domain.Item;
import com.domain.User;
import com.exceptions.BusinessRuleException;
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
import java.util.List;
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
    private User owner;

    public Cli(InputStream in, PrintStream out, UserService userService,
               ItemService itemService, RentalService rentalService) {
        this.in = new BufferedReader(new InputStreamReader(in));
        this.out = out;
        this.userService = userService;
        this.itemService = itemService;
        this.rentalService = rentalService;
    }

    private static class InputClosedException extends RuntimeException {
    }

    public void run() {
        try {
            owner = login();
            mainMenu();
        } catch (InputClosedException e) {
            out.println();
            out.println("Input closed. Goodbye!");
        } catch (RuntimeException e) {
            out.println("Error: " + e.getMessage());
        }
    }

    private User login() {
        while (true) {
            try {
                User user = userService.getOrCreateAccount(() -> ask("Choose a username: "));
                out.println("Logged in as " + user.getUsername());
                return user;
            } catch (BusinessRuleException e) {
                out.println("Error: " + e.getMessage());
            }
        }
    }

    private void mainMenu() {
        while (true) {
            out.println();
            out.println("=== Rental tracker ===");
            out.println("1) List an item");
            out.println("2) View my inventory");
            out.println("3) Record a rental");
            out.println("4) Confirm a return");
            out.println("5) Exit");
            switch (ask("> ")) {
                case "1" -> guarded(this::listItem);
                case "2" -> guarded(this::viewInventory);
                case "3" -> guarded(this::recordRental);
                case "4" -> guarded(this::confirmReturn);
                case "5" -> {
                    out.println("Goodbye!");
                    return;
                }
                default -> out.println("Please enter a number from 1 to 5.");
            }
        }
    }

    private void guarded(Runnable action) {
        try {
            action.run();
        } catch (InputClosedException e) {
            throw e;
        } catch (RuntimeException e) {
            out.println("Error: " + e.getMessage());
        }
    }

    private void listItem() {
        String name = ask("Item name: ");
        String description = ask("Description: ");
        int cost = askInt("Cost per day: ");
        itemService.listItem(owner.getId(), name, description, cost);
        out.println("Item listed.");
    }

    private void viewInventory() {
        browse("My inventory",
                () -> itemService.inventory(owner.getId()),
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
                itemService.relist(item.getItem_id());
                out.println("Item relisted.");
            } else {
                itemService.delist(item.getItem_id());
                out.println("Item delisted.");
            }
        }
    }

    private void recordRental() {
        browse("Record a rental",
                () -> itemService.availableItems(owner.getId()),
                item -> String.format("%-16s %d per day", item.getItem_name(), item.getCost_per_day()),
                this::showRentDetail);
    }

    private void showRentDetail(Item item) {
        printItem(item);
        out.println("1) Rent out");
        out.println("2) Back to list");
        if (ask("> ").equals("1")) {
            String renter = ask("Renter name: ");
            int days = askInt("Duration in days: ");
            rentalService.recordRental(item.getItem_id(), renter, days);
            out.println("Rental recorded.");
        }
    }

    private void confirmReturn() {
        browse("Confirm a return",
                () -> rentalService.activeRentals(owner.getId()),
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
            rentalService.confirmReturn(details.rental().getRental_id());
            out.println("Return confirmed.");
        }
    }

    private void printItem(Item item) {
        out.println();
        out.println("=== " + item.getItem_name() + " ===");
        out.println(row("description", item.getDescription(), 15));
        out.println(row("cost per day", String.valueOf(item.getCost_per_day()), 15));
        out.println(row("status", item.getStatus(), 15));
        out.println(row("owner", userService.getById(item.getOwner_id()).getUsername(), 15));
        out.println(row("listed", item.getCreated_at(), 15));
    }

    private static String row(String label, String value, int width) {
        return String.format("%-" + width + "s%s", label, value);
    }

    private <T> void browse(String title, Supplier<List<T>> loader,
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
                guarded(() -> detail.accept(picked));
            } else {
                out.println("Please choose one of the listed numbers.");
            }
        }
    }

    private String ask(String prompt) {
        out.print(prompt);
        out.flush();
        try {
            String line = in.readLine();
            if (line == null) {
                throw new InputClosedException();
            }
            return line.trim();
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