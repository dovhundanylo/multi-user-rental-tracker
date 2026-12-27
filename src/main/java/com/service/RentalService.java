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

    public void recordRental(int itemId, String renterName, int days) {
        Validation.requirePositive(days, "Duration");
        Item item = items.getItemByItemId(itemId);
        ItemStatus.fromDb(item.getStatus()).requireMoveTo(ItemStatus.RENTED);

        User renter = users.findOrCreateByUsername(renterName);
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

    public void confirmReturn(int rentalId) {
        Rental rental = rentals.getRentalByRentalId(rentalId);
        if (!RentalStatus.ACTIVE.getDbValue().equals(rental.getStatus())) {
            throw new BusinessRuleException("This rental is already closed");
        }
        Item item = items.getItemByItemId(rental.getItem_id());
        ItemStatus current = ItemStatus.fromDb(item.getStatus());

        rentals.updateRental(rentalId, RentalStatus.CLOSED.getDbValue());
        if (current == ItemStatus.RENTED) {
            current.requireMoveTo(ItemStatus.AVAILABLE);
            items.updateItem(item.getItem_id(), ItemStatus.AVAILABLE.getDbValue());
        }
    }

    public void rent(int userId, int itemId, int days) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    public void confirmReturn(int userId, int rentalId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}