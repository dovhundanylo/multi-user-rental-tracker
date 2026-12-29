package com.service;

import com.domain.Item;
import com.domain.Rental;
import com.domain.User;
import com.exceptions.BusinessRuleException;
import com.repository.ItemRepository;
import com.repository.RentalRepository;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class RentalService {
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ItemRepository items;
    private final RentalRepository rentals;
    private final UserService users;
    private final Clock clock;

    public RentalService(ItemRepository items, RentalRepository rentals, UserService users) {
        this(items, rentals, users, Clock.systemUTC());
    }

    public RentalService(ItemRepository items, RentalRepository rentals, UserService users, Clock clock) {
        this.items = items;
        this.rentals = rentals;
        this.users = users;
        this.clock = clock;
    }

    public void rent(int currentUserId, int itemId, int days) {
        Validation.requirePositive(days, "Duration");
        Item item = items.getItemByItemId(itemId);

        if (currentUserId == item.getOwner_id()) {
            throw new BusinessRuleException("Owner cant rent an item");
        }

        ItemStatus.fromDb(item.getStatus()).requireMoveTo(ItemStatus.RENTED);

        User renter = users.getById(currentUserId);
        LocalDateTime start = LocalDateTime.now(clock);
        LocalDateTime end = start.plusDays(days);

        rentals.createRental(itemId, renter.getId(), FORMAT.format(start), FORMAT.format(end));
        items.updateItem(itemId, ItemStatus.RENTED.getDbValue());
    }

    public List<RentalDetails> activeRentals(int ownerId) {
        List<RentalDetails> result = new ArrayList<>();
        for (Rental rental : rentals.getRentalByStatus(RentalStatus.ACTIVE.getDbValue())) {
            Item item = items.getItemByItemId(rental.getItem_id());
            if (item.getOwner_id() == ownerId) {
                result.add(new RentalDetails(rental, item, users.getById(rental.getRenter_id())));
            }
        }
        result.sort(Comparator.comparing(details -> details.rental().getEnd_time()));
        return result;
    }

    public void confirmReturn(int currentUserId, int rentalId) {
        Rental rental = rentals.getRentalByRentalId(rentalId);
        Item item = items.getItemByItemId(rental.getItem_id());

        if (currentUserId != item.getOwner_id()) {
            throw new BusinessRuleException("Only the owner can confirm the return");
        }

        if (!RentalStatus.ACTIVE.getDbValue().equals(rental.getStatus())) {
            throw new BusinessRuleException("This rental is already closed");
        }

        ItemStatus current = ItemStatus.fromDb(item.getStatus());

        rentals.updateRental(rentalId, RentalStatus.CLOSED.getDbValue());

        if (current == ItemStatus.RENTED) {
            current.requireMoveTo(ItemStatus.AVAILABLE);
            items.updateItem(item.getItem_id(), ItemStatus.AVAILABLE.getDbValue());
        }
    }
}